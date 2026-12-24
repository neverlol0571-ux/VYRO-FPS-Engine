package studio.minereal.vyro;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.FutureTask;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

/** Bounded, opt-in inference host. No provider or model ships in the current build. */
public final class VnaeAiRuntime implements AutoCloseable {
    public static final long MIN_INFERENCE_INTERVAL_NANOS = 15_000_000_000L;
    private static final int MAX_CONSECUTIVE_FAILURES = 3;

    private final VnaeAiMemoryBudget memoryBudget;
    private final ExecutorService worker;
    private final AtomicBoolean inferenceInFlight = new AtomicBoolean();
    private boolean inferenceStarted;
    private FutureTask<Void> pendingInferenceTask;
    private final AtomicReference<VnaeAiProposal> latestProposal = new AtomicReference<>();

    private volatile VnaeAiModel model;
    private long reservedModelBytes;
    private long lastInferenceNanos;
    private int consecutiveFailures;
    private boolean modelLoadInFlight;
    private boolean modelLoadStarted;
    private long pendingLoadReservedBytes;
    private FutureTask<Void> pendingLoadTask;
    private CompletableFuture<Boolean> pendingLoadResult;
    private boolean pendingLoadCancelledByClose;
    private volatile boolean closed;

    public VnaeAiRuntime() { this(new VnaeAiMemoryBudget()); }

    public VnaeAiRuntime(VnaeAiMemoryBudget memoryBudget) {
        this.memoryBudget = memoryBudget;
        ThreadFactory factory = task -> {
            Thread thread = new Thread(task, "VNAE-local-inference");
            thread.setDaemon(true);
            thread.setPriority(Thread.MIN_PRIORITY);
            return thread;
        };
        worker = Executors.newSingleThreadExecutor(factory);
    }

    /**
     * Loads provider weights and runtime buffers on VNAE's low-priority worker.
     * The currently active model remains installed until the candidate is fully
     * loaded, validated and accounted for. Inference is paused during replacement.
     */
    public synchronized CompletableFuture<Boolean> loadModelAsync(VnaeAiModelProvider provider) {
        if (closed || provider == null || modelLoadInFlight || inferenceInFlight.get()
            || !provider.isSupported()) {
            return CompletableFuture.completedFuture(false);
        }
        long estimate = provider.estimatedResidentBytes();
        if (estimate <= 0L || !memoryBudget.tryReserve(estimate)) {
            return CompletableFuture.completedFuture(false);
        }
        modelLoadInFlight = true;
        modelLoadStarted = false;
        pendingLoadCancelledByClose = false;
        pendingLoadReservedBytes = estimate;
        CompletableFuture<Boolean> result = new CompletableFuture<>();
        FutureTask<Void> task = new FutureTask<>(() -> {
            synchronized (VnaeAiRuntime.this) {
                // close() can cancel a task that was dequeued but whose callable
                // has not started. The reservation is released by close() in that case.
                if (closed) {
                    // If close() successfully cancelled this FutureTask, it already
                    // owns the reservation release. Otherwise this worker owns it.
                    if (!pendingLoadCancelledByClose) memoryBudget.release(estimate);
                    clearPendingLoad();
                    result.complete(false);
                    return null;
                }
                modelLoadStarted = true;
            }
            VnaeAiModel candidate = null;
            try {
                candidate = provider.load();
                if (candidate == null) throw new IllegalStateException("Provider returned no model");
                long actual = candidate.residentBytes();
                if (actual <= 0L || actual > estimate) {
                    throw new IllegalStateException("Model exceeded reserved memory estimate");
                }
                synchronized (VnaeAiRuntime.this) {
                    if (closed) {
                        if (candidate != model) closeQuietly(candidate);
                        memoryBudget.release(estimate);
                        clearPendingLoad();
                        unloadModel();
                        result.complete(false);
                        return null;
                    }
                    if (candidate == model) {
                        memoryBudget.release(estimate);
                    } else {
                        memoryBudget.release(estimate - actual);
                        VnaeAiModel previous = model;
                        long previousBytes = reservedModelBytes;
                        model = candidate;
                        reservedModelBytes = actual;
                        if (previous != null) closeQuietly(previous);
                        if (previousBytes > 0L) memoryBudget.release(previousBytes);
                        consecutiveFailures = 0;
                        lastInferenceNanos = 0L;
                        latestProposal.set(null);
                    }
                    clearPendingLoad();
                }
                result.complete(true);
            } catch (Throwable failure) {
                if (candidate != null && candidate != model) closeQuietly(candidate);
                synchronized (VnaeAiRuntime.this) {
                    memoryBudget.release(estimate);
                    clearPendingLoad();
                    if (closed) unloadModel();
                }
                result.complete(false);
                // Native linkage failures must not leak the reservation or strand the
                // future, but fatal VM errors should still escape the worker task.
                if (failure instanceof Error fatal) throw fatal;
            }
            return null;
        });
        pendingLoadTask = task;
        pendingLoadResult = result;
        try {
            worker.execute(task);
        } catch (RuntimeException rejected) {
            memoryBudget.release(estimate);
            clearPendingLoad();
            result.complete(false);
        }
        return result;
    }

