package studio.minereal.vyro;

/** Pure deterministic pressure policy used by VNAE and unit tests. */
public final class VnaePolicy {
    private VnaePolicy() {}
    public enum Tier { PERFORMANCE, BALANCED, CONSERVATIVE, CRITICAL }

    public static Tier classify(double frameP95Ms, double heapPercent) {
        if (heapPercent >= 90.0 || frameP95Ms >= 50.0) return Tier.CRITICAL;
        if (heapPercent >= 80.0 || frameP95Ms >= 33.4) return Tier.CONSERVATIVE;
        if (frameP95Ms >= 25.0) return Tier.BALANCED;
        return Tier.PERFORMANCE;
    }

    public static long budgetNanos(Tier tier, long baselineNanos) {
        long base = Math.max(0L, baselineNanos);
        return switch (tier) {
            case PERFORMANCE -> base;
            case BALANCED -> base / 2L;
            case CONSERVATIVE -> base / 4L;
            case CRITICAL -> 0L;
        };
    }

    public static String reason(Tier tier, double frameP95Ms, double heapPercent) {
        return switch (tier) {
            case PERFORMANCE -> "headroom available; normal VYRO budget";
            case BALANCED -> frameP95Ms >= 25.0
                ? "frame-time pressure; optional VYRO work reduced"
                : "heap pressure; optional VYRO work reduced";
            case CONSERVATIVE -> heapPercent >= 80.0
                ? "high heap pressure; optional VYRO work heavily reduced"
                : "slow frames; optional VYRO work heavily reduced";
            case CRITICAL -> heapPercent >= 90.0
                ? "critical heap pressure; optional VYRO work paused"
                : "critical frame-time pressure; optional VYRO work paused";
        };
    }
}
