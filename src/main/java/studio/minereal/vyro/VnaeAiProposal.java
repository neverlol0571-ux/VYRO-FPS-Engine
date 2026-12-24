package studio.minereal.vyro;

/** Typed, advisory output. The inference worker cannot apply settings directly. */
public record VnaeAiProposal(Action action, double confidence, Reason reason) {
    public enum Action {
        NO_CHANGE, LOWER_CLOUD_QUALITY_ONE_STEP, LOWER_PARTICLE_DENSITY_ONE_STEP,
        LOWER_RENDER_DISTANCE_ONE_STEP
    }
    public enum Reason { FRAME_TIME_PRESSURE, MEMORY_PRESSURE, MIXED_PRESSURE, INSUFFICIENT_EVIDENCE }

    public VnaeAiProposal {
        if (action == null || reason == null) throw new IllegalArgumentException("action and reason are required");
        if (!Double.isFinite(confidence) || confidence < 0.0 || confidence > 1.0) {
            throw new IllegalArgumentException("confidence must be within 0..1");
        }
    }

    public boolean isActionable() {
        return action != Action.NO_CHANGE && confidence >= 0.65;
    }
}