    private void clearPendingLoad() {
        modelLoadInFlight = false;
        modelLoadStarted = false;
        pendingLoadReservedBytes = 0L;
        pendingLoadTask = null;
        pendingLoadResult = null;
    }

    /** Test/integration hook for a model already loaded elsewhere; reserves its reported footprint. */
    public synchronized boolean installModel(VnaeAiModel candidate) {
        if (candidate == null) return false;
        if (closed) {
            closeQuietly(candidate);
            return false;
        }
        if (inferenceInFlight.get() || modelLoadInFlight) return false;
        if (candidate == model) return true;
        long bytes = candidate.residentBytes();
        if (bytes <= 0L || !memoryBudget.tryReserve(bytes)) {
            closeQuietly(candidate);
            return false;
        }
        VnaeAiModel previous = model;
        long previousBytes = reservedModelBytes;
        model = candidate;
        reservedModelBytes = bytes;
        if (previous != null) closeQuietly(previous);
        if (previousBytes > 0L) memoryBudget.release(previousBytes);
        consecutiveFailures = 0;
        lastInferenceNanos = 0L;
        latestProposal.set(null);
        return true;
    }

    /** At most one inference may be queued/running; caller supplies monotonic time. */
    public synchronized boolean requestInference(VnaeAiObservation observation, long nowNanos) {
        // Serialize model selection and in-flight publication with load/unload/close.
        // Otherwise unloadModel() can close the selected model after the local
        // reference is read but before the task is accepted by the worker.
        if (closed || observation == null) return false;
        VnaeAiModel active = model;
        if (active == null || inferenceInFlight.get() || modelLoadInFlight) return false;
        if (lastInferenceNanos != 0L && nowNanos - lastInferenceNanos < MIN_INFERENCE_INTERVAL_NANOS) return false;
        if (!inferenceInFlight.compareAndSet(false, true)) return false;
        lastInferenceNanos = nowNanos;
        inferenceStarted = false;
        FutureTask<Void> task = new FutureTask<>(() -> {
            synchronized (VnaeAiRuntime.this) {
                if (closed) {
                    inferenceInFlight.set(false);
                    inferenceStarted = false;
                    pendingInferenceTask = null;
                    return null;
                }
                inferenceStarted = true;
            }
            runInference(active, observation);
            return null;
        });
        pendingInferenceTask = task;
        try {
            worker.execute(task);
            return true;
        } catch (RuntimeException rejected) {
            pendingInferenceTask = null;
            inferenceStarted = false;
            inferenceInFlight.set(false);
            if (closed) unloadModel();
            return false;
        }
    }

    private void runInference(VnaeAiModel active, VnaeAiObservation observation) {
        try {
            VnaeAiProposal proposal = active.infer(observation);
            if (model == active && !closed && proposal != null) {
                latestProposal.set(proposal);
                consecutiveFailures = 0;
            }
        } catch (Exception failure) {
            consecutiveFailures++;
            if (consecutiveFailures >= MAX_CONSECUTIVE_FAILURES) {
                synchronized (this) {
                    if (model == active) unloadModel();
                }
            }
        } finally {
            synchronized (this) {
                inferenceInFlight.set(false);
                inferenceStarted = false;
                pendingInferenceTask = null;
                if (closed) unloadModel();
            }
        }
    }

    /** Consume at most one advisory proposal on the Minecraft client thread. */
    public VnaeAiProposal pollProposal() { return latestProposal.getAndSet(null); }
    public boolean isModelLoaded() { return model != null; }
    public boolean isInferenceInFlight() { return inferenceInFlight.get(); }
    public long reservedModelBytes() { return memoryBudget.reservedBytes(); }

