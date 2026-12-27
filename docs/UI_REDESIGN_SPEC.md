# VYRO FPS Engine — UI Redesign Specification

Status: accepted design direction; implementation and runtime verification pending.
Target: Minecraft Java 1.21.11, Fabric, Android via MojoLauncher, including POCO X8.

## 1. Scope

Redesign the complete VYRO interface while preserving its feature set and navigation:
- all VYRO menu screens, settings, statistics and help/contact screens;
- all VYRO HUD elements and overlays visible during gameplay;
- touch, mouse and keyboard interaction;
- responsive layouts for portrait/landscape, short/wide and tablet-like aspect ratios.

Do not remove accepted functionality or reintroduce rejected features. Existing feature decisions remain authoritative unless this specification explicitly changes them.

## 2. Visual direction

Primary palette:
- near-black backgrounds (#000000 / #101010);
- saturated purple accents (#5800FF / #8000FF);
- deep purple panels (#2E0059).

Secondary accents:
- orange (#FF6A00);
- light green (#A0FF90);
- high-contrast white/light-grey text (#FFFFFF / #E0E0E0).

Use consistent design tokens for colors, spacing, radii, typography, borders and animation timing. Use subtle iridescent purple/orange/blue-green gradients, restrained sparkles, soft edge highlights and an Apple-inspired glass aesthetic. Text and controls must remain readable over every background.

Glass/blur must have a performant fallback: opaque or near-opaque dark panels without blur. Decorative particles, animated gradients, glows, shadows and entrance animations must be optional or reduced in low-quality mode. Avoid expensive full-screen blur and excessive translucent layers.

Use original or appropriately licensed fonts, icons and textures; prefer Minecraft's built-in font unless a tested, licensed Cyrillic-capable alternative provides a clear benefit.

## 3. Interaction and accessibility

- Touch targets should aim for at least 48 dp where practical, with adequate spacing.
- Preserve keyboard navigation, focus indication, Enter/Space activation and Escape/back behavior.
- Keep touch, mouse and keyboard interactions consistent.
- Support responsive sizing and anchoring instead of fixed absolute screen coordinates.
- Provide settings for reduced visual effects, reduced transparency/blur, and stronger contrast. A text-size option may be added if it can be implemented consistently without breaking layout.
- Do not let decorative animations intercept input or obscure important gameplay.

## 4. Screen design

### Main menu
- Dark purple/black atmospheric background with restrained animated gradient.
- Clear VYRO branding and a legible glass-style main panel.
- Prominent, consistently styled navigation buttons.
- Touch and keyboard navigation must both work.
- Fit compact and wide layouts without clipping or inaccessible controls.

### Statistics
- Keep the existing per-server/per-world data isolation and persistence behavior.
- Use distinct cards for playtime, kills, deaths and available context.
- Missing/unavailable values must render as a dash or an explicit unavailable state, never crash.
- Preserve scrolling, keyboard navigation and parent-screen return behavior.
- Handle malformed/missing statistics data safely; do not overwrite a valid saved file with corrupt data.

### Settings and secondary screens
- Apply shared panel, button, toggle, slider, focus and tooltip styles.
- Keep every existing action reachable.
- Back navigation must return to the correct parent screen.
- Avoid duplicate listeners, unmanaged timers and per-frame allocations.

## 5. Gameplay HUD and overlays

Redesign VYRO-owned HUD elements consistently, with responsive anchoring, configurable placement where applicable, safe margins and collision avoidance. Do not cover critical vanilla gameplay information.

Keep existing accepted HUD features and their semantics. The crosshair may receive only the explicitly requested subtle purple glow and restrained movement feedback; do not add a separate crosshair shape/size/color editor unless the user separately approves it. Health, armor, counters, tooltips, compass/minimap and notifications should use compact high-contrast panels where appropriate. Preserve vanilla HUD behavior unless an accepted VYRO feature explicitly replaces or augments it.

HUD timers and counters must pause or resume according to actual game/session lifecycle; backgrounding the Android app must not fabricate elapsed in-world playtime.

## 6. Performance and fallback levels

Provide a quality setting with at least:
- Full: restrained gradients, glass-like panels and optional subtle effects;
- Reduced: no blur, static gradients, fewer/no particles, minimal shadows;
- Minimal: opaque panels, no decorative animation or glow.

Do not promise a fixed 30+ FPS from UI design alone. Measure actual frame-time/FPS on target hardware and compare with effects enabled/disabled. Avoid expensive effects in per-frame rendering and cache reusable resources safely.

## 7. Engineering audit

Before and during implementation, inspect every screen, widget and HUD renderer for:
- fixed dimensions and clipping on unusual aspect ratios;
- stale or incorrect screen-parent references;
- null/invalid state handling;
- incorrect lifecycle cleanup, listeners, timers or resource ownership;
- repeated allocations and expensive per-frame work;
- input conflicts, missing focus and inaccessible touch targets;
- crashes on disconnect, missing server data, world changes, malformed local data and rapid screen switching.

Use the actual Minecraft 1.21.11 Yarn API. Do not assume older names such as DrawableHelper, ScaledResolution or MatrixStack are valid for this target. Verify current signatures in the exact mappings before coding; modern GUI drawing generally uses DrawContext and current screen/render callbacks. Do not migrate APIs based on this document's examples without verification.

## 8. Validation

Automated checks:
- unit tests for pure layout/scale/anchor calculations and UI state transitions where feasible;
- existing statistics/session timing tests must continue passing;
- static checks and Gradle build.

Manual/runtime checks:
- screen navigation, Escape/back and rapid screen switching;
- mouse, keyboard and touch interactions;
- portrait and landscape, 16:9, 18:9, 20:9 and 4:3-like layouts;
- world/server switching, disconnects, malformed/missing stats data;
- Android background/resume behavior;
- visual quality modes and frame-time comparison on POCO X8 / MojoLauncher.

Do not claim runtime or device testing unless actually performed. A successful CI build alone does not establish in-game correctness.

## 9. Delivery constraints

- Implement in coherent groups of related screens/HUD components, not one tiny commit per control.
- Preserve all accepted features and rejected-feature decisions.
- No final JAR announcement until the final artifact is built and required runtime checks have passed.
- Document reused third-party assets and code with exact upstream version, revision, license, attribution and modifications.
