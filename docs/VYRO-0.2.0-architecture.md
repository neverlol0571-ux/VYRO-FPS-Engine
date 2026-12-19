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

## Planned systems (28)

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

### Optional PvP usability tools (24–28)
24. PvP HUD — configurable display of ordinary client stats (FPS, ping when available, health/armor).
25. Quick Inventory — configurable convenience UI and hotbar presentation; no automated item use.
26. Crosshair Customizer — appearance and placement only.
27. Effect Tracker — display potion/status effects already visible to the client.
28. Touch Control Optimizer — configurable touch layout and sensitivity presentation where launcher/input APIs permit.

## Delivery order

- Phase A: diagnostics and measurement correctness; compatibility detection; feature flags; profiling harness.
- Phase B: bounded cache, scheduling, stutter diagnostics, resource lifecycle, frame pacing.
- Phase C: visibility/entity/chunk improvements only after confirming renderer ownership and avoiding duplicate Sodium/culling functionality.
- Phase D: optional visual quality and particle budgets.
- Phase E: PvP HUD, crosshair, effect tracker, inventory convenience, touch layout.
- Phase F: device validation on the target Android launcher with repeatable scenarios and before/after frame-time captures.

## Acceptance criteria

- No crashes across launch, world join, dimension change, disconnect/reconnect, resource reload, and server switch.
- No stale chunk display after block updates or world/server changes.
- No blocking waits on the render thread for preloaded data.
- Bounded memory usage and clean cache eviction under pressure.
- No duplicated culling/optimization path when Sodium/EntityCulling/MoreCulling already owns it.
- PvP helpers do not automate combat or reveal hidden server information.
- Report average FPS, 1% low, frame-time percentiles, stutter counts, heap/GC observations, and exact mod versions; compare identical scenes.
- Targets of 40 FPS minimum and 60 FPS preferred are goals, not guarantees. Results must be measured on-device.
