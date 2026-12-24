package studio.minereal.vyro;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

public final class NativeSmokeTest {
    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static void assertPair(float[] actual, float first, float second) {
        require(actual != null && actual.length == 2, "expected exactly two output values");
        require(Math.abs(actual[0] - first) < 0.00001f, "unexpected first output: " + Arrays.toString(actual));
        require(Math.abs(actual[1] - second) < 0.00001f, "unexpected second output: " + Arrays.toString(actual));
    }

    private static void expectIllegalState(Runnable action, String message) {
        boolean rejected = false;
        try {
            action.run();
        } catch (IllegalStateException expected) {
            rejected = true;
        }
        require(rejected, message);
    }

    public static void main(String[] args) throws Exception {
        System.loadLibrary("vnae_jni");
        require(VnaeNativeProbe.nativeProtocolVersion() == 2, "JNI protocol mismatch");
        require(VnaeNativeProbe.nativeCapabilities() == 0,
            "capability bit must remain disabled before Android validation");
        String version = VnaeNativeProbe.nativeOnnxRuntimeVersion();
        require(version != null && !version.isBlank(), "ONNX Runtime C API did not load");

        byte[] model = Files.readAllBytes(Path.of(args[0]));
        long handle = VnaeOnnxNativeBackend.nativeCreateSession(model);
        require(handle != 0L, "native session creation failed");
        // The fixture copies features[0] to output confidence. Distinct inputs
        // must therefore produce distinct outputs through the real JNI/ORT path.
        assertPair(VnaeOnnxNativeBackend.nativeInfer(handle,
            new float[] {0.9f, 0.75f, 0.5f, 0.3f}), 2.0f, 0.9f);
        assertPair(VnaeOnnxNativeBackend.nativeInfer(handle,
            new float[] {0.4f, 0.2f, 0.3f, 0.1f}), 2.0f, 0.4f);
        assertPair(VnaeOnnxNativeBackend.nativeInfer(handle,
            new float[] {0.9f, 0.1f, 0.2f, 0.3f}), 2.0f, 0.9f);

        expectIllegalState(() -> VnaeOnnxNativeBackend.nativeInfer(handle, null),
            "null feature array was not rejected");
        expectIllegalState(() -> VnaeOnnxNativeBackend.nativeInfer(handle, new float[] {1f, 2f, 3f}),
            "wrong feature count was not rejected");
        expectIllegalState(() -> VnaeOnnxNativeBackend.nativeInfer(handle, new float[] {1f, Float.NaN, 3f, 4f}),
            "NaN feature was not rejected");
        expectIllegalState(() -> VnaeOnnxNativeBackend.nativeInfer(handle, new float[] {1f, 2f, Float.POSITIVE_INFINITY, 4f}),
            "infinite feature was not rejected");
        assertPair(VnaeOnnxNativeBackend.nativeInfer(handle,
            new float[] {0.65f, 0.75f, 0.5f, 0.3f}), 2.0f, 0.65f);

        VnaeOnnxNativeBackend.nativeDestroySession(handle);
        VnaeOnnxNativeBackend.nativeDestroySession(handle);

        boolean closedRejected = false;
        try {
            VnaeOnnxNativeBackend.nativeInfer(handle, new float[] {1f, 2f, 3f, 4f});
        } catch (IllegalStateException expected) {
            closedRejected = true;
        }
        require(closedRejected, "inference after destroy was not rejected");

        expectIllegalState(() -> VnaeOnnxNativeBackend.nativeCreateSession(new byte[] {1, 2, 3, 4}),
            "invalid ONNX bytes were not rejected");
        expectIllegalState(() -> VnaeOnnxNativeBackend.nativeCreateSession(new byte[0]),
            "empty ONNX model was not rejected");

        System.out.println("PASS: ONNX Runtime " + version
            + "; input-sensitive create/infer/repeat/destroy/closed-handle/malformed-input checks passed");
    }
}
