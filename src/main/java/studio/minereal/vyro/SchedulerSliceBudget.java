package studio.minereal.vyro;

/** Computes a per-task deadline that cannot exceed the shared client-tick budget. */
final class SchedulerSliceBudget {
    private SchedulerSliceBudget() {}

    static long deadline(long sliceStartNanos, long tickDeadlineNanos, long maxSliceNanos) {
        if (maxSliceNanos <= 0L) return sliceStartNanos;
        long sliceLimit = sliceStartNanos > Long.MAX_VALUE - maxSliceNanos
            ? Long.MAX_VALUE : sliceStartNanos + maxSliceNanos;
        return Math.min(tickDeadlineNanos, sliceLimit);
    }
}
