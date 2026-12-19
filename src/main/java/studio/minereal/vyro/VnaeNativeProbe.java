package studio.minereal.vyro;

/**
 * Explicit, opt-in JNI packaging/runtime probe.
 *
 * This class is never loaded during normal client startup. Protocol v1 proves
 * that MojoLauncher's native-library search path resolves VYRO's JNI library.
 * It also checks whether the ONNX Runtime C ABI can be opened. That check does
 * not create a session or run a model; capability bit 0 therefore stays clear.
 */
public final class VnaeNativeProbe {
    public static final int PROTOCOL_VERSION = 2;
    public static final int CAPABILITY_ONNX_RUNTIME = 1;

    private VnaeNativeProbe() {}

    public record Result(boolean loaded, int protocolVersion, int capabilities, String detail) {}

    public static Result probe() {
        String architecture = System.getProperty("os.arch", "unknown");
        if (!architecture.equalsIgnoreCase("aarch64")
            && !architecture.equalsIgnoreCase("arm64")) {
            return new Result(false, 0, 0, "Unsupported architecture: " + architecture);
        }

        try {
            System.loadLibrary("vnae_jni");
            int version = nativeProtocolVersion();
            int capabilities = nativeCapabilities();
            if (version != PROTOCOL_VERSION) {
                return new Result(false, version, capabilities, "JNI protocol mismatch");
            }

            String runtimeVersion = nativeOnnxRuntimeVersion();
            if (runtimeVersion == null || runtimeVersion.isBlank()) {
                return new Result(true, version, capabilities,
                    "JNI loaded; ONNX Runtime C ABI could not be opened; inference unavailable");
            }
            return new Result(true, version, capabilities,
                "ONNX Runtime " + runtimeVersion + " loaded; session API is packaged; deterministic model validation is still pending");
        } catch (LinkageError failure) {
            return new Result(false, 0, 0,
                failure.getClass().getSimpleName() + ": " + failure.getMessage());
        }
    }

    private static native int nativeProtocolVersion();
    private static native int nativeCapabilities();
    private static native String nativeOnnxRuntimeVersion();
}
