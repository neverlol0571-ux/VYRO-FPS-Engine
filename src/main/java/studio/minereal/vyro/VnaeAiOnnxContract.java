package studio.minereal.vyro;

/**
 * Versioned, provider-independent contract between VNAE telemetry and the first
 * compact ONNX classifier. This class does not load native code or run inference.
 */
public final class VnaeAiOnnxContract {
    public static final int SCHEMA_VERSION = 1;
    public static final int FEATURE_COUNT = 4;
    public static final int OUTPUT_COUNT = 2;

    private static final double MAX_FRAME_P95_MS = 250.0;
    private static final double MAX_SAMPLE_COUNT = 120.0;
    private static final int MAX_TIER_ORDINAL = VnaePolicy.Tier.CRITICAL.ordinal();

    private VnaeAiOnnxContract() {}

    /**
     * Encodes [frameP95/250, heapPercent/100, sampleCount/120, tierOrdinal/3].
     * Returns null when telemetry is incomplete; unknown heap (-1) is not
     * silently reinterpreted as healthy memory.
     */
    public static float[] encode(VnaeAiObservation observation) {
        if (observation == null || observation.heapPercent() < 0.0
            || observation.frameSamples() == 0) return null;

        double p95 = Math.min(MAX_FRAME_P95_MS, observation.frameP95Ms());
        return new float[] {
            (float) (p95 / MAX_FRAME_P95_MS),
            (float) (observation.heapPercent() / 100.0),
            (float) (observation.frameSamples() / MAX_SAMPLE_COUNT),
            (float) (observation.pressureTier().ordinal() / (double) MAX_TIER_ORDINAL)
        };
    }

    /**
     * Decodes [actionId, confidence]. Unknown, malformed, or non-finite model
     * output is rejected before it can become a VNAE proposal.
     */
    public static VnaeAiProposal decode(float[] output, VnaeAiObservation observation) {
        if (output == null || output.length != OUTPUT_COUNT || observation == null) {
            throw new IllegalArgumentException("Invalid ONNX output or observation");
        }
        float actionValue = output[0];
        float confidence = output[1];
        if (!Float.isFinite(actionValue) || !Float.isFinite(confidence)
            || actionValue != Math.rint(actionValue) || actionValue < 0.0f || actionValue > 3.0f
            || confidence < 0.0f || confidence > 1.0f) {
            throw new IllegalArgumentException("ONNX output is outside the VNAE contract");
        }

        VnaeAiProposal.Action action = switch ((int) actionValue) {
            case 0 -> VnaeAiProposal.Action.NO_CHANGE;
            case 1 -> VnaeAiProposal.Action.LOWER_CLOUD_QUALITY_ONE_STEP;
            case 2 -> VnaeAiProposal.Action.LOWER_PARTICLE_DENSITY_ONE_STEP;
            case 3 -> VnaeAiProposal.Action.LOWER_RENDER_DISTANCE_ONE_STEP;
            default -> throw new IllegalArgumentException("Unknown action ID");
        };
        return new VnaeAiProposal(action, confidence, reasonFor(action, observation));
    }

    private static VnaeAiProposal.Reason reasonFor(
        VnaeAiProposal.Action action, VnaeAiObservation observation
    ) {
        if (action == VnaeAiProposal.Action.NO_CHANGE) {
            return VnaeAiProposal.Reason.INSUFFICIENT_EVIDENCE;
        }
        boolean framePressure = observation.frameP95Ms() >= 33.4;
        boolean memoryPressure = observation.heapPercent() >= 80.0;
        if (framePressure && memoryPressure) return VnaeAiProposal.Reason.MIXED_PRESSURE;
        if (memoryPressure) return VnaeAiProposal.Reason.MEMORY_PRESSURE;
        return VnaeAiProposal.Reason.FRAME_TIME_PRESSURE;
    }
}
