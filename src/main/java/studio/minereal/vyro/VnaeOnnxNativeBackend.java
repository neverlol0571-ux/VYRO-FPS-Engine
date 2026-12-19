package studio.minereal.vyro;

/**
 * Explicit JNI session wrapper for the ARM64 Mojo native-plugin bridge.
 * Call only from VNAE's background worker; never from a Minecraft/render thread.
 * Model contract: input "features" float32 [1,4], output "decision" float32 [1,2].
 */
public final class VnaeOnnxNativeBackend implements AutoCloseable {
    private long handle;

    private VnaeOnnxNativeBackend(long handle) {
        if (handle == 0L) throw new IllegalArgumentException("Invalid native session handle");
        this.handle = handle;
    }

    /** Creates a CPU-only, single-intra-op-thread session from an ONNX model byte array. */
    public static VnaeOnnxNativeBackend open(byte[] modelBytes) {
        if (modelBytes == null || modelBytes.length == 0) {
            throw new IllegalArgumentException("ONNX model is empty");
        }
        if (VnaeNativeProbe.PROTOCOL_VERSION != 2) {
            throw new IllegalStateException("Unsupported VNAE native bridge protocol");
        }
        VnaeNativeProbe.Result probe = VnaeNativeProbe.probe();
        if (!probe.loaded() || probe.protocolVersion() != 2 || probe.detail().contains("could not be opened")) {
            throw new IllegalStateException("VNAE native bridge is not ready: " + probe.detail());
        }
        return new VnaeOnnxNativeBackend(nativeCreateSession(modelBytes));
    }

    /** Executes one [1,4] -> [1,2] inference. Call on the bounded background worker only. */
    public synchronized float[] infer(float[] features) {
        if (handle == 0L) throw new IllegalStateException("ONNX session is closed");
        if (features == null || features.length != VnaeAiOnnxContract.FEATURE_COUNT) {
            throw new IllegalArgumentException("Expected exactly four ONNX input features");
        }
        for (float value : features) {
            if (!Float.isFinite(value)) throw new IllegalArgumentException("Non-finite ONNX input");
        }
        float[] output = nativeInfer(handle, features);
        if (output == null || output.length != VnaeAiOnnxContract.OUTPUT_COUNT) {
            throw new IllegalStateException("Native ONNX backend returned an invalid output");
        }
        return output;
    }

    @Override
    public synchronized void close() {
        long current = handle;
        handle = 0L;
        if (current != 0L) nativeDestroySession(current);
    }

    private static native long nativeCreateSession(byte[] modelBytes);
    private static native float[] nativeInfer(long handle, float[] features);
    private static native void nativeDestroySession(long handle);
}
