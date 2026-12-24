# VNAE native inference bridge contract

**Status:** The ARM64 native-plugin packaging probe and deterministic host JNI smoke test pass. The host test generates a known ONNX fixture and exercises native session creation, repeated inference, idempotent destroy, rejection of inference after destroy, malformed feature arrays (null, wrong length, NaN, infinity), empty/invalid model rejection, and the packaged ONNX Runtime C ABI. The JNI bridge now implements the create/infer/destroy path and checks the required public C-API functions. Capability bit 0 deliberately remains clear: the host test is not an Android/MojoLauncher runtime test, and the bridge must not be advertised as an active in-game inference capability until the same known-model lifecycle test passes inside the actual Android process.

## Process boundary

The Fabric mod owns the Java adapter and provider-neutral VNAE runtime. MojoLauncher's optional `git.mojo.natives` plugin supplies the native-library directory. The bridge runs inside the Minecraft process; it is not a separate service. The mod must explicitly load the JNI bridge only after user opt-in.

The bridge receives only small numeric telemetry snapshots. It must never receive Minecraft world objects, entity/player data, coordinates, screenshots, chat, credentials, or network state.

## Java-facing JNI surface

Implemented JNI methods:

- `nativeCreateSession(byte[] modelBytes)` creates a CPU-only ONNX Runtime session from an in-memory model and returns an opaque non-zero handle; invalid models or session-creation failures are rejected.
- `nativeInfer(long handle, float[] features)` accepts the fixed four-feature input and returns exactly two floats: `[actionId, confidence]`; malformed input/output and invalid handles are rejected with Java exceptions.
- `nativeDestroySession(long handle)` releases the session and native allocations. Java-side close is idempotent and clears the handle before destruction.
- `nativeProtocolVersion()` reports the JNI protocol version.
- `nativeCapabilities()` currently returns zero.
- `nativeOnnxRuntimeVersion()` dynamically opens the packaged runtime, verifies required function pointers in the pinned `OrtApi` table, and reads `OrtApiBase::GetVersionString`.

The deterministic host JNI smoke test exercises create/infer/repeat/destroy and malformed-input rejection. This does not prove that the bridge can be loaded through MojoLauncher's Android native-plugin path. Capability bit 0 MUST remain clear until the same known-model lifecycle test succeeds inside the actual Android/MojoLauncher process. No model provider or model weights are bundled, and normal client startup does not load the JNI library.

## Version 1 feature vector

Fixed order; normalized before inference:

| Index | Feature | Normalization |
|---:|---|---|
| 0 | frame p95 milliseconds | clamp 0..250, divide by 250 |
| 1 | heap percentage | clamp 0..100, divide by 100 |
| 2 | frame sample count | clamp 0..120, divide by 120 |
| 3 | pressure tier | enum ordinal divided by maximum valid ordinal |

The vector length is exactly four. `VnaeAiOnnxContract.encode` rejects missing samples and unknown heap telemetry (`-1`) rather than treating it as healthy memory; it clamps p95 to 250 ms and normalizes the remaining validated fields. Reject NaN, infinity, missing samples, and unknown schema versions. The schema identifier is `1`; keep it alongside the model manifest and do not silently change feature order.

## Version 1 output classes

The first output float must be an integer-valued class ID:

| ID | Meaning |
|---:|---|
| 0 | no change |
| 1 | lower cloud quality by one step |
| 2 | lower particle density by one step |
| 3 | lower render distance by one step |

The second output is confidence in 0..1. `VnaeAiOnnxContract.decode` rejects malformed output length, non-integer/unknown action IDs, non-finite values, and confidence outside the valid range. It derives a diagnostic reason from the observed pressure, but a valid output is still only advisory: the existing settings allowlist, one-step transaction, and 60-frame verification/rollback remain mandatory.

## Memory and execution rules

- Reserve a conservative upper-bound estimate before native model creation.
- Count model weights, ONNX Runtime state, tensors, scratch buffers, and native bridge allocations in the VNAE budget.
- The 1 GiB limit is an accounting ceiling, not OS-level enforcement. Measure process RSS and preserve headroom for Minecraft, launcher, GPU driver, and Android.
- Start with one inference thread and one intra-op thread. No per-frame calls; retain the 15-second minimum interval.
- Model load, inference, and destroy run off Minecraft's client/render thread.
- At most one request may be queued or executing.
- On memory pressure, model errors, unsupported ABI, missing plugin, failed library load, or invalid output, disable/unload inference and leave the game usable.
- Shutdown must not destroy a session while native inference is using it.

## Required tests before capability advertisement

1. JNI smoke test from the actual Minecraft/Fabric process through Mojo's native-library path, including the runtime-version diagnostic.
2. ABI test: verify arm64-v8a and fail closed on unsupported ABIs.
3. Model test: deterministic known input produces a known output from a tiny ONNX model.
4. Java contract tests: feature order/normalization, missing telemetry, malformed output length, NaN/Inf, invalid class IDs, and confidence bounds are covered by `VnaeAiOnnxContractTest`.
5. Lifecycle test: repeated create/infer/destroy and launcher shutdown do not leak sessions or crash.
6. Resource test: cold-load time, warm latency, CPU, peak RSS, and memory after unload on the actual device.
7. Gameplay A/B: same scene and settings with inference off/on; reject the backend if it worsens frame-time p95 or causes stutters.

Passing desktop tests or merely packaging/loading the JNI library does not satisfy the Android integration gate.
