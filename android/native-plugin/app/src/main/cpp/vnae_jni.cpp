#include <jni.h>
#include <onnxruntime_c_api.h>

#include <dlfcn.h>

#include <atomic>
#include <cmath>
#include <cstdint>
#include <memory>
#include <mutex>
#include <string>
#include <unordered_map>
#include <vector>

namespace {
constexpr jint kBridgeProtocolVersion = 2;
// Keep disabled until the known-model Android create/infer/destroy test passes.
constexpr jint kCapabilities = 0;
constexpr char kInputName[] = "features";
constexpr char kOutputName[] = "decision";

using OrtGetApiBaseFn = const OrtApiBase* (ORT_API_CALL*)();

struct RuntimeProbe {
    void* library = nullptr;
    std::string version;
    const OrtApi* api = nullptr;
    bool available = false;
};

const RuntimeProbe& GetRuntimeProbe() {
    static std::once_flag once;
    static RuntimeProbe probe;
    std::call_once(once, [] {
        probe.library = dlopen("libonnxruntime.so", RTLD_NOW | RTLD_LOCAL);
        if (probe.library == nullptr) return;

        auto get_api_base = reinterpret_cast<OrtGetApiBaseFn>(
            dlsym(probe.library, "OrtGetApiBase"));
        if (get_api_base == nullptr) return;

        const OrtApiBase* base = get_api_base();
        if (base == nullptr || base->GetApi == nullptr ||
            base->GetVersionString == nullptr) return;

        const OrtApi* api = base->GetApi(ORT_API_VERSION);
        if (api == nullptr ||
            api->CreateEnv == nullptr ||
            api->CreateSessionOptions == nullptr ||
            api->SetIntraOpNumThreads == nullptr ||
            api->SetInterOpNumThreads == nullptr ||
            api->SetSessionExecutionMode == nullptr ||
            api->CreateSessionFromArray == nullptr ||
            api->CreateCpuMemoryInfo == nullptr ||
            api->CreateTensorWithDataAsOrtValue == nullptr ||
            api->Run == nullptr ||
            api->GetTensorTypeAndShape == nullptr ||
            api->GetDimensionsCount == nullptr ||
            api->GetDimensions == nullptr ||
            api->GetTensorElementType == nullptr ||
            api->GetTensorMutableData == nullptr ||
            api->GetErrorMessage == nullptr ||
            api->ReleaseEnv == nullptr ||
            api->ReleaseSessionOptions == nullptr ||
            api->ReleaseSession == nullptr ||
            api->ReleaseMemoryInfo == nullptr ||
            api->ReleaseValue == nullptr ||
            api->ReleaseTensorTypeAndShapeInfo == nullptr ||
            api->ReleaseStatus == nullptr) return;

        const char* version = base->GetVersionString();
        if (version == nullptr || version[0] == '\0') return;
        probe.version = version;
        probe.api = api;
        probe.available = true;
    });
    return probe;
}

void ThrowJava(JNIEnv* env, const char* message) {
    jclass type = env->FindClass("java/lang/IllegalStateException");
    if (type != nullptr) env->ThrowNew(type, message);
}

bool CheckStatus(JNIEnv* env, const OrtApi* api, OrtStatus* status, const char* operation) {
    if (status == nullptr) return true;
    const char* detail = api->GetErrorMessage(status);
    std::string message(operation);
    message += ": ";
    message += detail == nullptr ? "ONNX Runtime error" : detail;
    api->ReleaseStatus(status);
    ThrowJava(env, message.c_str());
    return false;
}

struct NativeSession {
    const OrtApi* api = nullptr;
    OrtEnv* env = nullptr;
    OrtSessionOptions* options = nullptr;
    OrtSession* session = nullptr;
    OrtMemoryInfo* memory = nullptr;
    std::mutex inferenceMutex;

