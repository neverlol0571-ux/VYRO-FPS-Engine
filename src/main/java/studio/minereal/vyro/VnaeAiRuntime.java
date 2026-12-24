package studio.minereal.vyro;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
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
    private final AtomicReference<VnaeAiProposal> latestProposal = new AtomicReference<>();

    private volatile VnaeAiModel model;
    private long reservedModelBytes;
    private long lastInferenceNanos;
    private int consecutiveFailures;
    private boolean modelLoadInFlight;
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

    /** Reserves the provider's upper-bound footprint before loading any weights or runtime buffers. */
    public synchronized boolean loadModel(VnaeAiModelProvider provider) {
        if (closed || provider == null || inferenceInFlight.get() || modelLoadInFlight || !provider.isSupported()) return false;
        long estimate = provider.estimatedResidentBytes();
        if (estimate <= 0L || !memoryBudget.tryReserve(estimate)) return false;
        VnaeAiModel candidate = null;
        try {
            candidate = provider.load();
            if (candidate == null) throw new IllegalStateException("Provider returned no model");
            long actual = candidate.residentBytes();
            if (actual <= 0L || actual > estimate) throw new IllegalStateException("Model exceeded reserved memory estimate");
            memoryBudget.release(estimate - actual);
            if (candidate == model) {
                memoryBudget.release(actual);
                return true;
            }
            VnaeAiModel previous = model;
            long previousBytes = reservedModelBytes;
            model = candidate;
            reservedModelBytes = actual;
            if (previous != null) closeQuietly(previous);
            if (previousBytes > 0L) memoryBudget.release(previousBytes);
            consecutiveFailures = 0;
            lastInferenceNanos = 0L;
            latestProposal.set(null);
            return true;
        } catch (Exception failure) {
            if (candidate != null && candidate != model) closeQuietly(candidate);
            memoryBudget.release(estimate);
            return false;
        }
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
        CompletableFuture<Boolean> result = new CompletableFuture<>();
        try {
            worker.execute(() -> {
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
                            modelLoadInFlight = false;
                            unloadModel();
                            result.complete(false);
                            return;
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
                        modelLoadInFlight = false;
                    }
                    result.complete(true);
                } catch (Exception failure) {
                    if (candidate != null && candidate != model) closeQuietly(candidate);
                    synchronized (VnaeAiRuntime.this) {
                        memoryBudget.release(estimate);
                        modelLoadInFlight = false;
                        if (closed) unloadModel();
                    }
                    result.complete(false);
                }
            });
        } catch (RuntimeException rejected) {
            memoryBudget.release(estimate);
            modelLoadInFlight = false;
            result.complete(false);
        }
        return result;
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
        try {
            worker.execute(() -> runInference(active, observation));
            return true;
        } catch (RuntimeException rejected) {
            inferenceInFlight.set(false);
            if (closed) {
                synchronized (this) { unloadModel(); }
            }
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
            inferenceInFlight.set(false);
            if (closed) {
                synchronized (this) { unloadModel(); }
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
        try { candidate.close(); } catch (Exception ignored) {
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
        worker.shutdown();
        if (!inferenceInFlight.get() && !modelLoadInFlight) unloadModel();
    }
}
