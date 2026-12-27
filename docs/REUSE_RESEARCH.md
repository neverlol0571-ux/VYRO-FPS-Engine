# VYRO Client — Reuse Research Register

> Living register of third-party mods and libraries researched as possible sources of already-implemented functionality. This is a research log, not an approval to import code or binaries.
>
> Target: Minecraft Java 1.21.11, Fabric, Java 21, Android / MojoLauncher. All candidates remain unintegrated until source, exact revision, license obligations, dependency graph, mappings/API compatibility, and Android runtime impact are checked.
>
> Status meanings:
> - **Candidate — source/license reported:** useful feature and public license/version information found; source-level audit still required.
> - **Needs verification:** useful lead, but source/license/version evidence is incomplete.
> - **Not approved:** known license or compatibility barrier prevents reuse under current plan.
> - **Excluded:** do not pursue for this project.

## Search log — 2026-12-27

### Candidates

| Project | Potential VYRO feature | License / version evidence | Status and next checks |
|---|---|---|---|
| [FerriteCore](https://github.com/malte0811/FerriteCore) | Reduce memory footprint | Previously identified as MIT with a Fabric 1.21.11 build. | **Candidate — source/license reported.** Audit exact target branch, mixins, dependencies, and whether its memory optimizations can be integrated without conflicts. |
| [ImmediatelyFast](https://github.com/RaphiMC/ImmediatelyFast) | Rendering/UI/HUD/particle performance | Previously identified as LGPL-3.0-or-later with a Fabric 1.21.11 release. | **Candidate — source/license reported.** LGPL compliance and dynamic/linking or source-distribution obligations need legal review; inspect render hooks and Android compatibility. |
| [Inventory Sorter](https://github.com/meza/Inventory-Sorter) | Inventory sorting | Previously identified as MIT; a Fabric 1.21.11 release was reported. | **Candidate — source/license reported.** Verify exact release tag, required libraries, screen mixins, and touch controls. |
| [Shulker Box Tooltip](https://modrinth.com/mod/shulkerboxtooltip/) | Accepted VYRO Container Preview (#51) | MIT; Fabric 1.21.11 release exists. | **Strong candidate.** Source project is linked from Modrinth. Inspect the exact Fabric 1.21.11 source and decide whether to port the feature or include a compliant internal dependency. Preserve notices. Android tooltip layout/touch behavior must be checked. |
| [Measurements](https://github.com/Mrbysco/Measurements) | Measure distances between two world positions | MIT; Modrinth lists Fabric and Minecraft 1.21.10–1.21.11. | **Candidate — source/license reported.** Repository contains common/Fabric modules and a 1.21 branch. Check actual Fabric 1.21.11 build, whether the feature needs a server item, and whether a client-only VYRO adaptation is feasible. |
| [Diorama](https://github.com/SunkenInTime/diorama) | Map, minimap, waypoints, death marker, explored-world map | MIT; Fabric 1.21.11 release confirmed. | **Strong candidate for technical study, not yet approved for code import.** Feature set is broad. Audit radar/waypoint behavior against VYRO's permitted feature scope; do not import unrelated or unfair player-tracking functionality. Review GPU map baking, background chunk processing, storage, dependencies and mobile GPU load. |
| [The Schematic Index](https://github.com/Fudgedy/schematic-index) | Schematic catalogue, 3D preview, material list and build progress | MIT; Fabric client-side; Minecraft 1.21.11 listed. Requires Litematica and MaLiLib. | **Candidate — dependency-heavy.** Verify exact repository release and the licenses/versions of Litematica and MaLiLib before any reuse. Catalogue/network features need separate review. |
| [Litematica](https://github.com/maruohon/litematica) | Schematic preview and building assistance | Source repository identified; exact license and 1.21.11 dependency compatibility not yet audited in this pass. | **Needs verification.** Inspect license, MaLiLib dependency, mappings, render hooks and mobile UI before deciding. |
| SchematioConnector | In-game schematic management | A 1.21.11 project lead was found, but exact source/license evidence is not yet recorded. | **Needs verification.** Do not import until canonical source, license, dependencies and version are confirmed. |
| Conflux Map | Map and waypoint functionality | A project lead was found; exact canonical source and license obligations need rechecking. | **Needs verification.** Reconfirm source, license, exact 1.21.11 release, and whether features overlap existing VYRO functions. |
| Velorise Simple Map | Map/minimap and biome/waypoint display | A project lead was found; exact canonical source/release/license evidence needs rechecking. | **Needs verification.** Do not treat the earlier search result as import approval. |

### License / reuse exclusions and cautions

| Project | Reason | Status |
|---|---|---|
| Entity Culling (tr7zw) | Protective License terms previously found; source availability does not grant the redistribution rights required by the current VYRO plan. | **Not approved** unless explicit permission or a suitable alternative license is obtained. |
| LambDynamicLights | Lambda License is not standard FOSS and binary redistribution was reported to require written approval. | **Not approved** without written permission. |
| Waydot | Source-available terms were reported to restrict redistribution of modified JARs. | **Not approved** for current public distribution plan. |
| Waypoints Minimap | All Rights Reserved. | **Not approved** for source copying absent permission. |
| Server-Statistics | All Rights Reserved; useful as behavioral reference only. | **Not approved** for code reuse absent permission. |

## Existing research notes

- **PlayClock** — GPL-3.0, Minecraft 1.21.11/Yarn and local JSON playtime tracking. Useful reference for per-world/per-server time tracking. VYRO already has its own Statistics implementation; do not replace it without a concrete reason. Any code reuse requires GPL compliance and pinned revision.
- **Tickwatch / Fiw Clock** — MIT, source commit previously recorded as `2ee09551da4ff7941f425fd53251a732780ee0c9`. Architecture reference only; server-side parts are not a client-only drop-in.
- **Server-Statistics** — behavior reference only; All Rights Reserved.
- **Death Counter** — Modrinth listing previously claimed MIT/Fabric through 1.21.11, but canonical GitHub source/revision was not verified. Do not copy until verified.

## Research and import rules

1. Search for an existing implementation before writing an accepted feature from scratch.
2. Record every meaningful candidate here during the research, including negative license findings and unresolved leads.
3. For each candidate, record canonical source URL, exact tag/commit, license file and obligations, target Minecraft/Fabric version, dependencies, relevant source packages/mixins, and maintenance status.
4. Distinguish a mod that can be used as a dependency from source code that can legally be copied or adapted. These are not interchangeable.
5. Check compatibility with this project's exact Minecraft 1.21.11, Yarn `1.21.11+build.6`, Fabric Loader `0.20.1`, Fabric API `0.141.7+1.21.11`, Java 21, and Android/MojoLauncher. Upstream support for desktop Fabric does not prove Android compatibility.
6. Do not bundle third-party JARs or copy source until license obligations, attribution/notices, dependencies, security review, and conflicts have been checked.
7. Imported UI must be integrated into VYRO's Russian UI and feature toggles; do not expose unrelated upstream screens or features.
8. No candidate in this register is integrated or runtime-tested on POCO X8 unless a later entry explicitly says so.
9. Keep this register current after every research batch. Record whether each candidate is accepted for integration, deferred, rejected, or needs further verification.


## Search log — 2026-12-27 (batch 2)

### New candidates and source checks

| Project | Potential VYRO use | Evidence found | Status / restrictions |
|---|---|---|---|
| [Item Organizer](https://modrinth.com/mod/item-organizer/) | Creative-mode inventory grid, saved block palettes, visual grouping, customizable screen layout; useful as a UI/interaction reference for VYRO's building-related screens. | Modrinth lists MIT, Fabric client-side, Minecraft 1.21.11. Its page describes custom grids, color gradients, hotbar palettes, profiles, undo/redo and configurable UI. A canonical source repository URL was not exposed in the inspected page; the generic Modrinth "open source" link is not proof of the project's source location. | **Needs verification.** Do not copy code yet. Find and verify the author's actual repository, exact 1.21.11 tag/commit, license file, dependencies and screen/input implementation. If studied, focus on UI layout and palette organization; do not assume all palette actions are suitable for multiplayer. |
| [YKREZ Client](https://modrinth.com/mod/ykrez-client) | HUD layout concepts (FPS graph, coordinates, memory, session timer, keystrokes) and configurable menu/panels; possible reference for VYRO HUD and settings UX. | Modrinth lists MIT, Fabric client-side, Minecraft 1.21.11 and Java 21. Description documents movable HUD elements, animated menu, category dropdowns, draggable panels, scroll and saved settings. Canonical source repository was not verified from the inspected page. | **Needs verification.** Research lead only, not approved for source reuse. Locate the exact upstream repository and audit each module before any port. For VYRO, only consider ordinary informational HUD and menu patterns; no feature from this project has been imported. |
| [Builder's Inventory](https://github.com/LegoMaster3650/Builders-Inventory) | Creative inventory organization and saved build-item collections. | Public GitHub source and MIT license are visible; Modrinth lists client-side Fabric support through Minecraft 1.21.11. Requires YetAnotherConfigLib (YACL) and Fabric API for the listed 1.21.11 release. | **Excluded from current reuse plan.** Its extended client-side inventory persists across servers/worlds, and its own documentation warns that the hotbar swapper may be treated as cheating on some servers. Do not port these gameplay-affecting functions. Reconsider only isolated, non-gameplay UI ideas if a specific need arises and source audit confirms clean separation. |

### Reviewed but not suitable

| Project | Reason | Status |
|---|---|---|
| [KeepThatInventoryOpen](https://modrinth.com/mod/keepthatinventoryopen/) | MIT and Fabric releases are listed, but its core behavior changes inventory-close packet handling and allows storing items in the crafting grid/mouse slot; its own page warns some servers may regard this as an unfair advantage. | **Excluded** from VYRO. No source reuse. |

### Batch 2 conclusion

- Best new research lead for visual organization: Item Organizer, pending canonical source verification.
- Best new HUD/menu research lead: YKREZ Client, pending canonical source verification.
- Builder's Inventory and KeepThatInventoryOpen are not being integrated because their gameplay/inventory behavior creates server-fairness concerns.
- No source code, dependency, binary, or feature from this batch has been integrated into VYRO. No JAR was built or runtime-tested as part of this research batch.


## Search log — 2026-12-27 (batch 3)

### New candidates

| Project | Potential VYRO use | Source / license / version evidence | Status and next checks |
|---|---|---|---|
| [Better F3 HUD](https://github.com/shafvantalat/betterf3hud) | Always-visible, configurable information HUD: FPS, 1% FPS, client tick information, coordinates, biome, entity information, custom colors/position, settings screen and keybinds. | Canonical GitHub source found. MIT license file verified. `gradle.properties` specifies Minecraft 1.21.11, Yarn `1.21.11+build.6`, Fabric API `0.141.6+1.21.11`, Loader `0.19.5`, Java project. Modrinth lists Fabric client-side support for 1.21.10–1.21.11. | **Strong candidate for source audit.** Exact MC/Yarn match; Fabric API is close to VYRO's `0.141.7+1.21.11`, but loader differs from VYRO's `0.20.1` and needs compatibility testing. Repository currently shows only two commits and no releases; inspect all source, mixins, settings persistence, scaling/touch behavior and maintenance before copying. Preserve MIT copyright/license. Entity info must be limited to ordinary visible target data; do not extend into hidden tracking. |
| [Spatial GUI](https://github.com/tastytrash/Spatial-GUI) | Visual editor and configurable screen rendering; screen scale/opacity/position/rotation, animations, profiles, GUI visibility controls. Could inform optional visual treatments for menus, but does not directly implement VYRO's main menu redesign. | Canonical GitHub source and MIT `LICENSE.txt` verified. Modrinth lists Fabric client 1.21.11 release `1.9.1-fabric+1.21.11`. Build matrix includes a 1.21.11 Fabric target with Fabric API `0.140.0+1.21.11`, Loader `0.18.4`, YACL `3.8.2+1.21.11-fabric`, Mod Menu `17.0.0`, Java 21. | **Research reference only; not approved for direct integration yet.** It modifies GUI and camera rendering, with documented mod conflicts. 3D screen effects may be expensive or awkward on Android touch devices. VYRO should borrow only relevant design/animation ideas if useful, not adopt the entire 3D GUI system without POCO X8 profiling. Preserve MIT notice if any code is copied. |
| [BetterF3 (original)](https://github.com/cominixo/BetterF3) | Alternative debug HUD implementation. | Modrinth listing reports MIT, but the inspected canonical repository's default branch `architectury/1.18` has stale Gradle properties for Minecraft 1.18.2 and a `LICENSE` file was not found at repository root. | **Not approved for source reuse.** Do not confuse it with the separate Better F3 HUD project above. Revisit only if a current 1.21.11 source branch and license can be verified. |
| [Display Information](https://modrinth.com/mod/display-information) | Contextual tooltip for contents of supported block inventories when looking at them; possible building/container UX reference. | Modrinth lists MIT and Fabric client Minecraft 1.21.11. Its description covers chiseled/double-sided bookshelves, beehives and bee nests. No canonical source repository link was exposed on the inspected project page. Bee counts are not vanilla-synced and require a server request/mod installation. | **Needs verification.** Do not copy until canonical source, exact revision and license file are confirmed. If pursued, limit to data already available client-side; do not add server queries or hidden information. |

### Batch 3 compatibility notes

- Better F3 HUD is the most directly relevant candidate for VYRO's on-screen HUD work. Its version properties closely match the project's Minecraft/Yarn baseline, but the repository is very new and has minimal commit history. It is not yet approved for code import.
- Spatial GUI's 1.21.11 Fabric target uses older-but-nearby Fabric API and Loader versions and adds YACL/Mod Menu dependencies. More importantly, it changes rendering/camera behavior; Android performance, touch usability, and conflicts with VYRO's own HUD/menu must be tested before any integration.
- The original BetterF3 repository and Better F3 HUD are distinct projects and must not be conflated.
- No code, JAR, dependency or feature from this batch has been integrated. No Android/POCO X8 runtime test has been performed.


## Search log — 2026-12-27 (batch 4)

### New candidates

| Project | Potential VYRO use | Source / license / version evidence | Status and next checks |
|---|---|---|---|
| [HudForge](https://github.com/KotaNch/hudforge) | Drag-and-drop HUD editor; reusable widgets/templates for coordinates, FPS, armor/tool durability, biome, time, speed, light level, health/hunger and XP; per-widget opacity/scale and presets. | Canonical GitHub source verified from Modrinth's official "View source" link. MIT `LICENSE` fetched from GitHub. `gradle.properties`: Minecraft 1.21.11, Yarn `1.21.11+build.6`, Fabric API `0.141.4+1.21.11`, Loader `0.19.3`, Java build. Modrinth listing confirms client-side Fabric 1.21.11 and MIT. | **Strong candidate for selective source reuse.** Minecraft/Yarn match exactly; Fabric API is one patch behind VYRO's `0.141.7+1.21.11`, Loader differs (0.19.3 vs 0.20.1). Small/new project (34 commits, no GitHub releases shown, low adoption), so audit source quality, input handling, resolution scaling, touch controls, configuration format and dependencies. Reuse only the HUD editor/data widgets if the source audit passes; preserve MIT copyright/license. No POCO X8 testing yet. |
| [Zoomify](https://modrinth.com/mod/zoomify) | Configurable client-side zoom, as a possible source for an accepted visual/QoL zoom function if present in VYRO's decision list. | Modrinth confirms Fabric client 1.21.11 release 2.15.2+1.21.11 and LGPL-3.0-only. CurseForge also lists Fabric 1.21.11. GitHub source repository has not yet been positively identified in this batch. | **Candidate — source/revision verification pending.** LGPL-3.0-only requires careful compliance if copied/modified or distributed; inspect source, dependency graph, keybind behavior, input scaling and Android touch support before any decision. Do not copy or bundle yet. |
| [Show Durability](https://modrinth.com/mod/show-durability) | Numeric durability overlay on inventory and hotbar item icons. | Modrinth confirms MIT and Fabric client 1.21.10–1.21.11. GitHub repository search found a likely upstream repository, `Thomilist/show-durability`, but its current default branch is already on Minecraft 26.4 / Java 25. The inspected branch had no root LICENSE file and no 1.21.11 build metadata. | **Needs verification / not approved yet.** The current repository state does not establish that the exact 1.21.11 source revision is MIT-licensed. Find the matching historical tag/commit and license before considering reuse. |

### License / source cautions

- **Durability Tooltip** is not a reusable-source candidate: Modrinth lists All Rights Reserved, despite a 1.21.11 Fabric release. Behavior reference only; no copying absent permission.
- **HUDForge** is MIT, but its upstream repository is new and has no GitHub release artifacts shown. The Modrinth release listing is not a substitute for source review or Android runtime testing.
- **Zoomify** is LGPL-3.0-only, not MIT. Any source adaptation or binary distribution must meet the applicable LGPL obligations and preserve notices/source access as required.

### Batch 4 conclusion

- HudForge is the strongest new candidate for VYRO's configurable HUD editor and widget architecture.
- Zoomify is a possible visual QoL reference, subject to source identification and LGPL compliance.
- Show Durability remains unapproved until the exact 1.21.11 source and license are proven.
- No code, JAR, dependency or feature from this batch has been integrated. No Android/POCO X8 runtime test has been performed.


## Search log — 2026-12-27 (batch 5)

### New candidates

| Project | Potential VYRO use | Source / license / version evidence | Status and next checks |
|---|---|---|---|
| [AppleSkin](https://github.com/squeek502/AppleSkin) | Food/hunger HUD: saturation and exhaustion visualization, food tooltip values, predicted hunger/saturation restoration and related debug information. | Modrinth release `3.0.7+mc1.21.11` confirms Fabric 1.21.11 and Unlicense. Official source link points to `squeek502/AppleSkin`; repository exposes Unlicense. The fetched default branch is old Forge 1.16.4; README explicitly says Fabric code is in a separate `-fabric` branch. | **Candidate — exact Fabric 1.21.11 source branch not yet verified.** Do not copy from the old default branch. Locate and inspect the matching Fabric branch/tag, its dependency versions and HUD mixins before reuse. No mobile test yet. |
| [Chat Heads](https://github.com/dzwdz/chat_heads) | Cosmetic chat UI: show a sender's player head next to chat messages; potential reusable chat-rendering implementation. | Official source `dzwdz/chat_heads`; GitHub MPL-2.0 LICENSE fetched. Modrinth release `1.2.1` confirms Fabric client 1.21.11; later listing also shows 1.21.11 builds. Source repository's current default branch has moved to Minecraft 26.4 / Java 25, so the exact historical 1.21.11 tag/commit must be pinned. | **Strong behavior candidate; source revision audit pending.** If adapting source, MPL file-level copyleft and notice obligations must be respected. Check chat renderer compatibility, skin lookup/cache behavior, memory use and touch/UI scaling. No code copied. |
| [Enchantment Descriptions](https://github.com/Darkhax-Minecraft/Enchantment-Descriptions) | Contextual item tooltip descriptions for enchantments, with localization; possible reuse for VYRO's tooltip/help layer. | Modrinth confirms Fabric 1.21.11 build `21.11.2`, client-side support, LGPL-2.1-only. Official source `Darkhax-Minecraft/Enchantment-Descriptions`; inspected source branch `1.20.4` identifies LGPL V2.1, but is not the 1.21.11 build. | **Candidate — exact 1.21.11 source revision and license file still need verification.** The current evidence confirms project license and compatible published build, not a matching source snapshot. Check dependency (Bookshelf) and tooltip mixins before any reuse. |
 
### Not approved for source reuse

- **Better Advancements**: Modrinth lists Fabric 1.21.11 and a non-standard “Don't Be a Jerk” license. Do not copy or redistribute code until the exact license text and permissions are reviewed; behavior/UI reference only for now.
- **AppleSkin**: the public source repo's default branch is an old Forge branch. The existence of a Fabric 1.21.11 release does not itself prove the currently inspected source branch matches it.
- **Enchantment Descriptions**: published 1.21.11 build is confirmed, but the inspected Gradle file belongs to an older 1.20.4 source branch. No source copying approval yet.

### Batch 5 conclusion

- AppleSkin is a useful candidate for a food/hunger HUD.
- Chat Heads is a useful candidate for a cosmetic chat enhancement; MPL compliance and exact historical source revision are mandatory.
- Enchantment Descriptions is a useful localized tooltip candidate; LGPL-2.1 compliance and exact source revision are mandatory.
- No code, JAR, dependency or feature from this batch has been integrated. No Android/POCO X8 runtime test has been performed.


## Search log — 2026-12-27 (batch 6)

### New candidates

| Project | Potential VYRO use | Source / license / version evidence | Status and next checks |
|---|---|---|---|
| [ClubClient](https://github.com/ClubClient/clubclient) | Selective reuse of configurable HUD layout/editor, FPS widget, armor durability display, status-effect timers, food/saturation display, Shulker Box tooltip, zoom, Russian searchable settings menu, profile backup/transfer patterns. | Canonical GitHub source and MIT LICENSE verified. Project README lists Fabric client support for 1.21.11 and Java 21. Exact version node `versions/1.21.11/gradle.properties`: Minecraft 1.21.11, Yarn `1.21.11+build.6`, Fabric API `0.141.5+1.21.11`. Loader in root `gradle.properties`: 0.19.3. README documents build and disposable client-test commands. UI font Onest is separately under SIL Open Font License 1.1 and has third-party notices. | **Strong candidate for selective source reuse.** Version/mappings match VYRO; Fabric API is one patch behind and Loader is older than VYRO's 0.20.1. The repository also contains modules outside the desired safe subset; do not copy the full mod. Allowlist only HUD editor/layout, FPS, armor/status/food information, Shulker tooltip, zoom and safe profile/configuration patterns. Exclude unrelated combat/target modules. Preserve MIT and third-party font notices. Audit mixins, dependencies, input, scaling and touch operation before copying. |
| [KoHs Inventory Tweaks](https://github.com/kerlycanelita/KoHs-Inventory-Tweaks) | Selective reuse of inventory GUI scaler, resource-pack-aware inventory visuals, color/opacity controls, responsive dark-violet glass menu, cursor landing and item highlighting. Could inform VYRO inventory presentation and touch-friendly UI. | Canonical GitHub source and MIT LICENSE verified. Dedicated 1.21.11 source folder `versions/kohs-inventory-tweaks-1.21.11`; its Gradle properties specify Minecraft 1.21.11, Fabric API `0.141.6+1.21.11`, Loader 0.19.3, Mod Menu 17.0.0, Java target 21. Modrinth documents Russian UI and layouts fitting GUI scales 2–4. | **Strong visual/GUI reference; selective code candidate.** Source version and license are verified; API patch is one behind and loader is older than VYRO's. Keep to inventory GUI scaling, appearance, cursor placement and item highlighting. Exclude unrelated player-visibility rendering and avoid importing whole project. Audit JCodec bundled dependencies, mixins, slot-coordinate correctness and small-screen/touch behavior. No device test yet. |
| [LifeTweaks](https://modrinth.com/project/lifetweaks) | Potential patterns for FPS/Ping HUD, effect timers, armor durability HUD, categorized settings sidebar, drag-and-drop color picker and UI layout. | Modrinth lists Apache-2.0, Fabric client 1.21.11, Fabric API required and Mod Menu optional. The public page does not expose a canonical source link in the inspected links section; footer states “All rights reserved,” creating a licensing/source ambiguity. | **Reference only / not approved for copying.** Need author-confirmed canonical source and a consistent license statement. Only informational HUD/UI patterns are relevant; no feature code copied. |

### Not approved / caution

- The ClubClient and KoHs repositories contain additional modules outside VYRO's current safe reuse scope. Do not copy entire projects or import unrelated modules simply because the overall repository is MIT.
- KoHs 1.21.11 uses Fabric API 0.141.6 and Loader 0.19.3; VYRO currently uses API 0.141.7 and Loader 0.20.1. Compatibility must be established by source-level porting and CI, not assumed.
- LifeTweaks has a Modrinth Apache-2.0 label but no confirmed source link in the inspected page and an “All rights reserved” notice. No reuse approval until resolved.

### Batch 6 conclusion

- ClubClient is the best new code candidate for safe HUD/editor pieces.
- KoHs Inventory Tweaks is the best new candidate for inventory UI scaling and visual customization patterns.
- LifeTweaks remains behavior/UI reference only pending source and license clarification.
- No code, JAR, dependency or feature from this batch has been integrated. No Android/POCO X8 runtime test has been performed.


## Search log — 2026-12-27 (batch 7)

### New map / waypoint research

| Project | Potential VYRO use | Source / license / version evidence | Status / next checks |
|---|---|---|---|
| [EzWaypoints](https://github.com/KristopherZlo/ezwaypoints) | Lightweight local waypoint manager and world-space labels, with separate profiles for each multiplayer server and each singleplayer world instance. Potential reference for VYRO's local navigation and per-world data isolation. | Canonical GitHub source, MIT LICENSE, and README verified. README states client-only Fabric support for Minecraft 1.21.8–1.21.11; Gradle properties show Fabric Loader 0.18.2, while this project targets 0.20.1. Exact source commit/tag and Fabric API version still need pinning. | **Strong candidate for isolated waypoint code/UI study.** Audit storage, world identity, render hooks, and touch controls. Do not import or expose its optional teleport action; VYRO should use local markers only. Android/POCO X8 runtime compatibility is unverified. |
| [Conflux Map](https://github.com/Conflux-Union/conflux-map) | Explored-terrain minimap/world-map cache, dimension layers, and local waypoints; useful architecture reference for map rendering and per-world cache. | Canonical source identified; Modrinth lists GPL-3.0-only and an exact Fabric 1.21.11 release. Requires Fabric Loader and Fabric API; optional MaliLib. Its seed-prediction features ship native libraries for desktop OS/architectures, which does not establish Android support. | **Candidate — GPL obligations and platform risk.** Only study ordinary explored-terrain mapping and local waypoint portions. Exclude entity radar, structure prediction/search, and any hidden tracking. Pin exact source tag/commit, audit dependencies and GPL compliance, and verify Android build/runtime before any reuse. |

### Additional exclusions / scope notes from this batch

| Project / feature | Reason | Status |
|---|---|---|
| [OFF Client](https://modrinth.com/project/off-client) | All Rights Reserved; bundled feature set contains unrelated gameplay utilities. | **Not approved** for source reuse. |
| [Waydot](https://modrinth.com/mod/waydot/) | Source-available license restricts public redistribution; this remains unsuitable for VYRO's public distribution plan. | **Not approved.** |
| [Xaero's Minimap / World Map](https://modrinth.com/mod/xaeros-minimap) | All Rights Reserved. | **Not approved** for source copying absent permission. |
| Radar, entity/player tracking, seed-predicted structure locations, and teleport actions | Outside the safe/local navigation scope selected for VYRO. | **Excluded from VYRO reuse scope**, even when present in otherwise useful map projects. |

No code, dependencies, or binaries from this batch have been integrated. No JAR build or POCO X8 runtime test was performed.


## Search log — 2026-12-27 (batch 8)

### New UI / map implementation research

| Project | Potential VYRO use | Source / license / version evidence | Status / next checks |
|---|---|---|---|
| [Vanta Client](https://github.com/ItsDropper/Vanta-Client) | Architecture and UI reference for a unified settings hub, theme tokens, configurable panel opacity/scale, HUD editor, modular feature registry, profiles, and a public addon API. | Canonical GitHub source and MIT LICENSE verified. README targets Minecraft 1.21.11 / Java 21; Gradle properties specify Loader 0.19.3 and Fabric API 0.141.4+1.21.11, below VYRO's current Loader 0.20.1 and API 0.141.7. Project is multi-module; UI renderer uses NanoVG/OpenGL and a Blaze3D fallback for other backends. It embeds a platform-specific WebRTC native runtime for separate desktop OS builds. | **Reference only; not approved as a drop-in or full source import.** Potentially study isolated UI layout/HUD editor patterns after source review. Do not reuse unrelated gameplay/combat modules. Desktop native runtime and renderer assumptions are a major Android/MojoLauncher compatibility risk; isolate and verify dependencies before any port. |
| [FastFastMap](https://github.com/Rangesa/fastfastmap) | Explored-chunk map rendering, worker queue, LOD tile pyramid, persistent per-world/server cache, fallback tiles, and bounded GPU tile cache. | Canonical GitHub source, MIT LICENSE, README and Gradle properties verified. Minecraft 1.21.11, Yarn 1.21.11+build.4, Loader 0.20.1, Fabric API 0.141.6+1.21.11. Modrinth lists client-side Fabric 1.21.11. README states up to 4 worker threads, 128 GPU tiles and RAM tile cache capped at 512 tiles (~128 MB); Modrinth lists RTX 3000-series or higher as requirement. | **Algorithm/reference candidate only; not approved for direct integration on POCO X8.** Version alignment is good, but stated hardware requirement and 128 MB RAM tile cache are unsuitable assumptions for a constrained mobile profile. Audit memory caps, GPU texture lifecycle, chunk privacy/visibility semantics and touch controls; if adapting ideas, redesign for much lower memory and worker budgets. |

### Scope and compatibility notes

- Vanta's broad feature list includes unrelated gameplay modules. This entry is strictly about UI architecture, themes, settings, HUD editor and extension API; unrelated gameplay features are excluded from VYRO reuse consideration.
- FastFastMap's map should be treated as a cache of terrain the client has actually received/explored. Do not add hidden entity/player tracking, prediction, or server-data extraction.
- Neither project has been built inside VYRO, integrated, or tested on POCO X8. No JAR was produced in this batch.


## Search log — 2026-12-27 (batch 9)

### New performance / memory research

| Project | Potential VYRO use | Source / license / version evidence | Status / next checks |
|---|---|---|---|
| [Afterburner](https://github.com/HamdanProfessional/afterburner-optimization/tree/fabric-1.21.11) | Candidate source for granular performance optimizations: chunk render batching/culling, compact vertex data, reduced allocations and chunk memory, resource loading, lighting and selected world-simulation hot paths. | Canonical source branch `fabric-1.21.11` inspected. MIT LICENSE verified. Branch Gradle properties specify Minecraft 1.21.11, Fabric Loader 0.20.1, Fabric API 0.141.6+1.21.11, version 0.3.13+1.21.11. Modrinth page documents Fabric support and a modular optimization toggle model. | **Strong candidate for selective source audit.** Loader matches VYRO; Fabric API is one patch release behind current VYRO API. Large and invasive renderer/gameplay mixin surface; audit each optimization separately, conflicts with Sodium/Iris/Lithium/FerriteCore, and Android GPU/CPU behavior. Do not copy the whole mod or assume desktop benchmarks transfer to POCO X8. |
| [Lomka](https://github.com/Starlevka/Lomka) | Small targeted optimizations to reduce allocations and frame-time spikes in render/tick/GUI loops, resource loading and selected memory hot paths. | Canonical GitHub source and LGPL-3.0 license verified. Modrinth documents 1.21.11 as its main and most-tested version with Fabric support. The source has multiple versioned builds; exact 1.21.11 branch/tag, mappings, and Loader/API values still need pinning. Published measurements are isolated microbenchmarks, not whole-game FPS tests; OpenGL measurements used desktop GL 4.3/NVIDIA. | **Candidate — LGPL compliance and compatibility audit required.** Inspect exact 1.21.11 source branch, mixins, upstream-derived code notices, and conflicts. Avoid importing broad invasive patches before profiling on Android; no claim of POCO X8 gains. |
| [Optis](https://modrinth.com/mod/optis) | Dynamic texture residency/VRAM budgeting, asynchronous texture restoration, and texture-memory debug information; potentially relevant to shader/high-resolution resource-pack memory pressure. | Modrinth lists MIT and Fabric client support for 1.21.11, but the canonical author source repository and exact revision were not verified in this pass. | **Needs verification; not approved for source reuse.** Find canonical source, exact 1.21.11 commit, license file, GPU API assumptions, and memory-safety behavior before considering it. |

### Explicit user constraint — original VYRO interface

The user explicitly instructed: **do not copy menus/interfaces from other clients.** This applies to Vanta Client and every other client/mod researched now or later.

- Do not copy or port another client's menu design, screen layout, visual style, UI source code, assets, icons, typography, branding, or navigation structure.
- VYRO's menu, HUD presentation, visual identity, and interaction design must be original and follow the user's own VYRO design requirements.
- Third-party research may still cover non-UI algorithms, isolated technical optimizations, data formats, and independently useful feature logic, subject to license and compatibility review.
- Generic usability lessons may inform internal evaluation, but must not reproduce another client's interface.
- Reclassify Vanta Client as **non-UI architecture concepts only / no menu reuse**. No Vanta UI is approved for copying.

No code, dependencies, assets, menus, or binaries from this batch were integrated. No JAR build or POCO X8 runtime test was performed.
