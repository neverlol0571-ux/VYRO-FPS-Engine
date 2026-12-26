package studio.minereal.vyro;

/** Monotonic elapsed-time accounting for persisted playtime. */
final class StatisticsTime {
    private static final long MAX_INTERVAL_NANOS = 5_000_000_000L;
    private StatisticsTime() {}

    static long elapsedMillis(long nowNanos, long previousNanos) {
        long elapsed = nowNanos - previousNanos;
        return elapsed <= 0L ? 0L : elapsed / 1_000_000L;
    }

    static long cappedElapsedMillis(long nowNanos, long previousNanos) {
        long elapsed = nowNanos - previousNanos;
        if (elapsed <= 0L) return 0L;
        return Math.min(elapsed, MAX_INTERVAL_NANOS) / 1_000_000L;
    }
}
