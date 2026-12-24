package studio.minereal.vyro;

public final class VnaeOnnxNativeBackend {
    private VnaeOnnxNativeBackend() {}
    public static native long nativeCreateSession(byte[] modelBytes);
    public static native float[] nativeInfer(long handle, float[] features);
    public static native void nativeDestroySession(long handle);
}
