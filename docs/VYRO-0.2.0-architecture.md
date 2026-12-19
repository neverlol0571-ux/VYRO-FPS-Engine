# VYRO FPS Engine 0.2.0 — Engineering Plan

Target: Minecraft Java 1.21.11, Fabric, Android/ARM64 launchers (including MojoLauncher).

## Non-negotiable safety and compatibility rules

- Client-side optimization only. Never change server-authoritative gameplay, packets, physics, collision, inventory contents, entity AI, or world data.
- Never hide or alter information about players/entities beyond ordinary vanilla visibility rules. PvP helpers are UI/accessibility tools only; no aim assistance, x-ray, ESP, automated combat, or anti-cheat bypass.
- Do not duplicate Sodium, EntityCulling, MoreCulling, Lithium, FerriteCore, ModernFix, ImmediatelyFast, or other detected mod features. Detect capabilities and stay passive where another mod owns the feature.
- No invasive mixins into Sodium or other mods as a first approach. Prefer supported Fabric events/APIs. Any unavoidable injection must be narrowly scoped, version-gated, optional, and disabled by default until tested.
- No silent reduction of render distance, simulation distance, resolution, or visual quality.
- Every adaptive feature has a kill switch, conservative defaults, bounded memory/CPU budgets, and graceful fallback.
- A successful CI build is not proof of on-device correctness or FPS gains.

## Cooperative background work and memory limits

- Optional VYRO work must be represented as short cooperative slices; a task yields by returning `false` and completes by returning `true`.
- The client-thread scheduler has a bounded queue, a small per-tick time target, and a hard slice-count limit. Tasks must check their deadline and keep each slice short; a budget cannot preempt a task that ignores it. Runtime diagnostics record queue wait until first execution, actual slice durations, queue high-water mark, failures, rejected submissions, and deadline overruns so scheduling delay and task cost can be inspected separately. The budget for VYRO-owned optional work is reduced or paused when recent smoothed HUD frame intervals or fresh JVM heap samples indicate heavy client load; stale/missing samples use a conservative fallback. The policy is isolated in a pure helper and covered by automated threshold, stale-sample, and combined-pressure tests. This never throttles vanilla, Sodium, or other mods.
- Pending work is discarded when the client world reference changes, and the scheduler can be paused independently.
- Derived VYRO data may use the access-ordered weighted cache, which enforces both entry-count and estimated-byte ceilings and evicts least-recently-used entries.
- Cache weights are estimates supplied by the caller, not exact JVM heap measurements. The cache must not hold authoritative world state, native/GPU resources, or objects whose lifecycle cannot be invalidated safely.
- The client chunk lifecycle coordinator records packed coordinates from Fabric load/unload events, bounds tracked and pending entries, and processes pending entries using current distance plus a conservative forward-movement bonus, in bounded scheduler slices. The score is recalculated from the player's current position and velocity for each slice, and candidate scanning stops at the shared scheduler deadline.
- For each selected key, it asks the client world for the already-loaded `FULL` chunk with `create=false`, then immediately reduces its section metadata to an immutable scalar profile (section count, non-empty sections, and sections with random block/fluid ticks). The profile cache is bounded and invalidated on chunk unload/world change. No live chunk/section objects escape the client-thread capture method.
- Section profiles are point-in-time diagnostics only. They are not used to make visibility, culling, mesh, or gameplay decisions; ordinary block changes may make an old sample stale, so it must never be treated as authoritative render data. `/vyrofps chunks` reports the latest sample age explicitly. The target Fabric API exposes a local-player block-break callback, but that does not cover arbitrary server-sent block updates; the mapped `ClientWorld.handleBlockUpdate` method is a Minecraft implementation detail, not a stable public Fabric event. Do not use the local-player callback as a false substitute, and do not add a broad Mixin solely to keep this diagnostic cache fresh. Revisit only if a supported general update hook becomes available or if profiles are redesigned to be refreshed safely.
- The coordinator never retains `WorldChunk` or `ChunkSection` references, requests chunks, reads individual block states, builds meshes, or creates GPU resources. Its caches contain only small derived metadata and immutable scalar profiles. Priority-scan candidate counts, scan duration, and deadline stops are recorded to make the bounded-work behavior observable.
- The current stage is lifecycle/indexing groundwork, not actual chunk mesh prebuilding or a direct FPS optimization.

## Entity-load diagnostics

- Entity density is sampled at most once per second from `ClientWorld.getRegularEntityCount()` and `getPlayers().size()` on the client tick.
- The sampler records its own execution cost and sample age, does not iterate entities, does not retain entity/world objects, and does not change rendering, visibility, updates, or gameplay.
- These are load indicators only; they do not measure entity render time or prove that entities caused a frame-time spike. Compare them with frame and world-pass telemetry before attributing a bottleneck.
- `/vyrofps diagnostics` prints a combined snapshot of runtime/heap, client-loop and main-world-pass timings, rolling HUD frame intervals, entity-load history, and the adaptive scheduler's current state. Each measurement retains its own limitations; the combined report is correlation support, not automatic root-cause attribution.
- The latest 60 one-second samples are held in fixed primitive ring buffers; the report includes average and maximum entity/player counts and average sampling cost. The window resets when no client world is loaded. It is descriptive telemetry, not an entity-render timer.

## World preloading and cache design

A client cannot preload an entire multiplayer map unless the server actually sends those chunks. VYRO must not request chunks outside normal server/client rules or fabricate missing world data.