    private void unloadModel() {
        VnaeAiModel previous = model;
        model = null;
        latestProposal.set(null);
        if (previous != null) closeQuietly(previous);
        if (reservedModelBytes > 0L) {
            memoryBudget.release(reservedModelBytes);
            reservedModelBytes = 0L;
        }
    }

    private static void closeQuietly(VnaeAiModel candidate) {
        try { candidate.close(); } catch (Throwable ignored) {
            // Cleanup must never crash the Minecraft client.
        }
    }

    @Override
    public synchronized void close() {
        if (closed) return;
        closed = true;
        // Drain a task that was accepted immediately before close(). A queued task
        // must reach its finally block so the model is released and the in-flight
        // flag cannot remain stuck forever. Native providers must implement bounded
        // inference and observe interruption where supported.
        if (inferenceInFlight.get() || modelLoadInFlight) {
            // If the load has not entered provider code, cancel it without interruption
            // and release its reservation here. This also covers a FutureTask already
            // dequeued by the executor but not yet started: cancel(false) prevents its
            // callable from running, so no worker completion path would exist.
            boolean cancelledQueuedLoad = false;
            if (modelLoadInFlight && !modelLoadStarted && pendingLoadTask != null
                && pendingLoadTask.cancel(false)) {
                long reserved = pendingLoadReservedBytes;
                CompletableFuture<Boolean> pendingResult = pendingLoadResult;
                pendingLoadCancelledByClose = true;
                clearPendingLoad();
                if (reserved > 0L) memoryBudget.release(reserved);
                if (pendingResult != null) pendingResult.complete(false);
                cancelledQueuedLoad = true;
            }
            // A queued inference that has not entered model code can be cancelled
            // safely. Keep cleanup on the VNAE worker instead of disposing a native
            // session on the Minecraft client thread.
            if (inferenceInFlight.get() && !inferenceStarted && pendingInferenceTask != null
                && pendingInferenceTask.cancel(false)) {
                inferenceInFlight.set(false);
                pendingInferenceTask = null;
                VnaeAiModel previous = model;
                long previousBytes = reservedModelBytes;
                model = null;
                reservedModelBytes = 0L;
                latestProposal.set(null);
                try {
                    worker.execute(() -> {
                        if (previous != null) closeQuietly(previous);
                        if (previousBytes > 0L) memoryBudget.release(previousBytes);
                    });
                    worker.shutdown();
                } catch (RuntimeException rejected) {
                    if (previous != null) closeQuietly(previous);
                    if (previousBytes > 0L) memoryBudget.release(previousBytes);
                    worker.shutdownNow();
                }
                return;
            }
            if (cancelledQueuedLoad) {
                // No provider code owns the previous model after a queued replacement
                // is cancelled. Detach it here and dispose it on the VNAE worker.
                VnaeAiModel previous = model;
                long previousBytes = reservedModelBytes;
                model = null;
                reservedModelBytes = 0L;
                latestProposal.set(null);
                try {
                    worker.execute(() -> {
                        if (previous != null) closeQuietly(previous);
                        if (previousBytes > 0L) memoryBudget.release(previousBytes);
                    });
                    worker.shutdown();
                } catch (RuntimeException rejected) {
                    if (previous != null) closeQuietly(previous);
                    if (previousBytes > 0L) memoryBudget.release(previousBytes);
                    worker.shutdownNow();
                }
                return;
            }
            // A running provider load/inference owns its completion cleanup. Interrupt
            // cooperative backends so native sessions and temporary buffers can exit.
            worker.shutdownNow();
            return;
        }

        // Native model/session disposal can be expensive. Never perform it on the
        // Minecraft client thread when the runtime is closed while otherwise idle.
        VnaeAiModel previous = model;
        long previousBytes = reservedModelBytes;
        model = null;
        reservedModelBytes = 0L;
        latestProposal.set(null);
        try {
            if (previous != null) {
                worker.execute(() -> {
                    closeQuietly(previous);
                    if (previousBytes > 0L) memoryBudget.release(previousBytes);
                });
            }
            worker.shutdown();
        } catch (RuntimeException rejected) {
            // Executor rejection is only expected during shutdown races; preserve
            // accounting and cleanup even if the worker can no longer accept work.
            if (previous != null) closeQuietly(previous);
            if (previousBytes > 0L) memoryBudget.release(previousBytes);
            worker.shutdownNow();
        }
    }
}