    ~NativeSession() {
        if (api == nullptr) return;
        if (memory != nullptr) api->ReleaseMemoryInfo(memory);
        if (session != nullptr) api->ReleaseSession(session);
        if (options != nullptr) api->ReleaseSessionOptions(options);
        if (env != nullptr) api->ReleaseEnv(env);
    }
};

std::mutex gSessionsMutex;
std::unordered_map<jlong, std::shared_ptr<NativeSession>> gSessions;
std::atomic<jlong> gNextHandle{1};

std::shared_ptr<NativeSession> FindSession(jlong handle) {
    std::lock_guard<std::mutex> lock(gSessionsMutex);
    auto it = gSessions.find(handle);
    return it == gSessions.end() ? nullptr : it->second;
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

extern "C" JNIEXPORT jlong JNICALL
Java_studio_minereal_vyro_VnaeOnnxNativeBackend_nativeCreateSession(
    JNIEnv* env, jclass, jbyteArray modelBytes) {
    if (modelBytes == nullptr || env->GetArrayLength(modelBytes) <= 0) {
        ThrowJava(env, "ONNX model bytes are empty");
        return 0;
    }

    const RuntimeProbe& probe = GetRuntimeProbe();
    if (!probe.available || probe.api == nullptr) {
        ThrowJava(env, "ONNX Runtime C API is unavailable");
        return 0;
    }

    jsize length = env->GetArrayLength(modelBytes);
    std::vector<jbyte> model(static_cast<size_t>(length));
    env->GetByteArrayRegion(modelBytes, 0, length, model.data());
    if (env->ExceptionCheck()) return 0;

    auto state = std::make_shared<NativeSession>();
    state->api = probe.api;
    const OrtApi* api = state->api;

    if (!CheckStatus(env, api, api->CreateEnv(ORT_LOGGING_LEVEL_WARNING,
            "VNAE", &state->env), "CreateEnv")) return 0;
    if (!CheckStatus(env, api, api->CreateSessionOptions(&state->options),
            "CreateSessionOptions")) return 0;
    if (!CheckStatus(env, api, api->SetIntraOpNumThreads(state->options, 1),
            "SetIntraOpNumThreads")) return 0;
    if (!CheckStatus(env, api, api->SetInterOpNumThreads(state->options, 1),
            "SetInterOpNumThreads")) return 0;
    if (!CheckStatus(env, api, api->SetSessionExecutionMode(state->options, ORT_SEQUENTIAL),
            "SetSessionExecutionMode")) return 0;
    if (!CheckStatus(env, api, api->CreateSessionFromArray(state->env,
            model.data(), model.size(), state->options, &state->session),
            "CreateSessionFromArray")) return 0;
    if (!CheckStatus(env, api, api->CreateCpuMemoryInfo(
            OrtArenaAllocator, OrtMemTypeDefault, &state->memory),
            "CreateCpuMemoryInfo")) return 0;

    jlong handle = gNextHandle.fetch_add(1);
    if (handle <= 0) {
        ThrowJava(env, "Native session handle space exhausted");
        return 0;
    }
    {
        std::lock_guard<std::mutex> lock(gSessionsMutex);
        gSessions.emplace(handle, std::move(state));
    }
    return handle;
}

extern "C" JNIEXPORT jfloatArray JNICALL
Java_studio_minereal_vyro_VnaeOnnxNativeBackend_nativeInfer(
    JNIEnv* env, jclass, jlong handle, jfloatArray features) {
    if (features == nullptr || env->GetArrayLength(features) != 4) {
        ThrowJava(env, "VNAE ONNX input must contain exactly four floats");
        return nullptr;
    }
    auto state = FindSession(handle);
    if (state == nullptr) {
        ThrowJava(env, "Unknown or closed VNAE ONNX session");
        return nullptr;
    }

    std::lock_guard<std::mutex> lock(state->inferenceMutex);
    const OrtApi* api = state->api;
    jfloat input[4];
    env->GetFloatArrayRegion(features, 0, 4, input);
    if (env->ExceptionCheck()) return nullptr;
    for (float value : input) {
        if (!std::isfinite(value)) {
            ThrowJava(env, "VNAE ONNX input contains a non-finite value");
            return nullptr;
        }
    }

    const int64_t inputShape[] = {1, 4};
    OrtValue* inputTensor = nullptr;
    OrtValue* outputTensor = nullptr;
    OrtTensorTypeAndShapeInfo* outputInfo = nullptr;
    const char* inputNames[] = {kInputName};
    const char* outputNames[] = {kOutputName};
    const OrtValue* inputValues[] = {nullptr};
    OrtValue* outputValues[] = {nullptr};

    if (!CheckStatus(env, api, api->CreateTensorWithDataAsOrtValue(
            state->memory, input, sizeof(input), inputShape, 2,
            ONNX_TENSOR_ELEMENT_DATA_TYPE_FLOAT, &inputTensor),
            "Create input tensor")) return nullptr;
    inputValues[0] = inputTensor;

    bool ok = CheckStatus(env, api, api->Run(state->session, nullptr,
        inputNames, inputValues, 1, outputNames, 1, outputValues), "Run");
    if (ok) outputTensor = outputValues[0];

    float result[2] = {};
    if (ok && outputTensor == nullptr) {
        ThrowJava(env, "ONNX model returned no output tensor");
        ok = false;
    }
    if (ok) ok = CheckStatus(env, api,
        api->GetTensorTypeAndShape(outputTensor, &outputInfo), "Get output shape");
    if (ok) {
        size_t dimensionsCount = 0;
        int64_t dimensions[2] = {};
        enum ONNXTensorElementDataType elementType = ONNX_TENSOR_ELEMENT_DATA_TYPE_UNDEFINED;
        ok = CheckStatus(env, api, api->GetDimensionsCount(outputInfo, &dimensionsCount),
            "Get output rank");
        if (ok && dimensionsCount != 2) {
            ThrowJava(env, "ONNX output must have rank 2 and shape [1,2]");
            ok = false;
        }
        if (ok) ok = CheckStatus(env, api,
            api->GetDimensions(outputInfo, dimensions, 2), "Get output dimensions");
        if (ok && (dimensions[0] != 1 || dimensions[1] != 2)) {
            ThrowJava(env, "ONNX output must have shape [1,2]");
            ok = false;
        }
        if (ok) ok = CheckStatus(env, api,
            api->GetTensorElementType(outputInfo, &elementType), "Get output type");
        if (ok && elementType != ONNX_TENSOR_ELEMENT_DATA_TYPE_FLOAT) {
            ThrowJava(env, "ONNX output must use float32");
            ok = false;
        }
        if (ok) {
            void* data = nullptr;
            ok = CheckStatus(env, api, api->GetTensorMutableData(outputTensor, &data),
                "Get output data");
            if (ok && data == nullptr) {
                ThrowJava(env, "ONNX output data is null");
                ok = false;
            }
            if (ok) {
                const auto* values = static_cast<const float*>(data);
                result[0] = values[0];
                result[1] = values[1];
                if (!std::isfinite(result[0]) || !std::isfinite(result[1])) {
                    ThrowJava(env, "ONNX output contains non-finite values");
                    ok = false;
                }
            }
        }
    }

    if (outputInfo != nullptr) api->ReleaseTensorTypeAndShapeInfo(outputInfo);
    if (outputTensor != nullptr) api->ReleaseValue(outputTensor);
    api->ReleaseValue(inputTensor);
    if (!ok || env->ExceptionCheck()) return nullptr;

    jfloatArray output = env->NewFloatArray(2);
    if (output != nullptr) env->SetFloatArrayRegion(output, 0, 2, result);
    return output;
}

extern "C" JNIEXPORT void JNICALL
Java_studio_minereal_vyro_VnaeOnnxNativeBackend_nativeDestroySession(
    JNIEnv*, jclass, jlong handle) {
    std::shared_ptr<NativeSession> state;
    {
        std::lock_guard<std::mutex> lock(gSessionsMutex);
        auto it = gSessions.find(handle);
        if (it == gSessions.end()) return;
        state = std::move(it->second);
        gSessions.erase(it);
    }
    // A concurrent inference retains its shared_ptr and mutex until it exits.
    // NativeSession is released only after the final caller drops its reference.
    state.reset();
}
