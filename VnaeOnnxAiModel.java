package studio.minereal.vyro;

/**
 * Adapter from the versioned VNAE telemetry contract to the native ONNX session.
 * Construct/load this model only from VNAE's low-priority worker, never from a
 * Minecraft client or render callback.
 */
public final class VnaeOnnxAiModel implements VnaeAiModel {
    public static final String MODEL_ID = "vnae-onnx-telemetry-v1";

    private final VnaeOnnxNativeBackend backend;
    private final long accountedResidentBytes;
    private volatile boolean closed;

    private VnaeOnnxAiModel(VnaeOnnxNativeBackend backend, long accountedResidentBytes) {
        this.backend = backend;
        this.accountedResidentBytes = accountedResidentBytes;
    }

    /**
     * Opens a supplied, version-compatible model. The caller must reserve a
     * conservative memory estimate before calling this method. The estimate
     * must include model/session/runtime/tensor overhead, not just file size.
     */
    public static VnaeOnnxAiModel open(byte[] modelBytes, long accountedResidentBytes) {
        if (modelBytes == null || modelBytes.length == 0) {
            throw new IllegalArgumentException("ONNX model bytes are empty");
        }
        if (accountedResidentBytes < modelBytes.length) {
            throw new IllegalArgumentException("Resident-memory estimate is smaller than the model file");
        }
        VnaeOnnxNativeBackend backend = VnaeOnnxNativeBackend.open(modelBytes);
        return new VnaeOnnxAiModel(backend, accountedResidentBytes);
    }

    @Override
    public String modelId() {
        return MODEL_ID;
    }

    @Override
    public long residentBytes() {
        return accountedResidentBytes;
    }

    @Override
    public VnaeAiProposal infer(VnaeAiObservation observation) {
        if (closed) throw new IllegalStateException("VNAE ONNX model is closed");
        float[] features = VnaeAiOnnxContract.encode(observation);
        if (features == null) return null;
        float[] output = backend.infer(features);
        return VnaeAiOnnxContract.decode(output, observation);
    }

    @Override
    public void close() {
        if (closed) return;
        closed = true;
        backend.close();
    }
}
