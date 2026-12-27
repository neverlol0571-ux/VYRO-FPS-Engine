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

## Follow-up pass — screens and HUD overlays

| Area | Change | Status |
|---|---|---|
| Waypoint manager | Applied shared VYRO glass panels/cards, original purple/orange/green accents, and retained the local explored-chunk map, selection, editing, export and scroll behavior. | Source committed; touch/layout tests pending. |
| Quick waypoint entry | Applied the VYRO backdrop/panel and localized heading while retaining the existing coordinate-entry flow. | Source committed; runtime test pending. |
| HUD scale screen | Applied shared theme, clearer scale slider and aligned pointer hit region with the visible track. | Source committed; input test pending. |
| Performance HUD | Applied VYRO panel and readable title/value hierarchy; telemetry sampling behavior unchanged. | Source committed; overlap/performance tests pending. |
| Minimap HUD | Applied VYRO glass frame and matching waypoint/player marker accents; chunk sampling algorithm unchanged. | Source committed; in-game test pending. |
| Survival status HUD | Applied compact themed panels for oxygen and mount status; status calculations unchanged. | Source committed; in-game test pending. |
| Crop readiness HUD | Applied a compact VYRO card and state colors; crosshair-only inspection behavior unchanged. | Source committed; in-game test pending. |
| Food status HUD | Applied a themed panel and consistent bars; cached sampling cadence unchanged. | Source committed; in-game test pending. |
| Diagnostics screen | Reorganized controls into a responsive row, moved search below controls, and applied the shared visual system. | Source committed; small-screen interaction test pending. |
| HUD editor | Applied the shared VYRO backdrop, header panel and draggable glass cards; drag/snap/reset logic unchanged. | Source committed; touch/drag test pending. |

### Follow-up commits

- `23f91dc1d45ba0c57d547bbfb999fa1993cee6b5` — waypoint screens initial theme pass.
- `8efcf933d866dab59a8fac61e6875ce218f8c4be` — corrected method targeting and duplicate annotations.
- `64aefd175bedc936e02876a6018f92cfe34cee53` — minimap HUD theme.
- `5f9261b015505b3095648ce53276bb6d52650f59` — diagnostics screen theme and responsive controls.
- `4ef16f76479dd30b247cfb6f71e39d5bb29994e2` — duplicate annotation cleanup.
- `354a55c5178494f4627fd01fbc5d0cf5118b1acc` — HUD scale screen and slider hitbox.
- `8a27a7283dcf3f2195d4882e2706ec12de5597ab` — performance HUD theme.
- `db578d109f3a1cd4c3e42545e7c70da3e2ce9f57` — survival status HUD theme.
- `8fc37353392223ee18f7d52dcc1e1f08feea1dfc` — crop readiness HUD theme.
- `90b46b13598b25d9f342e2ea7f2414ff58b5350c` — food status HUD theme.
- `300a4500b855095dfd664b8cde47123913f3e6b4` — HUD scale annotation cleanup.
- `17c9605c48e8651ae0e4ceffcb93f18c9a4c9a40` — HUD editor theme.

### Validation status

- A GitHub Actions Build run was observed queued/pending for an earlier commit in this sequence. The latest source commit still needs a completed build result.
- Yarn 1.21.11 API documentation confirms the methods used for gradient fills, scissor clipping, and screen input callbacks. This is API-level verification only, not a successful project compilation.
- No POCO X8/MojoLauncher visual, touch, or FPS test has been performed.
- The redesign remains in progress; keybind/profile screens and additional HUD edge-case/overlap review remain.

### Build verification update — 2026-12-27

- Build #591 on the preceding UI commit failed because `HudEditorScreen.java` contained a duplicated `@Override` annotation. This was corrected in commit `7ff09d3fade82ccd1a7c33237163c761aba0ff8f`.
- Build #592 for that corrected source commit completed successfully: Java 21 setup, Gradle build, and JAR artifact upload all succeeded.
- GitHub Actions artifact `vyro-fps-engine` was produced by run #592 (artifact is an intermediate build output, not declared final).
- This confirms compilation for the current source snapshot only. It does not confirm in-game appearance, touch ergonomics, stability, FPS impact, or compatibility on POCO X8/MojoLauncher.
- The redesign remains in progress. Do not mark the UI task or the mod complete until remaining screen/overlay review and actual device/game validation are done.

Correction commit:
- `7ff09d3fade82ccd1a7c33237163c761aba0ff8f` — remove duplicate `@Override` in HUD editor; Build #592 passed.

## Compact-layout and accessibility pass — 2026-12-27

