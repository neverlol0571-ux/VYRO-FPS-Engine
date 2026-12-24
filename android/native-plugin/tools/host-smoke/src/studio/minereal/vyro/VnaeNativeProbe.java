package studio.minereal.vyro;

public final class VnaeNativeProbe {
    private VnaeNativeProbe() {}
    public static native int nativeProtocolVersion();
    public static native int nativeCapabilities();
    public static native String nativeOnnxRuntimeVersion();
}
