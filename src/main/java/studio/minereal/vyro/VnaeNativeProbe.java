package studio.minereal.vyro;

/**
 * Explicit, opt-in JNI packaging probe.
 *
 * This class is never loaded during normal client startup. Protocol v1 currently
 * proves only that MojoLauncher's native-library search path can resolve VYRO's
 * library. Capability bit 0 stays clear until a real ONNX Runtime backend exists.
 */
public final class VnaeNativeProbe {
    public static final int PROTOCOL_VERSION = 1;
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
            if ((capabilities & CAPABILITY_ONNX_RUNTIME) == 0) {
                return new Result(true, version, capabilities,
                    "JNI loaded; ONNX Runtime is not linked in this packaging probe");
            }
            return new Result(true, version, capabilities, "JNI and ONNX capability advertised");
        } catch (LinkageError failure) {
            return new Result(false, 0, 0, failure.getClass().getSimpleName() + ": " + failure.getMessage());
        }
    }

    private static native int nativeProtocolVersion();
    private static native int nativeCapabilities();
}