Implement a staged, bounded pipeline:
1. Prioritize chunks already received by the client and needed near the player.
2. Schedule preparation of available chunk data using small per-frame/per-tick budgets.
3. Prioritize the player's current view and likely movement direction, while avoiding starvation of nearby visible chunks.
4. Keep a bounded cache of prepared CPU-side data only where lifecycle and invalidation are reliable.
5. Invalidate changed chunks and discard cache entries on world/server change, disconnect, resource reload, or dimension change.
6. Treat GPU buffers/resources separately; release them under memory pressure and rebuild safely when needed.
7. Never block the render thread waiting for a cache entry. If data is not ready, use the normal renderer path.
8. Respect vanilla render distance and server-provided chunk availability.

## Planned systems (26)

### Performance and diagnostics (1–23)
1. Smart Visibility — frustum/occlusion work only where not already provided by the renderer or installed culling mods.
2. Entity Render Optimizer — reduce redundant client rendering work without suppressing entity updates.
3. Block & Chunk Optimization — safe chunk preparation and invalidation.
4. Dynamic Render Quality — optional, explicit user-controlled adjustment of nonessential visual effects only.
5. Memory Pressure Guard — monitor heap and memory pressure; bounded caches.
6. Thermal & Power Controller — use supported Android signals when available; otherwise report unavailable, never guess.
7. Frame Pacing Engine — frame-time sampling, pacing diagnostics, and conservative target modes.
8. Server Scene Optimizer — separate client rendering cost from network/server delay.
9. GPU/CPU Bottleneck Detector — infer bottlenecks from available measurements and label uncertainty.
10. Particle & Weather Optimizer — optional budget controls, preserving gameplay-relevant particles and user settings.
11. Texture Memory Optimizer — avoid redundant work and track resource pressure; no unsafe texture rewriting.
12. Garbage Collection Guard — diagnose allocation/GC pauses; do not force frequent System.gc().
13. Camera-Aware Chunk Prefetch — prioritize already received nearby chunks in likely movement direction.
14. Background Task Scheduler — throttle only VYRO-owned optional tasks.
15. Dynamic Particle Budget — opt-in visual budget with immediate restore and no gameplay effect.
16. Mod Compatibility Profiler — inventory versions/capabilities and report conflicts without disabling mods.
17. Crash & Performance Watchdog — disable only VYRO experimental features after detected faults.
18. Per-World Profiles — separate settings by world/server identity without sharing world data.
19. Predictive Chunk Loading — prioritize chunks already supplied by vanilla/server; never force extra server requests.
20. Chunk Cache Manager — bounded, invalidation-safe CPU cache with memory-pressure eviction.
21. Stutter Diagnostics — identify frame-time spikes and correlate with available client events.
22. Smart Resource Streaming — use supported resource lifecycle hooks and avoid render-thread stalls.
23. Adaptive Cache & Memory — dynamically cap VYRO-owned caches based on conservative memory budgets.

### Optional PvP usability tools (24–26)
24. PvP HUD — configurable display of ordinary client stats (FPS, ping when available, health/armor).
25. Quick Inventory — configurable convenience UI and hotbar presentation; no automated item use.
26. Effect Tracker — display potion/status effects already visible to the client.

Crosshair customization and touch-control layout are intentionally excluded: the launcher already provides the relevant controls, and VYRO should not duplicate them.



### Additional performance and usability systems (27–33)
27. Fast World Join — prioritize safe client initialization and already-received nearby chunk preparation; never bypass server delivery rules.
28. Shader & Resource Pack Profiler — identify expensive resource-pack and shader paths using available measurements; report uncertainty and never rewrite packs.
29. Render Distance Intelligence — analyze observed frame-time and chunk pressure, then recommend settings without changing them.
30. Micro-Stutter Predictor — correlate recent frame-time spikes, memory pressure, and chunk preparation to warn about likely stutter.
31. Animation Optimizer — reduce redundant client-side animation calculations only when entities are outside relevant visibility ranges; never stop entity/gameplay updates.
32. Network Latency Monitor — distinguish measured client ping and available network symptoms from local rendering delays; do not claim packet-loss data unless measured.
33. Performance Recovery — temporarily throttle only optional VYRO-owned background work after a sustained performance drop, with hysteresis and automatic recovery.

### Private owner bonus
An additional optional client-side quality-of-life module is being developed separately. It must remain fair-play compliant, use only information already available to the local client, be configurable, and never automate gameplay or expose hidden server state. Its detailed presentation is intentionally omitted from this public plan.

## Delivery order

- Phase A: diagnostics and measurement correctness; compatibility detection; feature flags; profiling harness; network and stutter telemetry. Initial HUD frame-interval sampling is implemented as a low-overhead baseline; validate it against external measurements and Sodium before using it for tuning.
- Phase B: bounded cache, scheduling, stutter diagnostics/prediction, resource lifecycle, frame pacing, fast-join prioritization, and optional-task recovery.
- Phase C: visibility/entity/chunk improvements only after confirming renderer ownership and avoiding duplicate Sodium/culling functionality.
- Phase D: optional visual quality and particle budgets.
- Phase E: PvP HUD, effect tracker, inventory convenience, network clarity, and the private fair-play bonus.
- Phase F: device validation on the target Android launcher with repeatable PvP/PvE scenarios and before/after frame-time captures.

## Acceptance criteria

- No crashes across launch, world join, dimension change, disconnect/reconnect, resource reload, and server switch.
- No stale chunk display after block updates or world/server changes.
- No blocking waits on the render thread for preloaded data.
- Bounded memory usage and clean cache eviction under pressure.
- No duplicated culling/optimization path when Sodium/EntityCulling/MoreCulling already owns it.
- PvP helpers do not automate combat or reveal hidden server information.
- Report average FPS, 1% low, frame-time percentiles, stutter counts, heap/GC observations, and exact mod versions; compare identical scenes.
- Targets of 40 FPS minimum and 60 FPS preferred are goals, not guarantees. Results must be measured on-device.
