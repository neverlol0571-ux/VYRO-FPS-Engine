# VYRO Neural Adaptive Engine (VNAE)

## Mission

VNAE is a local, opt-in performance manager for the Android Fabric client. Its objective is steadier frame pacing and fewer avoidable stalls, not a promise of a particular FPS. It must remain cheaper than the work it saves.

VNAE is split into two independent layers:

1. **Deterministic real-time guard** — tiny, predictable, always faster than inference. It controls whether optional VYRO work may run.
2. **Optional local advisor model** — runs occasionally, off the render thread, and proposes bounded settings profiles. It never directly calls Minecraft APIs.

The deterministic layer remains fully functional when the model is missing, disabled, unloaded, or fails.

## Memory contract

The launcher continues to allocate **4 GiB JVM heap**. The requested **1 GiB VNAE ceiling is a separate native/process-memory budget**, not another JVM heap allocation. It is a hard ceiling covering model weights, tokenizer/runtime state, KV cache, inference scratch buffers, and model-side caches together.

A model file that is 700 MiB does not imply a 700 MiB runtime: KV cache and scratch memory also count. The first target should be a small quantized 0.5B–0.8B-class model with Q4 weights and a short 512–1024 token context, subject to actual device benchmarks. Do not select a model by parameter count alone.

Android process RSS, graphics-driver memory, JVM heap, and the OS all compete for physical RAM. If the device reports memory pressure, VNAE must unload the model and return to deterministic mode. Never call `System.gc()` as a frame-time fix; forced collection can itself cause pauses.

## Inference scheduling

- Never infer on the render thread, client tick thread, or inside a HUD callback.
- Do not run continuously. Trigger only after a meaningful state change or a cooldown (initial target: one evaluation every 10–30 seconds).
- Run only when recent frame p95 is healthy, heap/native headroom is sufficient, and no recent severe frame spike occurred.
- Give inference a low-priority worker with a strict time and memory budget.
- Cancel or suspend inference immediately on frame-time or memory pressure.
- A model response is a proposal, not an instruction. Validate it against a typed allowlist before any setting can change.
- If the model repeatedly proposes invalid settings or exceeds its budget, disable it for the current session.

CPU/NEON inference and Vulkan/Adreno inference must be benchmarked separately. Vulkan may compete with Sodium for GPU time; GPU inference is not automatically faster for a game client. Choose the backend that produces the lowest game-frame p95, not the highest model token rate.

## Data the engine may observe

### Allowed, bounded observations

- Frame interval ring buffer and p50/p95/max summaries.
- JVM heap and Android memory-pressure signals when available through supported Android APIs.
- Aggregate client tick and world-render-pass durations.
- Aggregate counts for loaded client chunks, visible render sections, block entities, and entity categories when exposed by supported APIs.
- Camera frustum / renderer visibility summaries, without retaining entity identities or world coordinates.
- Current graphics options and installed-mod compatibility inventory.
- VYRO-owned queue/cache sizes and eviction counts.

### Not collected

- Screenshots, screen recordings, OCR, chat, account identifiers, credentials, or network payloads.
- Hidden/off-screen player positions or entity tracking.
- Full-world scans, server-side data, or requests for chunks the client has not received.
- Persistent histories of player/entity locations.

The engine does not need a vision-language model to know what is currently inside the camera frustum. Supported renderer visibility metadata is cheaper and more reliable than capturing the screen. If a safe public visibility signal is unavailable, the feature stays unavailable rather than adding a fragile Mixin.

## Optimization policy

### Reversible settings

When the adaptive-settings stage is implemented, it may adjust only documented client graphics settings within configured bounds, for example:

- render distance in small steps;
- entity distance scaling, where the target API exposes it;
- particle density;
- cloud quality;
- biome blend and other expensive visual effects when supported.

The user profile is the source of truth. Before changing anything, save the original value. Change one setting at a time, wait for a measurement window, and keep the change only if frame pacing improves without unacceptable visual loss. Restore originals on disable, disconnect, world change, or explicit reset.

Do not silently change resolution, simulation distance, controls, resource packs, shader packs, or third-party mod settings. Never change server-authoritative gameplay behavior.

### Visibility and culling

Sodium and existing culling mods already own most rendering visibility decisions. VNAE must not duplicate those systems or inject into their internals. It may consume public aggregate visibility signals and adjust safe quality settings. It must not hide players, entities, block entities, name tags, particles needed for gameplay, or anything that grants a PvP advantage.

### Cache and garbage cleanup

"Cleanup" means VYRO-owned memory only:

- evict expired derived metadata from bounded caches;
- clear stale profiling samples and abandoned VYRO task queues;
- discard temporary inference buffers after each request;
- drop cached references on world unload and disconnect.

It never deletes Minecraft saves, chunks, entities, inventories, resource packs, mod data, or server data. It does not force Java garbage collection. Cache eviction is incremental and bounded to avoid a cleanup spike.

## Controller state machine

The first controller uses p95 frame interval and heap pressure:

| Tier | Signal | VYRO optional-work budget |
|---|---|---:|
| Performance | p95 below 25 ms and heap below 80% | 100% |
| Balanced | p95 at least 25 ms | 50% |
| Conservative | p95 at least 33.4 ms or heap at least 80% | 25% |
| Critical | p95 at least 50 ms or heap at least 90% | 0% |

A downgrade is immediate. Recovery requires eight consecutive healthy one-second evaluations. This hysteresis prevents oscillation. The controller does not change vanilla or third-party behavior.

## Graphics advisor rollout

The first graphics advisor is recommendation-only. It proposes at most one reversible visual adjustment per evaluation: cloud quality, particle density, then render distance as pressure becomes more severe. It does not write options or change third-party mod configuration. Automatic application requires verifying the exact 1.21.11 option API, snapshot/restore, user-defined visual-quality limits, and repeated device tests. A future adapter must change one setting, wait for a measurement window, and revert if p95 worsens.

## Failure and fallback

- Model unavailable: deterministic controller continues.
- Model timeout / crash: discard proposal and continue.
- Memory ceiling reached: unload model, clear VNAE-owned temporary buffers, enter deterministic mode.
- Frame-time regression: suspend inference and adaptive changes; restore original options.
- World changes: clear world-scoped metadata and queued VYRO tasks.
- Unsupported renderer API: disable that observation path, do not add a broad Mixin.

A single command must disable VNAE and restore all settings changed by VNAE. The off switch must not depend on the model.

## Validation plan

1. Compile and unit-test policy and state transitions.
2. Verify Fabric client startup with VNAE disabled.
3. Verify that enabling VNAE adds no visible HUD draw calls and has bounded telemetry cost.
4. Compare the same world, camera direction, server, graphics settings, and launcher memory with VNAE off/on.
5. Measure frame p50/p95/max, long-frame count, JVM heap, process RSS, and model inference duration.
6. Only accept an optimization if repeated tests improve frame pacing without introducing compatibility issues.
7. Test on the target MojoLauncher/ARM64/Adreno device. Desktop CI is not a substitute.

## Current implementation boundary

The current branch contains the deterministic telemetry/controller foundation and an opt-in command. It does **not** yet bundle a neural model, inspect screenshots, automatically change Minecraft graphics options, or claim FPS gains. Those stages require API verification, model-runtime benchmarking, and target-device tests.