| Screen/component | Follow-up |
|---|---|
| HUD editor | Preview cards now scale down to available screen width/height; default top-row anchors clear the header, and hitboxes use the same scaled dimensions as the cards. |
| Diagnostics | Toolbar reflows from four columns to two or one on narrow screens; search and log viewport offsets are calculated from the actual toolbar height; footer text is clipped to the viewport. |
| Keybind manager | Replaced the legacy flat overlay with the original VYRO glass theme; rows use one or two columns according to panel width, with matching pointer hitboxes and clipped labels. |
| Quick profiles | Replaced the legacy overlay with VYRO cards and responsive row sizing; descriptions are clipped to available width. |
| Quick waypoint entry | Panel is centered and constrained to available width; field and feedback positions use the calculated panel bounds. |
| Waypoint manager | Panel width/height and map-cell size now respect the available viewport; selection and scroll handlers retained. |
| Low-effects mode | The FX switch now selects a flat, low-decoration path: no background gradients/stars, layered panel highlights, or card bevel accents. The normal mode retains the original VYRO gradient/glass treatment. |

### Compact-layout commits

- `149a4887db1737d64f4b0927360388337f69430b` — scale HUD editor preview cards and align their hitboxes.
- `71b51295398435ed80346a229a22db93376f34db` — responsive diagnostics toolbar and log viewport.
- `5deb80e87812ac92b617f1ef2d72cc8ac6810cf9` — first responsive keybind/profile attempt; superseded by the scoped repair below.
- `3337c4aaa1fc59c93e58ff87ac3311d3a69fed89` — constrain waypoint screens to viewport.
- `d0999ba6493c8a7a3ac32a4b900ff1f55f353262` — restore waypoint click handling and correctly scope keybind/profile rendering.
- `89858fa03565122b55dff23850822dd8452d47dd` — implement full low-effects fallback.
- `9fcaad9b46e5efe09987524170cfef18ed04893f` — remove duplicate override annotations from diagnostics.
- `30680a31116f3d22900d30c3275fc2af9a985584` — remove duplicate override annotations from HUD editor.

### Build status for this pass

- Build #598 failed due to duplicate `@Override` annotations in diagnostics and HUD editor. These were removed in commits `9fcaad9b...` and `30680a31...`.
- Build #601 for corrected source commit 30680a31116f3d22900d30c3275fc2af9a985584 completed successfully: Java setup, Gradle build, and JAR artifact upload all succeeded.
- No visual/touch/FPS test on POCO X8/MojoLauncher has been performed. The screen-size changes are source-level responsive logic and still require in-game checks.

## Build verification and narrow-screen HUD follow-up — 2026-12-27

- Build #601 completed with conclusion **success**. The Build mod and Upload mod JAR steps both succeeded for source commit 30680a31116f3d22900d30c3275fc2af9a985584.
- Build #602 completed with conclusion **success** for documentation commit dc7f770aad02c9ef22f2200efe2fdf7e2b56dee8.
- Both runs produced a vyro-fps-engine artifact (392,620 bytes). These are CI artifacts, not a declaration that the redesign is final.
- A subsequent HUD audit found the food-status overlay used a fixed 116-pixel panel and 104-pixel bars. It now constrains the panel to the scaled screen width, derives bar width from the available panel width, and clips text so it cannot draw beyond narrow viewports. Commit: 9f368b3a731d4108b24741794b46c9ef3c6b663b.
- The food HUD change is source-committed but requires its own CI run before it can be considered compiled.
- Still outstanding: review overlap between independently enabled HUD overlays, validate very small GUI scales/aspect ratios, keyboard/touch/navigation regression, and test in Minecraft 1.21.11 on MojoLauncher/POCO X8. No in-game device test has been performed.
## HUD collision pass — 2026-12-27

- Build #603 completed successfully for commit 9f368b3a731d4108b24741794b46c9ef3c6b663b. The narrow-screen Food HUD width/text fix compiled and its JAR artifact was uploaded.
- HUD review identified a default-position collision: the minimap and food/saturation panel both occupied the upper-right corner. The minimap default is now lower-right, leaving the food panel upper-right; user-saved normalized minimap positions remain respected. Commit: ac3e622f49ebe9ea8bcc95a4611e98f0103522ef.
- This new minimap placement change is committed but awaits its own CI build.
- Remaining checks: user-customized HUD overlap handling, small viewport edge cases, and in-game layout validation on Minecraft 1.21.11 / MojoLauncher. No device test has been claimed.

## Narrow-screen performance HUD pass — 2026-12-27

- Build #605 completed successfully for minimap-position commit `ac3e622f49ebe9ea8bcc95a4611e98f0103522ef`; the default minimap/food separation is CI-verified.
- A further edge-case audit found that Performance HUD forced a 60px minimum text width, which could exceed very narrow scaled viewports. Its panel width is now capped to the actual scaled screen width, text width is derived from the panel's usable interior, and the heading is clipped to that same width.
- Source commit: `32363cf165cf4d3eee0fcdc1925112060522af48`. This change is committed and awaits its own CI result.
- Remaining: review default overlap between independently enabled performance/readiness overlays, verify HUD scale edge clipping and normalized-position persistence, then run in-game tests at narrow/tall and tablet-like aspect ratios. No device/runtime test has been performed.

