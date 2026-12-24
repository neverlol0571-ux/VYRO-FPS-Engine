package studio.minereal.vyro;

/**
 * Stateful hysteresis for optional client work.
 * Only distinct frame samples advance the controller, preventing tick-rate-dependent
 * transitions when the same HUD sample is consulted several times.
 */
final class AdaptiveBudgetGovernor {
    private static final long FRAME_SAMPLE_MAX_AGE_NANOS = 2_000_000_000L;
    private static final long HEAP_SAMPLE_MAX_AGE_NANOS = 5_000_000_000L;
    private static final int RECOVERY_SAMPLES = 6;

    private long lastObservedFrameSampleNanos;
    private int level;
    private int candidateLevel = -1;
    private int candidateSamples;
    private int recoverySamples;
    private String reason = "waiting for frame samples";

    void reset() {
        lastObservedFrameSampleNanos = 0L;
        level = 0;
        candidateLevel = -1;
        candidateSamples = 0;
        recoverySamples = 0;
        reason = "waiting for frame samples";
    }

    long budgetNanos(long nowNanos, long frameSampleNanos, long frameIntervalNanos,
                     long heapSampleNanos, long heapUsedBytes, long heapMaxBytes,
                     long baselineBudgetNanos) {
        long baseline = Math.max(0L, baselineBudgetNanos);
        boolean frameFresh = isFresh(nowNanos, frameSampleNanos, FRAME_SAMPLE_MAX_AGE_NANOS);
        if (!frameFresh) {
            reason = "no fresh HUD sample; conservative fallback";
            return applyHeapLimit(nowNanos, heapSampleNanos, heapUsedBytes, heapMaxBytes,
                baseline / 2L, baseline);
        }

        if (frameSampleNanos != lastObservedFrameSampleNanos) {
            lastObservedFrameSampleNanos = frameSampleNanos;
            int target = targetLevel(frameIntervalNanos);
            if (target > level) {
                recoverySamples = 0;
                if (candidateLevel == target) candidateSamples++;
                else {
                    candidateLevel = target;
                    candidateSamples = 1;
                }
                if (candidateSamples >= 2) {
                    level = Math.min(level + 1, target);
                    candidateSamples = 0;
                    candidateLevel = -1;
                }
            } else if (target < level) {
                candidateSamples = 0;
                candidateLevel = -1;
                recoverySamples++;
                if (recoverySamples >= RECOVERY_SAMPLES) {
                    level--;
                    recoverySamples = 0;
                }
            } else {
                candidateSamples = 0;
                candidateLevel = -1;
                recoverySamples = 0;
            }
        }

        long budget = switch (level) {
            case 0 -> baseline;
            case 1 -> baseline / 2L;
            case 2 -> baseline / 4L;
            default -> 0L;
        };
        reason = switch (level) {
            case 0 -> "steady frame samples";
            case 1 -> "hysteresis: conservative optional work";
            case 2 -> "hysteresis: strongly reduced optional work";
            default -> "hysteresis: optional work paused";
        };
        return applyHeapLimit(nowNanos, heapSampleNanos, heapUsedBytes, heapMaxBytes, budget, baseline);
    }

    String reason() { return reason; }

    private long applyHeapLimit(long nowNanos, long sampleNanos, long usedBytes,
                                long maxBytes, long budget, long baseline) {
        if (maxBytes <= 0L || usedBytes < 0L
            || !isFresh(nowNanos, sampleNanos, HEAP_SAMPLE_MAX_AGE_NANOS)) return budget;
        double percent = (double) usedBytes * 100.0 / (double) maxBytes;
        if (percent >= 90.0) {
            reason += "; heap pressure critical";
            return 0L;
        }
        if (percent >= 80.0) {
            reason += "; heap pressure elevated";
            return Math.min(budget, baseline / 2L);
        }
        return budget;
    }

    private static int targetLevel(long intervalNanos) {
        if (intervalNanos >= 50_000_000L) return 3;
        if (intervalNanos >= 33_400_000L) return 2;
        if (intervalNanos >= 25_000_000L) return 1;
        return 0;
    }

    private static boolean isFresh(long now, long sample, long maxAge) {
        return sample > 0L && now >= sample && now - sample <= maxAge;
    }
}
