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
        assertPair(VnaeOnnxNativeBackend.nativeInfer(handle,
            new float[] {0.25f, 0.75f, 0.5f, 0.3f}), 0.25f, 0.75f);
        assertPair(VnaeOnnxNativeBackend.nativeInfer(handle,
            new float[] {0.1f, 0.2f, 0.3f, 0.4f}), 0.1f, 0.2f);
        VnaeOnnxNativeBackend.nativeDestroySession(handle);
        VnaeOnnxNativeBackend.nativeDestroySession(handle);

        boolean closedRejected = false;
        try {
            VnaeOnnxNativeBackend.nativeInfer(handle, new float[] {1f, 2f, 3f, 4f});
        } catch (IllegalStateException expected) {
            closedRejected = true;
        }
        require(closedRejected, "inference after destroy was not rejected");

        boolean invalidModelRejected = false;
        try {
            VnaeOnnxNativeBackend.nativeCreateSession(new byte[] {1, 2, 3, 4});
        } catch (IllegalStateException expected) {
            invalidModelRejected = true;
        }
        require(invalidModelRejected, "invalid ONNX bytes were not rejected");

        System.out.println("PASS: ONNX Runtime " + version
            + "; create/infer/repeat/destroy/invalid-input checks passed");
    }
}
