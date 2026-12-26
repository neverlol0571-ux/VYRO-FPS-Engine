package studio.minereal.vyro;

/** Monotonic elapsed-time accounting for persisted playtime. */
final class StatisticsTime {
    private static final long MAX_INTERVAL_NANOS = 5_000_000_000L;
    private StatisticsTime() {}

    static long cappedElapsedMillis(long nowNanos, long previousNanos) {
        long elapsed = nowNanos - previousNanos;
        if (elapsed <= 0L) return 0L;
        return Math.min(elapsed, MAX_INTERVAL_NANOS) / 1_000_000L;
    }

    static long sessionElapsedMillis(long accumulatedMillis, long nowNanos, long previousNanos) {
        return Math.max(0L, accumulatedMillis) + cappedElapsedMillis(nowNanos, previousNanos);
    }
}
