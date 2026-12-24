# VYRO FPS Engine

**Android-first Fabric diagnostics and compatibility foundation for Minecraft Java 1.21.11.**

VYRO FPS Engine targets Android Java launchers and existing Fabric modpacks. Stability and compatibility take priority over aggressive tuning.

## Target profile

- Minecraft Java: **1.21.11**
- Mod loader: **Fabric**
- Target environment: Android ARM64 / MojoLauncher
- Graphics stack observed in the supplied log: Qualcomm Adreno 710, Freedreno/KGSL, OpenGL 4.6
- Existing optimization mods observed: Sodium, Sodium Extra, Lithium, ModernFix, FerriteCore, ImmediatelyFast, EntityCulling, MoreCulling, BadOptimizations, Dynamic FPS, Krypton and Clumps.

The device log reports a Xiaomi model identifier `2607DPC18G`; the retail device name is not inferred from that identifier.

## Implemented

- Client-only Fabric entrypoint and read-only platform/JVM diagnostics.
- Rolling client-loop interval and HUD frame-interval telemetry.
- Low-frequency entity-load telemetry using the target ClientWorld aggregate count APIs (sampled once per second; reports current counts plus average/maximum across the latest 60 samples and sampling cost; fixed primitive ring buffers; no entity iteration or retention).
- CPU-side duration sampling for Fabric's main world-render pass.
- Heap usage snapshots and conservative pressure labels.
- Loaded Fabric mod inventory and read-only compatibility overview.
- Fair-play local readiness overlay using only the local player's normal client-visible state.
- PvP Combat Timer: a 10-second local countdown refreshed by the local player taking damage or a crosshair-targeted living entity entering its normal hurt animation; no attack reach, packets, or server state are modified.
- Cooperative VYRO task scheduler:
  - bounded queue (32 tasks);
  - maximum two short task slices per client tick;
  - approximately 1 ms scheduling budget per tick;
  - records actual slice duration, queue wait until first execution, budget overruns, queue high-water mark, failures and rejected submissions;
  - adapts only VYRO's optional-work budget to recent smoothed HUD frame intervals and fresh heap-pressure samples; severe frame or heap pressure pauses optional slices, while stale samples use a conservative fallback;
  - includes automated JUnit tests for budget thresholds, stale samples, combined pressure, and bounded-cache eviction/invalidation;
  - clears queued work when the client world changes;
  - catches and reports task exceptions; can be paused with a command.
- Generic access-ordered cache utility with both entry-count and estimated-byte limits, plus eviction accounting.
- Client chunk lifecycle index using Fabric load/unload events. It tracks packed coordinates, bounds tracked and pending entries, and processes candidates by current distance plus a small movement-direction bonus in bounded scheduler slices. For each candidate it retrieves only an already-loaded FULL chunk with `create=false` on the client thread, then captures a compact immutable summary of section emptiness and random block/fluid tick flags. The summary cache is bounded and invalidated on unload/world change. `/vyrofps chunks` also reports the age of the latest sample so an old profile is not mistaken for live data. Fabric's client block-break event covers the local player's successful break, not arbitrary server-sent block changes; there is no general public Fabric event for every client-world block-state update in the target API. VYRO therefore does not pretend this cache is fully fresh and does not add a broad, fragile Mixin. No live chunk/section objects are retained, no individual block states are read, and rendering is untouched. These point-in-time profiles are diagnostics only and are never used to cull or skip rendering.
- Commands:
  - `/vyrofps status` — runtime, heap, client-loop interval and world state.
  - `/vyrofps mods` — loaded mod inventory.
  - `/vyrofps compatibility` — detected optimization-mod families and compatibility notes.
  - `/vyrofps stutter` — rolling HUD frame-interval, long-frame and heap observations.
  - `/vyrofps health` — read-only frame/heap pressure summary.
  - `/vyrofps entities` — current entity/player counts plus 60-sample averages/maxima and sampling cost.
  - `/vyrofps diagnostics` — combined runtime, heap, client-loop, world-pass, frame, entity-load, and scheduler snapshot.
  - `/vyrofps chunks` — bounded index, pending work, cache use, lifecycle counters, section-profile samples, and deadline-bounded priority-scan telemetry.
  - `/vyrofps scheduler` — scheduler queue, adaptive budget mode, queue wait, actual slice durations, budget overruns, and execution counters.
  - `/vyrofps scheduler on|off` — enable or pause optional VYRO tasks.
  - `/vyrofps report` — combined diagnostic report.