## Survival HUD right-rail pass — 2026-12-27

- Build #607 completed successfully for the narrow-screen Performance HUD width fix (source commit `32363cf165cf4d3eee0fcdc1925112060522af48`).
- The oxygen and mount cards previously used fixed left-side coordinates and could collide with the Equipment HUD. They now occupy a responsive right-side rail below the food panel; mount information stacks below oxygen, and text/bar widths are constrained by the available viewport width.
- Source commit: `5ee29ee35f539f023a50e4db4488043c667208d0`. Awaiting its own CI result.
- This is a layout-only change; survival calculations and entity data are unchanged. Runtime layout, low-height viewport behavior, and custom HUD scaling still require in-game validation.


## Build #609 and short-viewport survival HUD correction — 2026-12-27

- Build #609 completed successfully for source commit `5ee29ee35f539f023a50e4db4488043c667208d0`. The Java 21 setup, Gradle build, and JAR upload steps all succeeded.
- A follow-up geometry audit found that the previous oxygen/mount Y calculations could reverse their intended order on short scaled viewports, causing the cards to overlap. The oxygen card now remains below the food card at its dedicated right-rail position; the mount card stays below oxygen and is suppressed when its full panel cannot fit vertically. Oxygen is also suppressed only on exceptionally short viewports where it cannot fit below the food panel.
- Both survival cards now calculate their panel and text origins from the actual panel bounds, preventing negative left edges on very narrow scaled widths.
- Source correction: `3852fd83c79b340cda3b5ff22768c0948b45c32b`. This correction is committed and requires its own CI run.
- No POCO X8/MojoLauncher runtime validation has been performed. The mount card's intentional hide-on-insufficient-height behavior must be checked in-game at compact GUI scales.


## Build #611 and HUD scale safety correction — 2026-12-27

- Build #611 completed successfully for survival HUD viewport correction commit `3852fd83c79b340cda3b5ff22768c0948b45c32b`; Gradle build and JAR upload succeeded.
- The HUD scale audit confirmed that a screen-centred transform with values above 100% can move edge-anchored custom HUD panels beyond the viewport. Until every individual overlay supports scale-aware anchor geometry, the global HUD scale is now limited to 60–100%. The slider labels and pointer-to-scale mapping were updated to match the new range.
- This intentionally prioritizes avoiding clipped panels over allowing enlargement. A future per-overlay layout pass can restore values above 100% safely.
- Source commit: `2ef148637049af0a0b95704f3fff6b19d14c806e`; its own CI run is required. No runtime test on POCO X8/MojoLauncher has been performed.


## HUD scale slider label correction — 2026-12-27

- Build #613 completed successfully for source commit `2ef148637049af0a0b95704f3fff6b19d14c806e`; Java 21 setup, Gradle build, and JAR upload all succeeded.
- A post-build review found the HUD scale slider's upper caption still displayed `140% +` even though the supported range had been reduced to 60–100%. The caption now correctly displays `100% +`; the actual scale bounds and pointer mapping are unchanged.
- Source commit: `0bd94121c60c006e3b78150e1080549162babfc5`. Its CI build is pending; do not treat this correction as compiled until that run completes.
- The HUD editor still needs an in-game touch/drag pass. No POCO X8/MojoLauncher runtime validation has been performed.


## Build #615 and readiness HUD narrow-viewport pass — 2026-12-27

- Build #615 completed successfully for source commit `0bd94121c60c006e3b78150e1080549162babfc5`; the Gradle build and JAR upload steps succeeded.
- The readiness HUD used a fixed 112px layout and fixed 42px durability bars. On a scaled viewport narrower than that, the bars could extend past the screen edge. It now sizes the card to the available width, clips text to the card, and hides optional durability bars when there is insufficient room.
- Source commit: `cf8b9ab0e3bcd0c2a6244f724d2b8bec560931ee`. CI build is pending; compilation is not yet verified for this change.
- This is a presentation/layout-only change. The local health, armor, ping, and durability snapshot logic is unchanged. No POCO X8/MojoLauncher runtime validation has been performed.


## Build #617 failure and correction — 2026-12-27

- Build #617 completed with **failure** during `:compileJava`. The readiness HUD layout pass referenced `screenWidth` and `screenHeight` before defining them; no JAR artifact was uploaded.
- Corrected the source to read the scaled viewport dimensions from Minecraft's active window (`client.getWindow().getScaledWidth()` and `getScaledHeight()`) before calculating the panel width and normalized position.
- Correction commit: `03b35e3dbe06af835f0dcd8896a2e9624a100cb9`.
- A fresh CI run for this correction is required. Do not treat the readiness HUD change as compiled until that run succeeds.
- No POCO X8/MojoLauncher runtime validation has been performed.
