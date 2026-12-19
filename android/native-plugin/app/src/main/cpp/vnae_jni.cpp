#include <jni.h>

namespace {
constexpr jint kBridgeProtocolVersion = 1;
// Capability bit 0 is reserved for a real ONNX Runtime backend. It remains
// unset in this packaging probe; this library is not an AI inference engine.
constexpr jint kCapabilities = 0;
}

extern "C" JNIEXPORT jint JNICALL
Java_studio_minereal_vyro_VnaeNativeProbe_nativeProtocolVersion(JNIEnv*, jclass) {
    return kBridgeProtocolVersion;
}

extern "C" JNIEXPORT jint JNICALL
Java_studio_minereal_vyro_VnaeNativeProbe_nativeCapabilities(JNIEnv*, jclass) {
    return kCapabilities;
}