**Important:** chunk indexing and section profiles are metadata/diagnostics groundwork, not chunk mesh preparation or a direct FPS optimization. Section profiles are point-in-time summaries and are never treated as authoritative render data. It does not request chunks, preload unseen terrain, or replace Sodium's renderer.

- In-menu Module Search: live filtering by module name, description, ID, and category; an active query searches across all categories, while an empty query preserves the selected category.\n\n- Smart Farm growth advisor: a small HUD card reads only the currently crosshair-targeted age-based block state and reports its growth stage or harvest-ready state. It performs no chunk scan, block update, or automated harvesting.\n\n## Measurement limitations

Client tick intervals are not FPS. HUD frame intervals are observations taken while the HUD is visible, not GPU timings or exact presentation timestamps. Main world-pass duration is CPU-side wall time between Fabric render events; it is not GPU execution time or whole-frame time. Validate measurements with Sodium and the target launcher before drawing performance conclusions.

## Compatibility policy

1. No mixins into Sodium or other optimization mods in the current implementation.
2. Do not duplicate features already provided by installed mods.
3. Do not silently lower render distance, simulation distance, resolution, or visual quality.
4. Detect Android limitations gracefully; desktop-only OSHI probes and PCI/desktop GPU enumeration are not required.
5. Collect diagnostics before enabling adaptive behavior.
6. Treat warnings from another mod as compatibility findings, not as permission to patch that mod.
7. A shared feature category is not automatically a mod conflict.

## Planned engineering milestones

- Renderer-level frame-time monitoring validated with Sodium.
- Staged client-side preparation of already-received chunks, using the cooperative scheduler and a lifecycle-safe bounded cache.
- Network/stutter attribution and optional-work recovery.
- Tick-stall attribution and chunk/world-load diagnostics.
- Optional adaptive controller, disabled until measurements and explicit user opt-in.
- Compact in-game frame and JVM heap HUD monitors (toggle independently in the Performance category; telemetry text refreshes twice per second).\n- Full diagnostics screen and exportable report.
- Device testing on the target Android launcher before any performance claims.

## Build and validation

The project uses JDK 21 and Fabric Loom. GitHub Actions builds the project on the configured CI runner and produces a Fabric mod JAR in `build/libs/`.

A successful CI build confirms compilation and packaging, **not** successful loading on the target phone. On-device launch and compatibility testing are still required.

## License

MIT. See [LICENSE](LICENSE).

---

VYRO FPS Engine is an independent community project and is not affiliated with Mojang or Microsoft.


## Mobile-safe defaults (0.2.1 hotfix)

The HUD overlays and all periodic chunk/entity/frame sampling are disabled by default. This is intentional: the first 0.2.0 build added client-thread background chunk profiling and extra HUD drawing, which can cost CPU time and cause frame-time spikes on mobile devices. The mod currently provides command-driven diagnostics and compatibility inventory; it does not claim to increase FPS until measured on target hardware. Re-enable visual overlays only when needed after testing with `/vyrofps hud on` and `/vyrofps fieldhud on` (where registered in a future opt-in build).


## VYRO Neural Adaptive Engine (VNAE) — foundation

See [VNAE architecture and memory contract](docs/VNAE-architecture.md) for the full design.

VNAE is a staged local adaptive-performance subsystem. Its first implementation is a tiny deterministic controller, not a resident language model:

- `/vyrofps ai on|off|status` enables, disables, or reports it. It is OFF by default.
- A no-draw HUD callback records primitive frame-interval samples only while enabled; it does not capture screenshots or allocate image buffers.
- A fixed 120-sample ring buffer bounds telemetry. Percentile sorting and heap sampling run at most once per second, not every frame.
- Four policy tiers (performance, balanced, conservative, critical) throttle only VYRO-owned optional work. Downgrades are immediate; recovery requires eight healthy evaluations to prevent oscillation.
- Critical frame-time or heap pressure pauses optional VYRO work. The controller never changes vanilla/Sodium settings, chunks, entities, physics, networking, or other mods.
- The model provider and weights are not bundled yet. A provider-neutral inference host now exists with a 1 GiB accounted-memory ceiling, pre-load reservation, one low-priority worker, one in-flight request, a 15-second cooldown, typed graphics-only proposals, and automatic unload after repeated inference failures. This is runtime infrastructure, not a loaded neural model. See [VNAE model runtime](docs/VNAE-model-runtime.md).

