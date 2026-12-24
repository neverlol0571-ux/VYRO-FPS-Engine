package studio.minereal.vyro;

/**
 * Pure policy for throttling optional VYRO work from recent client frame and heap observations.
 * This never changes vanilla or third-party scheduling.
 */
public final class AdaptiveWorkBudget {
    private static final long FRAME_SAMPLE_MAX_AGE_NANOS = 2_000_000_000L;
    private static final long HEAP_SAMPLE_MAX_AGE_NANOS = 5_000_000_000L;

    private AdaptiveWorkBudget() {}

    public static Decision decide(long nowNanos,
                                  long lastFrameSampleNanos,
                                  long smoothedFrameIntervalNanos,
                                  long lastHeapSampleNanos,
                                  long heapUsedBytes,
                                  long heapMaxBytes,
                                  long baselineBudgetNanos) {
        long baseline = Math.max(0L, baselineBudgetNanos);
        long budget = baseline;
        String frameReason;

        boolean frameFresh = isFresh(nowNanos, lastFrameSampleNanos, FRAME_SAMPLE_MAX_AGE_NANOS);
        if (!frameFresh) {
            budget = baseline / 2L;
            frameReason = "no fresh HUD sample";
        } else if (smoothedFrameIntervalNanos >= 50_000_000L) {
            budget = 0L;
            frameReason = "paused: frame interval >= 50 ms";
        } else if (smoothedFrameIntervalNanos >= 33_400_000L) {
            budget = baseline / 4L;
            frameReason = "reduced: frame interval >= 33.4 ms";
        } else if (smoothedFrameIntervalNanos >= 25_000_000L) {
            budget = baseline / 2L;
            frameReason = "conservative: frame interval >= 25 ms";
        } else {
            frameReason = "baseline: recent frame intervals steady";
        }

        boolean heapFresh = heapMaxBytes > 0L && heapUsedBytes >= 0L
            && isFresh(nowNanos, lastHeapSampleNanos, HEAP_SAMPLE_MAX_AGE_NANOS);
        if (heapFresh) {
            double heapPercent = (double) heapUsedBytes * 100.0 / (double) heapMaxBytes;
            if (heapPercent >= 90.0) {
                budget = 0L;
                return new Decision(budget, frameReason + "; paused: heap >= 90%");
            }
            if (heapPercent >= 80.0) {
                budget = Math.min(budget, baseline / 2L);
                return new Decision(budget, frameReason + "; reduced: heap >= 80%");
            }
        }
        return new Decision(budget, frameReason);
    }

    private static boolean isFresh(long now, long sample, long maxAge) {
        return sample > 0L && now >= sample && now - sample <= maxAge;
    }

    public record Decision(long budgetNanos, String reason) {}
}
