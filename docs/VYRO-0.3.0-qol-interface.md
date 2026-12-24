# VYRO FPS Engine 0.3.0 — QoL interface foundation

Target remains Minecraft Java 1.21.11, Fabric, Java 21+, Android ARM64 / MojoLauncher.

## Added in this branch

- Client-only click GUI opened with G.
- The key is registered through Fabric's keybinding API and can be rebound in Minecraft Controls → Key Binds.
- Dark UI using orange, red, light-green, white, and grey accents.
- Category tabs for PvP, PvE, Interface, and Performance.
- Left-click toggles an implemented module; right-click opens its description.
- Module states are stored in `config/vyro-fps-engine-ui.properties`.
- All module states default to OFF.
- The menu uses a non-pausing screen and supports scrolling on compact screens.
- Russian and English keybind translations.

## Connected modules in this first slice

- FPS Counter — reads the current client FPS and renders a small VYRO label.
- Readiness Panel — reuses the existing local-only panel for health, armor, ping, and equipped-item durability.

## Catalog status

The requested PvP, PvE, navigation, lighting, and performance entries are visible in the menu as development items. They are intentionally not toggleable until their runtime implementation is connected. This avoids presenting a cosmetic toggle as a working feature.

## Fair-play and data boundaries

- Client-visible data only.
- No invisible-player reveal, through-wall entity tracking, X-ray, automated combat, or anti-cheat bypass.
- Minimap and waypoint work must use chunks/entities already delivered and made visible to the client under normal game rules.
- No server packets or server-authoritative gameplay changes.
- Every optional feature must have a default-OFF state, bounded work, and a safe fallback.

## Validation still required

A successful Gradle build is required before this branch is considered compile-verified. After that, test launch, menu input, screen scaling, world join/leave, and HUD behavior on Minecraft 1.21.11 with the target Android launcher. CI cancellation is not a successful build result.