### VNAE data and safety contract

Allowed future inputs: aggregate frame-time and heap statistics, client-loaded chunk metadata, coarse visibility metrics exposed by supported APIs, graphics-option values, and mod compatibility inventory. Do not retain screenshots, raw player/entity positions, chat, account identifiers, or network payloads. Do not infer hidden/off-screen player locations. No X-ray/ESP, combat assistance, anti-cheat bypass, entity deletion, or manipulation of authoritative world state.

### Planned stages

1. **Foundation (current):** bounded telemetry, deterministic pressure policy, opt-in switch, tests.
2. **Safe adaptive settings:** reversible changes only to documented graphics options, with saved originals, hysteresis, per-setting limits, and instant restore.
3. **Renderer-aware optimization:** supported renderer/Fabric APIs only; no Sodium internals or broad fragile Mixins. Never cull gameplay-relevant entities or alter world simulation.
4. **Optional local model:** evaluate small quantized models on target ARM64/Adreno hardware. The model proposes profiles; a strict validator and deterministic policy decide whether proposals are safe and affordable. If inference increases frame-time p95, it is suspended.
5. **Device validation:** compare identical scenes and settings with VNAE OFF/ON in MojoLauncher. No FPS or micro-stutter improvement is claimed until measured on-device.

The configured 4 GiB game heap remains the launcher allocation. The future model's 1 GiB budget must be accounted for separately in process/native memory and Android total-memory pressure; it must never be added blindly to the JVM heap.


### VNAE graphics advisor status

The deterministic graphics advisor ranks one conservative recommendation from frame-time and heap pressure: cloud quality, particle density, or render distance. It remains OFF by default. When explicitly enabled, `/vyrofps ai apply` can change only one allowlisted visual option by one step. The transaction records the original value and blocks another change until verification completes. The Minecraft adapter uses public GameOptions/SimpleOption APIs and does not access Sodium internals. CI tests cover the transaction boundary; actual rollback behavior and performance still require target-device validation.


### Reversible settings transactions and automatic verification

VNAE supports one-step changes to an explicit visual-settings allowlist: clouds, particles, and render distance. Each successful change starts a fresh 60-frame-interval measurement window. The transaction compares post-change p95 against the pre-change baseline and rolls back if it exceeds the larger of 5% or 1 ms. The original user values remain available to `/vyrofps ai restore`; `/vyrofps ai off`, world disconnect, and client shutdown also request restoration. The sampler uses fixed primitive arrays rather than allocating a new sort array each second. These checks are based on client-observed frame intervals, not GPU timestamps, and are not a guarantee of higher FPS. See [VNAE settings transactions](docs/VNAE-settings-transactions.md) and [automatic verification](docs/VNAE-auto-verification.md).


### Explicit VNAE graphics adjustment

The Minecraft 1.21.11 adapter uses public GameOptions/SimpleOption APIs for clouds, particles, and view distance. VNAE never changes these settings in the background. After enabling VNAE and allowing its frame-time window to warm up, `/vyrofps ai apply` may apply **one** advisor-selected step. The setting is automatically evaluated after 60 fresh frame intervals and rolled back if the measured p95 regresses beyond the configured tolerance. `/vyrofps ai restore` restores the original values; disabling VNAE, disconnecting from a world, and client shutdown also request restoration. The adapter is client-thread-only and does not access Sodium internals. This is a conservative first integration, not proof of an FPS gain; compare identical scenes on the target device.


### Correlated live pressure assessment

The combined diagnostics report now places five coarse signals side by side: visible-HUD frame-interval p95, JVM heap pressure, VYRO optional-task queue/overruns, pending client-loaded chunk metadata work, and aggregate entity count. It labels coincident signals as investigation leads only; thresholds are device-independent heuristics, entity count alone is not evidence of lag, and client-loop/world-pass measurements are not tick/GPU timings. This section is observational and does not change graphics settings or gameplay.
