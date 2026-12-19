# VNAE local model runtime

## Why this stage exists

VYRO FPS Engine is a Fabric mod, not an Android application. A Fabric JAR does not automatically package or load Android native inference libraries. The runtime must therefore be selected and integrated as a separate, explicitly tested backend for the launcher's Android/ARM64 environment.

Current research:
- llama.cpp documents Android arm64-v8a NDK builds and an Android app binding. Its native libraries still need a supported packaging/loading path in the host launcher environment.
- ONNX Runtime Mobile supports Android Java/C/C++ with CPU, XNNPACK and NNAPI execution providers. ONNX Runtime GenAI lists Android/ARM64 support, but its Java package documentation describes source-build installation rather than a normal published Java dependency.
- Neither backend is assumed to be available merely because the mod JAR is installed.

## Runtime contract now in the repository

- VnaeAiModelProvider is the extension point for a platform-specific backend. It declares an upper-bound memory estimate.
- VnaeAiRuntime reserves that estimate before the provider loads weights or runtime buffers, then checks the model's reported resident footprint.
- VnaeAiModel receives only a compact immutable telemetry snapshot. It has no Minecraft client reference and no network/screen-capture API.
- Inference runs on one low-priority daemon worker, never on a render/client thread.
- At most one inference may be queued/running; calls have a 15-second minimum interval.
- The worker returns a typed proposal, never a command or executable action.
- Proposals are limited to one-step, reversible client graphics suggestions. They are advisory and must be validated again on the client thread.
- Three consecutive model failures unload the model.
- VnaeAiMemoryBudget caps accounted model-owned memory at 1 GiB. Providers must count weights, tokenizer/runtime state, KV cache and scratch buffers. This is accounting, not proof of total Android process RSS; JVM, GPU and OS memory remain separate.

## Safety and fairness

The model may use bounded client-visible performance telemetry only. It must not inspect hidden/off-screen players, read chat or credentials, scan server state, automate combat, or bypass server protections. It does not need screenshots to adjust graphics quality.

## Not implemented yet

No provider implementation, native library, tokenizer, model weights, model download flow, screenshot vision model, or target-device inference benchmark is included in this commit. Until a provider is integrated and measured on the target launcher, VNAE reports that no model is loaded and remains deterministic. An interface is not an AI model.
