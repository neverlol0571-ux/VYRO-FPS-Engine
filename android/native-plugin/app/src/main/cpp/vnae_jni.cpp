#include <jni.h>
#include <onnxruntime_c_api.h>

#include <dlfcn.h>

#include <mutex>
#include <string>

namespace {
constexpr jint kBridgeProtocolVersion = 1;
// Capability bit 0 means a complete, tested inference backend. Merely finding
// the ONNX Runtime shared library or its API table must never advertise inference.
constexpr jint kCapabilities = 0;

using OrtGetApiBaseFn = const OrtApiBase* (ORT_API_CALL*)();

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

        // Use the exact pinned public header extracted from the ONNX Runtime
        // Android AAR. Do not mirror OrtApiBase layout or calling conventions.
        const OrtApiBase* base = get_api_base();
        if (base == nullptr || base->GetApi == nullptr ||
            base->GetVersionString == nullptr) return;

        // Verify the exact API table and every primitive needed by the planned
        // session/tensor/run path. This is still only an ABI readiness probe:
        // no environment, session, model, tensor, or inference is created here.
        const OrtApi* api = base->GetApi(ORT_API_VERSION);
        if (api == nullptr ||
            api->CreateEnv == nullptr ||
            api->CreateSessionOptions == nullptr ||
            api->SetIntraOpNumThreads == nullptr ||
            api->CreateSession == nullptr ||
            api->CreateCpuMemoryInfo == nullptr ||
            api->CreateTensorWithDataAsOrtValue == nullptr ||
            api->Run == nullptr ||
            api->GetTensorTypeAndShape == nullptr ||
            api->GetDimensionsCount == nullptr ||
            api->GetDimensions == nullptr ||
            api->GetTensorElementType == nullptr ||
            api->GetTensorMutableData == nullptr ||
            api->ReleaseEnv == nullptr ||
            api->ReleaseSessionOptions == nullptr ||
            api->ReleaseSession == nullptr ||
            api->ReleaseMemoryInfo == nullptr ||
            api->ReleaseValue == nullptr ||
            api->ReleaseTensorTypeAndShapeInfo == nullptr ||
            api->ReleaseStatus == nullptr) return;

        const char* version = base->GetVersionString();
        if (version == nullptr || version[0] == '\\0') return;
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
