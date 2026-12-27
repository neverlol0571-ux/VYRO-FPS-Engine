# VYRO UI redesign — implementation log

Target: Minecraft Java 1.21.11 / Fabric / Java 21 / Android MojoLauncher.

Source of requirements: `docs/references/меню.PDF`. The file currently contains a Russian text specification despite its `.PDF` extension. This document tracks implementation against that specification.

## Non-negotiable design ownership

- VYRO's menu, screen layouts, HUD presentation, icons, typography choices, and navigation are original MineReal_Studio work.
- Do not copy or port menus, visual layouts, assets, branding, navigation structures, or UI source code from other clients/mods.
- Third-party research may inform non-UI algorithms and isolated technical feature logic only, subject to license and compatibility review.
- The intended identity is dark black/purple with orange and light-green accents, subtle iridescent gradients, glass-like layered panels, and sparse star details.

## Implemented in this pass

| Area | Implementation | Status |
|---|---|---|
| Shared visual primitives | Added `VyroUiTheme.java`: VYRO color tokens, layered translucent panels, rounded-corner approximation, cards, buttons, low-cost gradient background and deterministic sparse stars. | Source committed; runtime validation pending. |
| Main control center | Rebuilt `ClickScreen` with responsive compact and wide layouts, Russian category labels, larger feature rows, a mobile horizontal category rail, wide-screen side rails, live FPS/RAM/profile cards, search, filters, and existing feature actions. | Source committed; interaction/layout testing pending. |
| Effects fallback | Added persistent `ui_effects` preference to existing UI properties. FX toggle disables decorative stars and is available in compact and wide menu layouts. | Source committed; persistence test pending. |
| Statistics | Restyled `StatisticsScreen` with VYRO background/panel/card system, responsive row sizing, scroll support and existing per-world/server data source. | Source committed; runtime testing pending. |

## Technical constraints

- The glass appearance is currently a lightweight layered-alpha approximation. It does not sample/blur the game framebuffer; real blur is deferred until its render cost and compatibility can be tested.
- Gradients use Minecraft 1.21.11 `DrawContext.fillGradient`; panels use simple fill primitives rather than external UI frameworks.
- Star decoration is deterministic and bounded (28 tiny draw calls per frame while effects are enabled); no particle objects or background threads are created.
- The effects toggle currently controls decorative stars. More expensive blur/animation features have not been added.
- No third-party menu or UI code/assets were copied.
- Source changes have not yet been compiled or run on POCO X8/MojoLauncher. No runtime FPS, touch, or visual pass claims are made.

## Remaining migration work

1. Restyle the waypoint manager and quick-waypoint input using the same VYRO theme; audit small-screen scrolling and touch hit areas.
2. Restyle keybind, profile, HUD scale/editor and diagnostics screens without changing their feature semantics.
3. Audit all HUD/overlay classes for safe screen-edge anchoring, overlap, readability and mobile scale; apply a consistent VYRO presentation where appropriate.
4. Add contrast/effects accessibility controls and ensure low-effects mode covers every decorative layer.
5. Review navigation return paths, ESC behavior, focus handling, touch gestures and screen resize/reinitialization.
6. Add automated layout/state tests where practical, then run Gradle CI and device/manual tests at 16:9, 20:9 and tablet-like aspect ratios.
7. Do not mark the redesign complete until compilation, regression tests and actual in-game/device checks pass.

## Source commits in this implementation pass

- `f2bcc845cfa88cab46b038e2f37ddbf2649fcd85` — initial VYRO theme primitives.
- `35db762bca72ce587b1a64ecf7b93f6a6e3723d8` — responsive main control center.
- `55c4171af398172d1ee1fa63ce24052ad6772f8f` — Statistics screen restyle.
- `deecaa295d53ea405dd0863a8777419f18023ecc` — gradient/glass refinement.
- `4e3746c350fce7c94eeb2e5b69516cc4308b80b8` — FX toggle exposed in wide and compact layouts.
- `61d07682c121a0a65b213d281558040649bcc909` — compact layout spacing correction.
