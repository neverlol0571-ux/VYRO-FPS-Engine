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
