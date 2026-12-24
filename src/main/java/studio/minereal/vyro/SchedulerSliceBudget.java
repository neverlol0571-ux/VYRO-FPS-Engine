package studio.minereal.vyro;

/** Computes bounded cooperative slice counts and deadlines for client-tick work. */
final class SchedulerSliceBudget {
    private SchedulerSliceBudget() {}

    static int maxSlices(long budgetNanos, long maxSliceNanos, int maxSlices) {
        if (budgetNanos <= 0L || maxSliceNanos <= 0L || maxSlices <= 0) return 0;
        long required = 1L + (budgetNanos - 1L) / maxSliceNanos;
        return (int) Math.min(required, maxSlices);
    }

    static long deadline(long sliceStartNanos, long tickDeadlineNanos, long maxSliceNanos) {
        if (maxSliceNanos <= 0L) return sliceStartNanos;
        long sliceLimit = sliceStartNanos > Long.MAX_VALUE - maxSliceNanos
            ? Long.MAX_VALUE : sliceStartNanos + maxSliceNanos;
        return Math.min(tickDeadlineNanos, sliceLimit);
    }
}
