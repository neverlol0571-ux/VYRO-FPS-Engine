# ADR-001: Android inference backend for VNAE

**Status:** Accepted for prototype direction; implementation is not yet integrated.

## Decision

Use ONNX Runtime Android as the first candidate for a compact, numeric performance-policy model. Keep `VnaeAiModel` and `VnaeAiModelProvider` provider-neutral. Do not bind the core Fabric mod to llama.cpp or to ONNX classes.

The first model is a small tabular classifier/regressor over aggregated performance telemetry, not a chat model. Its output is a typed recommendation which is revalidated by the existing client-thread graphics transaction. It does not need screenshots, raw world coordinates, player locations, chat, or network data.

## Why this first

- The initial task is bounded numeric inference (frame-time/heap pressure to a conservative graphics proposal), not free-form language generation.
- ONNX Runtime publishes an Android package with Java and native APIs and supports model files in ONNX format.
- llama.cpp has a documented Android arm64-v8a NDK build and is a reasonable later option if a compact GGUF language model is actually needed. A language model would add tokenizer, context/KV-cache, and generation costs without improving the first numeric policy task.
- Neither project can be assumed to load from a Fabric JAR merely because the Android launcher itself runs on ARM64.

## Android packaging gate

ONNX Runtime's Android artifact is an Android AAR containing Java classes and ABI-specific native libraries. The current repository builds a Fabric mod JAR, not an Android application. Therefore the AAR cannot simply be added as an ordinary `modImplementation` dependency and expected to work in MojoLauncher.

### Confirmed launcher capability (source inspection)

The current public MojoLauncher `v3_openjdk` source contains a native-plugin mechanism:

- `LibraryPlugin.discoverPlugin()` resolves an installed plugin APK's `nativeLibraryDir`.
- `GameRunner` recognizes the `git.mojo.natives` plugin and adds its native-library directory to the Java native library search path through `JREUtils.setLibraryOverrides()` and `-Djava.library.path`.
- `NativesExtractor.extractFromAar()` extracts ABI-matched `jni/<abi>/` libraries from AARs, but the inspected call site is the launcher's own declared game-native dependency flow. This does **not** mean an arbitrary Fabric mod JAR can register an AAR for extraction.

This confirms a plausible route for native `.so` availability through a companion native plugin APK, but it does not yet solve delivery of ONNX Runtime's Java API classes into the Minecraft process. The plugin's native directory is not automatically a Java classpath entry. Do not claim that ONNX Runtime can already be loaded by VYRO.

### Required packaging spike

1. Build a minimal ARM64 companion plugin APK exposing only the ONNX Runtime native libraries in its `nativeLibraryDir`.
2. Verify MojoLauncher discovers the plugin under the exact `git.mojo.natives` contract and that its Java process receives the expected native search path.
3. Separately prove how the ONNX Java API classes become visible to the Minecraft mod classloader. Options to evaluate: a tiny Java bridge bundled/shaded into the mod with a compatible ONNX API JAR, or a local-only companion service. Do not assume either works until tested.
4. Load a tiny ONNX model and measure actual native RSS, inference latency, and shutdown on the target launcher.

Do not extract arbitrary native binaries from the mod JAR and call `System.load` as an assumed solution. Android linker namespaces, app-private paths, transitive libraries, plugin installation and launcher classloaders must be validated first.

## Model and memory contract

- Model inputs are a compact immutable snapshot: frame p95/average, sample count, heap pressure, VNAE work-budget tier, and explicitly available graphics-option values.
- No per-frame inference. Minimum interval remains 15 seconds initially; adapt only after profiling.
- Model weights, runtime state, temporary tensors, and all inference scratch buffers count toward the 1 GiB VNAE ceiling.
- The 1 GiB is a hard VNAE accounting ceiling, not a guarantee that Android has that much free RAM. JVM heap, game native memory, GPU driver allocations, launcher, and OS remain outside that budget and must be monitored separately.
- If total memory pressure is high, unload or suspend inference before it harms the game.
- Inference must never execute on Minecraft's render or client thread.
- The model returns only typed proposals; it cannot call Minecraft APIs or change settings itself.

## Validation gates

1. Build the Android ARM64 backend and load a tiny known ONNX test model.
2. Run inference repeatedly and measure cold-load time, warm latency, CPU use, native RSS, and unload behavior on the actual launcher/device.
3. Verify that the runtime's measured resident footprint is within its declared upper bound; reject providers that cannot account for it.
4. Verify that disabled/unloaded VNAE has no inference thread and no native runtime loaded.
5. Compare identical game scenes with inference disabled/enabled. If inference increases frame-time p95 or causes stutters, suspend it.
6. Only after these gates pass, integrate model proposals with the existing reversible settings transaction.

## Explicit non-goals for the first model

- No conversational assistant or free-form generated commands.
- No screenshot capture or continuous computer vision.
- No hidden/off-screen player or entity tracking, ESP, combat assistance, anti-cheat bypass, or server-state inspection.
- No automatic changes to gameplay, physics, networking, or other mods.

## References

- ONNX Runtime Android installation: https://onnxruntime.ai/docs/install/
- ONNX Runtime mobile deployment workflow: https://onnxruntime.ai/docs/tutorials/mobile/
- llama.cpp Android build documentation: https://github.com/ggml-org/llama.cpp/blob/master/docs/android.md
- MojoLauncher project and launcher roadmap: https://github.com/MojoLauncher/MojoLauncher

This decision is a prototype direction, not a claim that ONNX Runtime is already bundled or usable from the current mod JAR.
