#include <jni.h>

#include <dlfcn.h>

#include <mutex>
#include <string>

namespace {
constexpr jint kBridgeProtocolVersion = 1;
// Capability bit 0 means a complete, tested inference backend. Merely finding
// the ONNX Runtime shared library must never advertise model inference.
constexpr jint kCapabilities = 0;

using OrtGetApiBaseFn = const void* (*)();

struct RuntimeProbe {
    void* library = nullptr;
    std::string version;
    bool available = false;
};

const RuntimeProbe& GetRuntimeProbe() {
    static std::once_flag once;
    static RuntimeProbe probe;
    std::call_once(once, [] {
        // Keep the handle for the process lifetime. Closing a runtime library
        // while any JNI caller could still hold an ORT object is unsafe.
        probe.library = dlopen("libonnxruntime.so", RTLD_NOW | RTLD_LOCAL);
        if (probe.library == nullptr) return;

        auto get_api_base = reinterpret_cast<OrtGetApiBaseFn>(
            dlsym(probe.library, "OrtGetApiBase"));
        if (get_api_base == nullptr) return;

        // OrtApiBase is a stable two-function public C-ABI structure. Read
        // only GetVersionString here; no OrtApi/session ABI is guessed.
        struct OrtApiBasePrefix {
            const void* (*get_api)(unsigned int);
            const char* (*get_version_string)();
        };
        const auto* base = static_cast<const OrtApiBasePrefix*>(get_api_base());
        if (base == nullptr || base->get_version_string == nullptr) return;

        const char* version = base->get_version_string();
        if (version == nullptr || version[0] == '\0') return;
        probe.version = version;
        probe.available = true;
    });
    return probe;
}
}  // namespace

extern "C" JNIEXPORT jint JNICALL
Java_studio_minereal_vyro_VnaeNativeProbe_nativeProtocolVersion(JNIEnv*, jclass) {
    return kBridgeProtocolVersion;
}

extern "C" JNIEXPORT jint JNICALL
Java_studio_minereal_vyro_VnaeNativeProbe_nativeCapabilities(JNIEnv*, jclass) {
    return kCapabilities;
}

extern "C" JNIEXPORT jstring JNICALL
Java_studio_minereal_vyro_VnaeNativeProbe_nativeOnnxRuntimeVersion(JNIEnv* env, jclass) {
    const RuntimeProbe& probe = GetRuntimeProbe();
    if (!probe.available) return nullptr;
    return env->NewStringUTF(probe.version.c_str());
}
