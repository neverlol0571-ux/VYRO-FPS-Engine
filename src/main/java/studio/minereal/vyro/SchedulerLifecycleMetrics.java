package studio.minereal.vyro;

/** Lifetime counters for queued work discarded by explicit scheduler lifecycle transitions. */
final class SchedulerLifecycleMetrics {
    private long cancelledByWorldChange;
    private long cancelledByDisable;

    void cancelForWorldChange(int queuedTasks) {
        cancelledByWorldChange = addCount(cancelledByWorldChange, queuedTasks);
    }

    void cancelForDisable(int queuedTasks) {
        cancelledByDisable = addCount(cancelledByDisable, queuedTasks);
    }

    long cancelledByWorldChange() { return cancelledByWorldChange; }
    long cancelledByDisable() { return cancelledByDisable; }

    private static long addCount(long current, int amount) {
        if (amount <= 0) return current;
        long increment = amount;
        return Long.MAX_VALUE - current < increment ? Long.MAX_VALUE : current + increment;
    }
}
