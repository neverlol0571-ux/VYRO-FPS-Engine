# VYRO FPS Engine

**Android-first Fabric diagnostics and performance foundation for Minecraft Java 1.21.11.**

VYRO FPS Engine is designed for Android Java launchers and existing Fabric modpacks. Stability and compatibility take priority over aggressive tuning.

## Target profile

- Minecraft Java: **1.21.11**
- Mod loader: **Fabric**
- Target environment: Android ARM64 / MojoLauncher
- Graphics stack observed in the supplied log: Qualcomm Adreno 710, Freedreno/KGSL, OpenGL 4.6
- Existing optimization mods observed: Sodium, Sodium Extra, Lithium, ModernFix, FerriteCore, ImmediatelyFast, EntityCulling, MoreCulling, BadOptimizations, Dynamic FPS, Krypton and Clumps.

The device log reports a Xiaomi model identifier `2607DPC18G`; the retail device name is not inferred from that identifier.

## Current implementation

- Client-only Fabric entrypoint.
- Read-only platform and JVM diagnostics in the startup log.
- Rolling 120-sample client-loop interval statistics: last, average, p95 and maximum.
- Heap usage and high-usage warning.
- Loaded Fabric mod inventory.
- In-game commands:
  - `/vyrofps status` — runtime, heap, client-loop interval and world state.
  - `/vyrofps mods` — loaded mod inventory.
  - `/vyrofps report` — both reports.

**Important measurement distinction:** the current tick callback measures intervals between client tick callbacks. It is not a GPU frame-time measurement and must not be presented as FPS. A future renderer-level monitor requires a compatible, validated integration.

## Compatibility policy

1. No mixins into Sodium or other optimization mods in the current implementation.
2. Do not duplicate features already provided by installed mods.
3. Do not silently lower render distance, simulation distance, resolution, or visual quality.
4. Detect Android limitations gracefully. Desktop-only OSHI probes and PCI/desktop GPU enumeration are not required.
5. Collect diagnostics before enabling any adaptive behavior.
6. Treat warnings from another mod (including the Aoba/Sodium target mismatch in the supplied log) as compatibility findings, not as permission to patch that mod.

## Planned next modules

- Android-aware renderer/GPU identification through supported runtime interfaces.
- Renderer-level frame-time monitoring, validated against Sodium and the target launcher.
- Tick-stall attribution and chunk/world-load diagnostics.
- Compatibility checks for known optimization mods.
- Optional adaptive controller, disabled until measurements and user opt-in.
- In-game diagnostics screen and exportable report.

## Build

Requirements: JDK 21 and Gradle 8.14.3 or a compatible Gradle installation.

```bash
gradle build
```

The distributable mod JAR is written to `build/libs/`.

## Validation status

Source has been committed, but a successful CI build has **not** yet been confirmed. The first GitHub Actions run ended before any job steps were reported; its logs are unavailable through the current connection. Do not treat the project as install-ready until a successful build and an on-device launch test are recorded.

## License

The project is licensed under the MIT License. See [LICENSE](LICENSE).

---

VYRO FPS Engine is an independent community project and is not affiliated with Mojang or Microsoft.
