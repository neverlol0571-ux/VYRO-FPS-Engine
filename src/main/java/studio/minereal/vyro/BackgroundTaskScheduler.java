package studio.minereal.vyro;

import net.minecraft.client.MinecraftClient;

import java.util.ArrayDeque;
import java.util.List;

/**
 * Cooperative scheduler for optional VYRO-owned client work.
 * Tasks must split work into short slices and return false when more work remains.
 * This scheduler never creates worker threads and never waits for other mods.
 */
public final class BackgroundTaskScheduler {
    private static final int MAX_QUEUED_TASKS = 32;
    private static final int MAX_SLICES_PER_TICK = 3;
    private static final long DEFAULT_BUDGET_NANOS = 1_000_000L;
    private static final long MAX_TASK_SLICE_NANOS = 350_000L;

    private static final ArrayDeque<QueuedTask> QUEUE = new ArrayDeque<>();
    private static Object observedWorld;
    private static long completed;
    private static long failed;
    private static long dropped;
    private static long lastTickWorkNanos;
    private static long currentBudgetNanos = DEFAULT_BUDGET_NANOS / 2L;
    private static String budgetReason = "no fresh HUD sample";
    private static long pausedBudgetTicks;
    private static long lastSliceNanos;
    private static long maxSliceNanos;
    private static long slicesRun;
    private static long budgetOverruns;
    private static long taskSliceOverruns;
    private static int queueHighWatermark;
    private static long lastQueueWaitNanos;
    private static long maxQueueWaitNanos;
    private static long totalQueueWaitNanos;
    private static long queueWaitSamples;
    private static boolean enabled = true;
    private static final SchedulerLifecycleMetrics LIFECYCLE = new SchedulerLifecycleMetrics();

    private BackgroundTaskScheduler() {}

    @FunctionalInterface
    public interface SlicedTask {
        /** @return true when complete; false when another small slice is required. */
        boolean runSlice(long deadlineNanos) throws Exception;
    }

    /** Must be called from the Minecraft client thread. */
    public static boolean submit(SlicedTask task) {
        if (task == null || !enabled || QUEUE.size() >= MAX_QUEUED_TASKS) {
            dropped++;
            return false;
        }
        QUEUE.addLast(new QueuedTask(task, System.nanoTime()));
        queueHighWatermark = Math.max(queueHighWatermark, QUEUE.size());
        return true;
    }

    /** Called once per client tick; only VYRO-owned optional work is scheduled here. */
    public static void tick(MinecraftClient client) {
        Object currentWorld = client.world;
        if (currentWorld != observedWorld) {
            LIFECYCLE.cancelForWorldChange(QUEUE.size());
            QUEUE.clear();
            observedWorld = currentWorld;
        }
        if (!enabled || QUEUE.isEmpty()) {
            lastTickWorkNanos = 0L;
            return;
        }

        long start = System.nanoTime();
        if (VnaeController.isEnabled()) {
            currentBudgetNanos = VnaeController.optionalWorkBudgetNanos(DEFAULT_BUDGET_NANOS);
            budgetReason = VnaeController.currentReason();
        } else {
            currentBudgetNanos = FrameTelemetry.optionalWorkBudgetNanos(start, DEFAULT_BUDGET_NANOS);
            budgetReason = FrameTelemetry.optionalWorkBudgetReason(start);
        }
        if (currentBudgetNanos <= 0L) {
            pausedBudgetTicks++;
            lastTickWorkNanos = 0L;
            return;
        }
        long deadline = start + currentBudgetNanos;
        int maxSlicesThisTick = SchedulerSliceBudget.maxSlices(
            currentBudgetNanos, MAX_TASK_SLICE_NANOS, MAX_SLICES_PER_TICK);
        int slices = 0;
        while (!QUEUE.isEmpty() && slices < maxSlicesThisTick
            && System.nanoTime() < deadline) {
            QueuedTask queued = QUEUE.removeFirst();
            slices++;
            long sliceStart = System.nanoTime();
            if (queued.firstStartedNanos == 0L) {
                lastQueueWaitNanos = Math.max(0L, sliceStart - queued.enqueuedNanos);
                maxQueueWaitNanos = Math.max(maxQueueWaitNanos, lastQueueWaitNanos);
                totalQueueWaitNanos += lastQueueWaitNanos;
                queueWaitSamples++;
                queued.firstStartedNanos = sliceStart;
            }
            long taskDeadline = SchedulerSliceBudget.deadline(
                sliceStart, deadline, MAX_TASK_SLICE_NANOS);
            try {
                if (queued.task.runSlice(taskDeadline)) {
                    completed++;
                } else {
                    QUEUE.addLast(queued);
                }
            } catch (Exception error) {
                failed++;
                VyroFpsEngine.LOGGER.warn("A VYRO background task failed and was discarded", error);
            } finally {
                lastSliceNanos = System.nanoTime() - sliceStart;
                maxSliceNanos = Math.max(maxSliceNanos, lastSliceNanos);
                slicesRun++;
                long sliceEnd = System.nanoTime();
                if (sliceEnd > deadline) budgetOverruns++;
                if (sliceEnd > taskDeadline) taskSliceOverruns++;
            }
        }
        lastTickWorkNanos = System.nanoTime() - start;
    }

    public static void setEnabled(boolean value) {
        enabled = value;
        if (!value) {
            LIFECYCLE.cancelForDisable(QUEUE.size());
            QUEUE.clear();
        }
    }

    public static boolean isEnabled() {
        return enabled;
    }

    private static final class QueuedTask {
        private final SlicedTask task;
        private final long enqueuedNanos;
        private long firstStartedNanos;

        private QueuedTask(SlicedTask task, long enqueuedNanos) {
            this.task = task;
            this.enqueuedNanos = enqueuedNanos;
        }
    }


    public static int queuedTaskCount() { return QUEUE.size(); }
    public static long budgetOverrunCount() { return budgetOverruns; }

    public static List<String> statusLines() {
        return List.of(
            "Scheduler: " + (enabled ? "enabled" : "paused")
                + " | queued " + QUEUE.size() + "/" + MAX_QUEUED_TASKS,
            "Last tick budget use: " + (lastTickWorkNanos / 1_000_000.0) + " ms"
                + " | active budget " + (currentBudgetNanos / 1_000_000.0) + " ms",
            "Adaptive budget: " + budgetReason + " | paused ticks " + pausedBudgetTicks,
            "Queue wait to first slice: last " + (lastQueueWaitNanos / 1_000_000.0) + " ms | max "
                + (maxQueueWaitNanos / 1_000_000.0) + " ms | avg "
                + (queueWaitSamples == 0L ? 0.0 : totalQueueWaitNanos / (double) queueWaitSamples / 1_000_000.0) + " ms",
            "Slices completed " + completed + " | run " + slicesRun + " | failed " + failed + " | rejected " + dropped,
            "Cancelled queued tasks: world change " + LIFECYCLE.cancelledByWorldChange()
                + " | scheduler disabled " + LIFECYCLE.cancelledByDisable(),
            "Slice time: last " + (lastSliceNanos / 1_000_000.0) + " ms | max " + (maxSliceNanos / 1_000_000.0)
                + " ms | tick overruns " + budgetOverruns + " | task-slice overruns " + taskSliceOverruns
                + " | queue high-water " + queueHighWatermark,
            "Cooperative limit: max " + MAX_SLICES_PER_TICK
                + " adaptive slices/tick and " + (MAX_TASK_SLICE_NANOS / 1_000.0)
                + " us per task slice; tasks must honor their deadline."
        );
    }
}
