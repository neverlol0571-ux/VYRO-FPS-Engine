# VYRO FPS Engine

**Android-first Fabric performance and diagnostics mod for Minecraft Java 1.21.11.**

VYRO FPS Engine is designed for Android Java launchers and existing Fabric modpacks. Its first priority is stability and compatibility—not aggressive changes to a player's graphics settings.

## Target profile

- Minecraft Java: **1.21.11**
- Mod loader: **Fabric**
- Target environment: Android ARM64 / MojoLauncher
- Graphics stack observed in the supplied log: Qualcomm Adreno 710, Freedreno/KGSL, OpenGL 4.6
- Existing optimization mods observed: Sodium, Sodium Extra, Lithium, ModernFix, FerriteCore, ImmediatelyFast, EntityCulling, MoreCulling, BadOptimizations, Dynamic FPS, Krypton and Clumps.

The device log reports a Xiaomi model identifier `2607DPC18G`; the retail device name is not inferred from that identifier.

## Compatibility policy

1. No mixins into Sodium or other optimization mods in the initial implementation.
2. Do not duplicate features already provided by installed mods.
3. Do not silently lower render distance, simulation distance, resolution, or visual quality.
4. Detect Android limitations gracefully. Desktop-only OSHI probes and PCI/desktop GPU enumeration are not required.
5. Collect diagnostics before enabling any adaptive behavior.
6. Treat warnings from another mod (including the Aoba/Sodium target mismatch in the supplied log) as compatibility findings, not as permission to patch that mod.

## Planned modules

- **Platform Detector** — Android/runtime/architecture and OpenGL renderer diagnostics.
- **Frame Monitor** — low-overhead frame-time sampling and stability indicators.
- **Tick Monitor** — client tick timing and stall diagnostics.
- **Memory Monitor** — JVM heap usage and configurable warning thresholds.
- **Compatibility Layer** — detects known optimization mods without modifying them.
- **Adaptive Controller** — future opt-in controls, disabled until measured and tested.
- **In-game diagnostics** — concise `/vyrofps status` report.

## Build

Requirements: JDK 21 and Gradle 8.14 or a compatible Gradle installation.

```bash
gradle build
```

The distributable mod JAR is written to `build/libs/`.

## Current development status

This repository is the initial source foundation. The first implementation deliberately avoids fragile rendering mixins and automatic graphics changes. Runtime behavior and performance claims must be validated on the target phone and the user's actual modpack before being called stable.

## License

The project is licensed under the MIT License. See [LICENSE](LICENSE).

---

VYRO FPS Engine is an independent community project and is not affiliated with Mojang or Microsoft.
