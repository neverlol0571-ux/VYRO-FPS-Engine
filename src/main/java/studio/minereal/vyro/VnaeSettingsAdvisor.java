package studio.minereal.vyro;

/** Conservative graphics advisor. It never mutates Minecraft options. */
public final class VnaeSettingsAdvisor {
    private VnaeSettingsAdvisor() {}

    public enum Action {
        REDUCE_CLOUD_QUALITY,
        REDUCE_PARTICLE_DENSITY,
        REDUCE_RENDER_DISTANCE_ONE_STEP,
        NO_CHANGE
    }

    public static Action recommend(double frameP95Ms, double heapPercent) {
        if (!Double.isFinite(frameP95Ms) || frameP95Ms <= 0.0) return Action.NO_CHANGE;
        if (heapPercent >= 85.0 || frameP95Ms >= 50.0) return Action.REDUCE_RENDER_DISTANCE_ONE_STEP;
        if (frameP95Ms >= 33.4 || heapPercent >= 80.0) return Action.REDUCE_PARTICLE_DENSITY;
        if (frameP95Ms >= 25.0) return Action.REDUCE_CLOUD_QUALITY;
        return Action.NO_CHANGE;
    }

    public static String describe(Action action) {
        return switch (action) {
            case REDUCE_CLOUD_QUALITY -> "consider lowering cloud quality by one level";
            case REDUCE_PARTICLE_DENSITY -> "consider reducing particle density by one level";
            case REDUCE_RENDER_DISTANCE_ONE_STEP -> "consider reducing render distance by one step";
            case NO_CHANGE -> "no graphics adjustment suggested";
        };
    }
}
