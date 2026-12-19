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

### Verified native-plugin packaging contract

The official public `MojoLauncher/NativesPlugin` project provides a concrete packaging template. Its Android application uses:

- `namespace 'git.mojo.natives'` and `applicationId "git.mojo.natives"`;
- `android:hasCode="false"` and `android:extractNativeLibs="true"` in the manifest;
- `implementation fileTree(dir: 'libs', include: '*.aar')` to package the native AAR payload;
- a CI workflow that downloads the successful `libraries-release` artifact from `MojoLauncher/NativesBuilder` (`build.yml`) into `app/libs` before building the APK.

The VYRO packaging probe now mirrors this dependency path: it downloads the upstream AAR artifact, includes all ABIs instead of filtering the replacement APK to ARM64 only, and verifies that every `.so` found under each AAR's `jni/<abi>/` path is present in the resulting APK. The probe additionally verifies its own ARM64 JNI library and exported handshake symbols. This is a packaging-preservation check, not yet a full launcher runtime test.

**Important installation constraint:** MojoLauncher discovers the native plugin by the exact application ID `git.mojo.natives`. A VYRO-specific APK using that same ID cannot be installed side-by-side with the official NativesPlugin APK; Android treats them as the same application. The safe implementation route is therefore a controlled fork/build of the official plugin, preserving its existing native libraries and adding VYRO's ARM64 bridge. It must not be presented as an independent companion app that can coexist with the upstream plugin.

Before distributing such an APK, compare the upstream plugin's current native-library set and packaging workflow, preserve its functionality, and clearly identify that installing the VYRO-enabled build replaces the currently installed native plugin. Do not ask users to replace it until the complete VYRO bridge has passed launcher smoke tests.

### Preferred prototype route: JNI bridge, not ONNX Java API

The launcher source confirms that the native-plugin directory is appended to the Java native search path. It does not expose plugin APK classes to Fabric's mod classloader. Therefore the first packaging spike should avoid depending on ONNX Runtime's Java API entirely:

- Keep a small Java adapter class inside the Fabric mod. It declares a narrow native interface and implements the provider-neutral VnaeAiModel contract.
- Build a companion ARM64 plugin APK with git.mojo.natives as its application ID. Its native library directory contains a VYRO JNI bridge and the ONNX Runtime native implementation.
- The JNI bridge calls the ONNX Runtime C API directly. Prefer a statically linked ONNX Runtime build if supported by the Android NDK configuration; this can avoid relying on Android resolving a separate libonnxruntime.so dependency. If using a shared library, explicitly test its transitive dependency loading in MojoLauncher rather than assuming java.library.path alone is sufficient.
- The Java adapter calls System.loadLibrary("vnae_jni") only after a capability check, then creates/destroys a native session and passes only bounded numeric input/output arrays. No Minecraft objects cross JNI.
- Keep the native ABI restricted to arm64-v8a for the first device spike. Fail closed on unsupported ABI, missing plugin, missing library, model mismatch, or native initialization failure. The mod must continue working with VNAE AI unavailable.

This route avoids requiring ONNX Runtime Java classes in the mod classloader. It is still a hypothesis until the JNI library loads and completes a real inference inside the target launcher.

### Required packaging spike

1. Build a minimal ARM64 companion plugin APK with the exact package ID git.mojo.natives; confirm Android installs it and MojoLauncher discovers it.
2. Place a tiny JNI test library in the plugin's nativeLibraryDir. From a test Fabric mod class, call System.loadLibrary and a trivial JNI method. Confirm the library is actually loaded by the Minecraft process.
3. Build the JNI bridge against the ONNX Runtime C API. Test both static-link and shared-library packaging as needed; verify all transitive native dependencies load in Android's linker namespace.
4. Load a tiny known ONNX model, run deterministic inference, validate the output, then destroy the session and unload cleanly.
5. Measure cold-load time, warm inference latency, CPU use, native RSS, and shutdown on the actual launcher/device.

Do not assume the launcher extracts arbitrary native binaries from a Fabric mod JAR. Do not claim that NativesExtractor.extractFromAar() is a general-purpose mod-JAR loader: its inspected call site handles the launcher's declared native game dependencies. Also do not treat successful System.loadLibrary as proof that ONNX Runtime or its transitive libraries are usable; the complete inference test is the gate.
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
