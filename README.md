# VYRO FPS Engine

**Android-first Fabric diagnostics and compatibility foundation for Minecraft Java 1.21.11.**

VYRO FPS Engine is designed for Android Java launchers and existing Fabric modpacks. Stability and compatibility take priority over aggressive tuning.

## Target profile

- Minecraft Java: **1.21.11**
- Mod loader: **Fabric**
- Target environment: Android ARM64 / MojoLauncher
- Graphics stack observed in the supplied log: Qualcomm Adreno 710, Freedreno/KGSL, OpenGL 4.6
- Existing optimization mods observed: Sodium, Sodium Extra, Lithium, ModernFix, FerriteCore, ImmediatelyFast, EntityCulling, MoreCulling, BadOptimizations, Dynamic FPS, Krypton and Clumps.

The device log reports a Xiaomi model identifier `2607DPC18G`; the retail device name is not inferred from that identifier.

## Implemented

- Client-only Fabric entrypoint.
- Read-only platform and JVM diagnostics.
- Rolling 120-sample client-loop interval statistics: last, average, p95 and maximum.
- Heap usage with a high-usage warning.
- Loaded Fabric mod inventory.
- Read-only compatibility overview for known optimization-mod families.
- Commands:
  - `/vyrofps status` — runtime, heap, client-loop interval and world state.
  - `/vyrofps mods` — loaded mod inventory.
  - `/vyrofps compatibility` — detected optimization-mod families and compatibility notes.
  - `/vyrofps report` — combined diagnostic report.

**Measurement limitation:** the current tick callback measures intervals between client tick callbacks. It is not GPU frame time and must not be presented as FPS. Renderer-level timing requires a separate integration validated against Sodium and the target launcher.

## Compatibility policy

1. No mixins into Sodium or other optimization mods in the current implementation.
2. Do not duplicate features already provided by installed mods.
3. Do not silently lower render distance, simulation distance, resolution, or visual quality.
4. Detect Android limitations gracefully. Desktop-only OSHI probes and PCI/desktop GPU enumeration are not required.
5. Collect diagnostics before enabling any adaptive behavior.
6. Treat warnings from another mod (including the Aoba/Sodium target mismatch in the supplied log) as compatibility findings, not as permission to patch that mod.
7. A shared feature category is not automatically a mod conflict; the compatibility command reports detection, not a guarantee of interoperability.

## Planned engineering milestones

- Renderer-level frame-time monitoring validated with Sodium.
- Tick-stall attribution and chunk/world-load diagnostics.
- More precise compatibility rules based on actual mod versions and runtime evidence.
- Optional adaptive controller, disabled until measurements and explicit user opt-in.
- In-game diagnostics screen and exportable report.
- Device testing on the target Android launcher before any performance claims.

## Build and validation

The project uses JDK 21 and Fabric Loom. GitHub Actions currently builds the project successfully on the configured CI runner. The build artifact is produced as a Fabric mod JAR in `build/libs/`.

A successful CI build confirms compilation and packaging, **not** successful loading on the target phone. On-device launch and compatibility testing are still required.

## License

MIT. See [LICENSE](LICENSE).

---

VYRO FPS Engine is an independent community project and is not affiliated with Mojang or Microsoft.
