# VNAE native inference bridge contract (prototype)

**Status:** Interface proposal only. No JNI library, Android plugin APK, or ONNX model is included yet.

## Process boundary

The Fabric mod owns the Java adapter and the provider-neutral VNAE runtime. MojoLauncher's optional `git.mojo.natives` plugin supplies the ARM64 native-library directory. The native bridge runs inside the Minecraft process; it is not a separate service.

The bridge receives only small numeric telemetry snapshots. It must never receive Minecraft world objects, entity/player data, coordinates, screenshots, chat, or network state.

## Java-facing JNI surface

Proposed Java adapter methods:

- `nativeCreate(String modelPath, long memoryLimitBytes, int intraOpThreads)` returns an opaque non-zero handle or zero on failure.
- `nativeInfer(long handle, float[] features)` returns exactly two finite floats: `[actionId, confidence]`; malformed output is rejected.
- `nativeDestroy(long handle)` releases the session and all native allocations. It is idempotent for a zero/invalid handle.

The adapter must validate every argument and result before exposing a VnaeAiProposal. JNI exceptions are caught at the provider boundary and count toward the existing consecutive-failure circuit breaker. The native bridge must not call Minecraft APIs.

## Version 1 feature vector

Fixed order; normalized before inference:

| Index | Feature | Normalization |
|---:|---|---|
| 0 | frame p95 milliseconds | clamp 0..250, divide by 250 |
| 1 | heap percentage | clamp 0..100, divide by 100 |
| 2 | frame sample count | clamp 0..120, divide by 120 |
| 3 | pressure tier | enum ordinal divided by maximum valid ordinal |

The vector length is exactly four. Reject NaN, infinity, missing samples, and unknown schema versions. Keep a versioned schema identifier alongside the model manifest; do not silently change feature order.

## Version 1 output classes

The first output float must be an integer-valued class ID:

| ID | Meaning |
|---:|---|
| 0 | no change |
| 1 | lower cloud quality by one step |
| 2 | lower particle density by one step |
| 3 | lower render distance by one step |

The second output is confidence in 0..1. Reject unknown action IDs, non-finite confidence, and confidence outside the valid range. A valid output is still only advisory: the existing settings allowlist, one-step transaction, and 60-frame verification/rollback remain mandatory.

## Memory and execution rules

- The provider reserves a conservative upper-bound estimate before native model creation.
- Count model weights, ONNX Runtime state, tensors, scratch buffers, and native bridge allocations in the VNAE budget.
- The 1 GiB limit is an accounting ceiling, not OS-level enforcement. Measure process RSS on the target device and reserve headroom for Minecraft, launcher, GPU driver, and Android.
- Start with one inference thread and one intra-op thread. No per-frame calls; retain the 15-second minimum interval.
- Model load, inference, and destroy run off Minecraft's client/render thread.
- At most one request may be queued or executing. Do not copy large buffers or allocate per frame.
- On memory pressure, model errors, unsupported ABI, missing plugin, failed library load, or invalid output, disable/unload inference and leave the game usable.
- Shutdown must wait for or safely cancel in-flight native work before freeing its model/session handle. Never destroy a session while native inference is using it.

## Required tests before integration

1. JNI smoke test: load library from the MojoLauncher plugin path and invoke a no-op native method.
2. ABI test: verify only arm64-v8a is selected and unsupported ABIs fail closed.
3. Model test: deterministic known input produces a known output from a tiny ONNX model.
4. Contract tests: malformed feature lengths, NaN/Inf, invalid class IDs, and confidence bounds are rejected.
5. Lifecycle test: repeated create/infer/destroy, cancellation, and launcher shutdown do not leak sessions or crash.
6. Resource test: measure cold-load time, warm latency, CPU, peak RSS, and memory after unload on the actual device.
7. Gameplay A/B: same scene and settings with inference off/on; reject the backend if it worsens frame-time p95 or causes stutters.

Passing a desktop unit test or merely loading the JNI library does not satisfy the Android integration gate.
