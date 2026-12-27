# VYRO Client — Function Decisions

> This document is the decision record for the user's requested feature audit. It records accepted, rejected, deferred, and repair-only items so decisions are not lost between development sessions.
>
> **Project name:** VYRO Client (formerly VYRO FPS Engine).  
> **Scope:** Minecraft Java 1.21.11, Fabric, Android / MojoLauncher.
> **Rule for categories:** Any feature that is a cheat or even resembles a cheat belongs **only** in the **Cheats** category. Do not classify cheat-like features under PvP, PvE, Survival, HUD, or Optimization. PvP/PvE describe legitimate gameplay utility, not a place for cheats.

## Category policy

- **Cheats:** all cheat-like or unfair-advantage features, including Trigger Bot, Anti-Invisibility, Hitbox Visualizer, and Reach Display. If uncertain whether a feature resembles a cheat, keep it in Cheats until explicitly decided otherwise.
- **PvP / PvE / Survival:** legitimate gameplay helpers only; never use these categories for cheat features.
- **HUD:** visual information and layout tools that are not cheat-like.
- **Optimization:** performance, resource, and compatibility features.
- **Other / QoL:** general convenience features that do not fit elsewhere.

## Decisions 1–34

| # | Feature | Decision / status | Category | Required notes |
|---:|---|---|---|---|
| 1 | FPS Counter | Keep; implemented | HUD | Minimal display: number + FPS only; green at >=50, orange 30–49, red <30; smoothed, 4 updates/sec; no background/frame or extra labels. |
| 2 | Auto Sprint | Keep; implementation exists | QoL | Retain; verify in-game behavior. |
| 3 | Trigger Bot | Keep; implemented and user-confirmed working | **Cheats** | Ported from Aoba; user confirmed it works in-game. B toggles auto-attacks only; module enable remains separate. |
| 4 | Waypoints | Keep; repair required | HUD / QoL | Current behavior does not meet expectations; investigate and fix. |
| 5 | Potion Tracker | Keep; improve | HUD | Improve readability and presentation; current display is hard to see/read. |
| 6 | Reach Display | Keep | **Cheats** | Cheat-like combat/reach information belongs exclusively in Cheats. |
| 7 | Quick Profiles | Remove in a future version | Other / QoL | User does not use it. |
| 8 | Food Status | Keep | HUD | Show hunger status in the same location as Minecraft's standard hunger indicator. |
| 9 | Attack Cooldown HUD | Keep | HUD | Retain. |
| 10 | HUD Editor | Keep; major repair required | HUD | Currently does not work and crashes the launcher. Must be fixed and tested before considered ready. |
| 11 | Death Markers | Keep; repair required | HUD / QoL | Death marker does not appear on servers after death; investigate server/client constraints and fix where possible. |
| 12 | Hitbox Visualizer | Keep | **Cheats** | Separate toggles for player and NPC hitboxes. Double-right-click a feature to open settings; settings must be mouse-operable, including draggable sliders; persist settings. |
| 13 | Entity Counter | Keep | HUD | Retain. |
| 14 | Armor Status | Keep, but replace previous version | HUD | Rebuild to match the compact reference shown during the audit: small armor icons and durability indicators. Do not merely restyle the old implementation. |
| 15 | Durability Warning | Keep | HUD / Survival | Retain. |
| 16 | Coordinates HUD | Keep | HUD | Place directly below FPS; do not overlap the FPS counter. |
| 17 | Direction HUD | Keep | HUD | Retain. |
| 18 | Target Information | Do not add a duplicate; improve existing feature | **Cheats** if it exposes cheat-like target/player information | Existing equivalent is useful but visually too large and unattractive; make it compact. Keep it in Cheats if its behavior is cheat-like. |
| 19 | Ping Display | Do not add a duplicate; improve existing feature | HUD | Existing equivalent works; improve visual design. |
| 20 | Chunk Loading Monitor | Reject | Optimization | Too complex for the value; do not spend development time on it. |
| 21 | FPS Graph | Reject | Optimization / HUD | User declined. |
| 22 | Frame Time Display | Keep | Optimization / HUD | Retain; preferred over FPS Graph. |
| 23 | RAM Monitor | Keep | Optimization / HUD | Display together with Frame Time in one compact block. |
| 24 | Microfreeze Detector | Reject | Optimization | User declined; micro-freezes are rare. |
| 25 | Performance Profiles | Keep; high-priority engineering care | Optimization | High complexity; dedicate additional implementation and testing effort. |
| 26 | Smart Render Distance | Reject | Optimization | User prefers to set a lower render distance manually rather than have it change dynamically. |
| 27 | Entity Culling | Keep; high-complexity compatibility work | Optimization | Carefully investigate supported APIs and compatibility. Do not promise FPS gains without device measurements; do not cull gameplay-relevant entities or alter world simulation. |
| 28 | Dynamic Particle Control | Reject | Optimization | User already disables particles manually. |
| 29 | Background Task Limiter | Keep; high-priority engineering care | Optimization | High complexity; dedicate additional implementation and testing effort. |
| 30 | Anti-Invisibility | Keep; planned port from Aoba | **Cheats** | Reuse Aoba's existing implementation and all required logic/dependencies rather than reimplementing from scratch. Preserve upstream attribution and comply with the applicable GPLv3 terms. Desired visual: glowing outline shifting between purple and light green. Validate compatibility with MC 1.21.11/Fabric. Can only reveal entities whose relevant data is available to the client; do not claim it can reveal entities the server does not send. |
| 31 | Low Health Warning | Keep; planned | Survival / HUD | Warn when the local player's health is low. Keep lightweight and unobtrusive. |
| 32 | Nearby Loot Indicator | Reject | Survival | User declined. |
| 33 | Hostile Mob Alert | Reject | PvE / Survival | User declined, especially because their play is on servers. |
| 34 | Auto Tool Switch | Keep; planned | Survival / QoL | Automatically choose a suitable tool for the block interaction (for example, pickaxe for stone, axe for wood). |

## Global visual requirements

- All in-game HUD/overlay elements outside the mod menu must be compact, clean, consistent, and unobtrusive. The current overall screen presentation feels crowded; this is a global requirement, not just a Potion Tracker issue.
- Main palette: black, purple, and orange. Anti-Invisibility has its separately requested purple-to-light-green animated outline.
- HUD backgrounds/panels should be transparent or visually subtle; avoid oversized panels, unnecessary labels, decorative borders, and clutter.
- Preserve the player's view; do not cover the crosshair, hotbar, or important gameplay information.
- Main menu reference: dark minimal layout, large VYRO logo on the left, vertical menu, separate FPS/memory/graphics cards on the right, purple neon accents.
- Main menu should occupy about 45% of total screen area; background alpha around 0x80 (50% opacity).
- FPS counter should remain only the number and “FPS”, without mod name or panel.

## Aoba reuse and licensing notes

- The user explicitly approved reusing Aoba's complete Trigger Bot logic; that port is already in VYRO and was confirmed working in-game by the user.
- The user also explicitly approved reusing Aoba's Anti-Invisibility implementation and all dependencies needed for it to work, rather than spending time on a new implementation.
- Before integrating Anti-Invisibility, inspect the exact upstream source, dependency graph, rendering hooks, and Minecraft/Fabric compatibility. Do not copy only a source file if it depends on Aoba framework classes.
- Preserve copyright notices and attribution, retain the exact upstream revision in third-party notices, and ensure the repository's licensing files/metadata consistently satisfy the applicable GPLv3 obligations. Do not claim the port is complete until it builds and is tested in-game.

## Development and verification rules

- Group related features into coherent implementation batches; avoid one commit per tiny feature.
- Run CI after each logical batch and inspect the result.
- CI success proves build/test success only; it does not prove correct behavior or performance on the target phone.
- Do not claim FPS improvements without repeatable on-device measurements.
- Do not deliver intermediate JARs unless the user explicitly asks.
- Do not mark a feature complete until the relevant checks are done. The user must be able to test the final build in MojoLauncher.
- Feature decisions through #128 and subsequent clarifications are recorded below; do not invent decisions for future items.

## Audit history

- Decisions 1–29 were collected in the feature audit conversation.
- Decisions 30–34 were confirmed by the user on 2026-12-25.
- This document is a decision log, not a statement that every accepted feature is already implemented.

## Decision 35 — VYRO Name Tag

| # | Feature | Decision / status | Category | Required notes |
|---:|---|---|---|---|
| 35 | VYRO Name Tag | User proposed; accepted for the feature list | Other / QoL (not a cheat by itself) | Show the four-letter `VYRO` prefix before another player's name only when the presence of the VYRO mod on that player's client is positively confirmed. Do not infer installation from the nickname or appearance. Requires a supported client-to-client/server-mediated handshake or another legitimate, compatible signal; if the server does not permit such exchange, show no tag. Keep the indicator visually subtle. CPU/RAM expected to be very low; implementation complexity medium due to networking/compatibility. |

## Decision 36 — World Info HUD

| # | Feature | Decision / status | Category | Required notes |
|---:|---|---|---|---|
| 36 | World Info HUD | Rejected | Survival / HUD | User does not consider a display for Minecraft time, weather, world day, or time until sunrise/sunset useful enough. Do not add. |


## Decision 37 — Chunk Update Prioritizer

| # | Feature | Decision / status | Category | Required notes |
|---:|---|---|---|---|
| 37 | Chunk Update Prioritizer | Rejected | Optimization | User declined because implementation would be too complex. Do not add. |

## Decision 38 — Keystrokes HUD

| # | Feature | Decision / status | Category | Required notes |
|---:|---|---|---|---|
| 38 | Keystrokes HUD | Accepted with a low-visibility placement/presentation requirement | HUD | Place it in a screen area where it is barely noticeable during ordinary play, without covering important gameplay. It must remain easy to see when the player deliberately looks at it. Use restrained contrast at rest and clear active-key feedback; keep it compact and configurable. |


## Decision 39 — Zoom

| # | Feature | Decision / status | Category | Required notes |
|---:|---|---|---|---|
| 39 | Zoom | Accepted | Other / QoL | Hold the **Z** key to zoom in; zoom is active only while Z is held and returns to normal when released. Keep the implementation lightweight and avoid unnecessary background processing. |

## Decision 40 — Crosshair Customizer

| # | Feature | Decision / status | Category | Required notes |
|---:|---|---|---|---|
| 40 | Crosshair Customizer | Rejected | HUD | User declined. Do not add custom crosshair shape, size, color, or opacity controls. |

## Decision 41 — Inventory Status HUD

| # | Feature | Decision / status | Category | Required notes |
|---:|---|---|---|---|
| 41 | Inventory Status HUD | Rejected | HUD / Survival | User declined. Do not add a separate overlay summarizing inventory contents or counts of selected items. |



## Decision 42 — Totem Counter

| # | Feature | Decision / status | Category | Required notes |
|---:|---|---|---|---|
| 42 | Totem Counter | Rejected | Survival | User declined. Do not add a HUD counter for totems in the inventory or offhand. |

## Decision 43 — Item Cooldown HUD

| # | Feature | Decision / status | Category | Required notes |
|---:|---|---|---|---|
| 43 | Item Cooldown HUD | Rejected | HUD | User declined. Do not add a separate display for item cooldown timers. |

## Decision 44 — Auto Reconnect

| # | Feature | Decision / status | Category | Required notes |
|---:|---|---|---|---|
| 44 | Auto Reconnect | Rejected | Other / QoL | User declined. Do not add automatic server reconnection after disconnects. |

## Decision 45 — Chat Timestamps

| # | Feature | Decision / status | Category | Required notes |
|---:|---|---|---|---|
| 45 | Chat Timestamps | Accepted | Other / QoL | Add timestamps to messages in the Minecraft chat. Provide a setting to enable/disable timestamps and configure the time format. Keep the implementation lightweight. |

- Decisions 42–45 were confirmed by the user on 2026-12-25.


## Decision 46 — Block Reach Indicator

| # | Feature | Decision / status | Category | Required notes |
|---:|---|---|---|---|
| 46 | Block Reach Indicator | Rejected | HUD | User declined. Do not add a separate distance indicator for the targeted block. |

## Decision 47 — Inventory Lock

| # | Feature | Decision / status | Category | Required notes |
|---:|---|---|---|---|
| 47 | Inventory Lock | Accepted | Survival / QoL | Allow the user to lock selected inventory slots. A locked slot must prevent its item from being dropped, including when the slot is in the hotbar (especially to protect a sword from accidental dropping). Apply the protection to the relevant drop actions; ensure the lock is clear and controllable by the user. |

## Decision 48 — Screenshot Manager

| # | Feature | Decision / status | Category | Required notes |
|---:|---|---|---|---|
| 48 | Screenshot Manager | Rejected | Other / QoL | User declined. Do not add a separate in-client screenshot gallery/manager. |

## Decision 49 — Item Durability Percentage

| # | Feature | Decision / status | Category | Required notes |
|---:|---|---|---|---|
| 49 | Item Durability Percentage | Accepted | HUD / Survival | Show the exact durability percentage for an item when the player hovers over it in the inventory. Keep it lightweight and readable. |

- Decisions 46–49 were confirmed by the user on 2026-12-25.


## Decision 50 — Totem Pop Counter

| # | Feature | Decision / status | Category | Required notes |
|---:|---|---|---|---|
| 50 | Totem Pop Counter | Rejected | Cheats | User declined. Do not add a counter for other players' totem activations. |

## Decision 51 — Container Preview

| # | Feature | Decision / status | Category | Required notes |
|---:|---|---|---|---|
| 51 | Container Preview | Accepted; prefer reuse of an existing compatible mod | Other / QoL | Show the contents of supported containers (including shulker boxes) on hover. Before implementing from scratch, research existing mods that fully match the required behavior and support Minecraft Java 1.21.11 with Fabric. Prefer a lawful source-code integration or dependency reuse only when the license, attribution, dependencies, and compatibility permit it. Do not blindly copy code or violate licenses. If no suitable compatible implementation exists, report the gap before choosing a custom implementation. |

## Decision 52 — Better Tooltips

| # | Feature | Decision / status | Category | Required notes |
|---:|---|---|---|---|
| 52 | Better Tooltips | Accepted; prefer reuse of an existing compatible mod | HUD / QoL | Improve item tooltips with relevant details such as enchantments, attributes, and durability. Research existing mods that fully match and support Minecraft Java 1.21.11 with Fabric; prefer lawful reuse/integration when license and dependencies allow. All user-facing informational features and item-related information displays in VYRO Client must be written or translated into Russian, including labels, descriptions, tooltips, settings, and relevant HUD text. Do not blindly copy code or violate licenses; report compatibility or licensing gaps before implementation. |

## Decision 53 — Chat Filter

| # | Feature | Decision / status | Category | Required notes |
|---:|---|---|---|---|
| 53 | Chat Filter | Rejected | Other / QoL | User declined. Do not add custom word/rule filtering or spam/repeated-message hiding as a separate feature. |

- Decisions 50–53 were confirmed by the user on 2026-12-25.
- General reuse rule requested by the user: for future accepted features, first research whether an existing mod fully satisfies the requested behavior and target environment. Prefer compatible, license-compliant reuse/integration over reimplementing from scratch. Verify source license, required attribution, dependencies, Minecraft/Fabric version compatibility, and maintenance/build implications. If no suitable implementation exists, explain the missing pieces before proposing custom development.
- Russian localization rule: user-facing informational features and item-information displays must use Russian text; translate or rewrite imported UI text into Russian.


## Decision 54 — Shulker Name Display

| # | Feature | Decision / status | Category | Required notes |
|---:|---|---|---|---|
| 54 | Shulker Name Display | Rejected as a duplicate | Other / QoL | User says an accepted Container Preview feature already covers showing shulker contents. Do not add a separate duplicate feature. |

## Decision 55 — Enchantment Descriptions

| # | Feature | Decision / status | Category | Required notes |
|---:|---|---|---|---|
| 55 | Enchantment Descriptions | Rejected | HUD / QoL | User already runs Minecraft in Russian and does not want a separate enchantment-description feature. Do not add it as a separate feature. |

## Decision 56 — Food Effects Display

| # | Feature | Decision / status | Category | Required notes |
|---:|---|---|---|---|
| 56 | Food Effects Display | Accepted; reuse an existing compatible mod if suitable | Survival | Display food-related information such as nutrition, saturation, and applicable effects. Research an existing implementation for Minecraft Java 1.21.11/Fabric before custom development. Integrate the capability into VYRO Client as an individually enableable/disableable VYRO feature, not as a separately presented mod or separate launcher entry. Check updates and imported artifacts with an appropriate quick malware/security scan before inclusion; do not describe a quick scan as a guarantee of safety. Preserve source structure, logic, and functionality when reusing code; do not change behavior as part of localization. |

## Decision 57 — Coordinates Copy

| # | Feature | Decision / status | Category | Required notes |
|---:|---|---|---|---|
| 57 | Coordinates Copy | Accepted | QoL | Allow copying the player's current coordinates to the clipboard using a configurable keybind. Do not assign a default key; the user must choose and bind the key themselves in controls/settings. |

## Updated reuse, integration, and localization policy

- For every accepted feature, first research existing mods that fully or substantially match the requested behavior and target Minecraft/Fabric version. Prefer reuse/integration over writing a duplicate implementation.
- Imported functionality must be exposed as a feature inside VYRO Client, with its own enable/disable control where applicable; it must not appear as a separate installed mod in the user's normal mod workflow.
- Before importing, inspect the source and verify the license permits the intended reuse, preserve required attribution/notices, inspect dependencies, and check Minecraft/Fabric compatibility. Do not copy code in violation of its license.
- When a suitable upstream implementation is not in Russian, translate only user-facing text/resources into Russian. Preserve the upstream structure, logic, and functionality; localization must not change behavior or redesign the feature.
- Perform an appropriate quick security/malware check on imported mod files and updates before integration. A quick check is a screening step, not a guarantee that a file is safe.
- Decisions 54–57 were confirmed by the user on 2026-12-25.
- Decisions 58–61 were confirmed by the user on 2026-12-25.


## Decision 58 — Effect Expiration Warning

| # | Feature | Decision / status | Category | Required notes |
|---:|---|---|---|---|
| 58 | Effect Expiration Warning | Accepted; changed from a general effect-status display | HUD | Do not add a permanent potion/effect list or a continuously visible timer. When an active status effect is about to expire, show its Russian name above the hotbar and a short countdown: 5, 4, 3, 2, 1. When it expires, show a concise message that the effect has ended, then clear the notice. Handle multiple effects without overlapping or flooding the HUD; keep the display compact and lightweight. |

## Decision 59 — Compass and Waypoint Navigation

| # | Feature | Decision / status | Category | Required notes |
|---:|---|---|---|---|
| 59 | Compass and Waypoint Navigation | Accepted; expanded scope | HUD / QoL | The compass must show cardinal directions and the bearing/direction toward death markers and user-created coordinate waypoints. Show distance to the currently selected target in blocks. Support creating/editing markers by entering X/Y/Z coordinates, selecting a target, and automatically recording death locations where the game/client makes that information available. Keep the HUD compact and allow toggling/configuration. Do not assume a server will provide death-location data if it is unavailable to the client. |

### Preliminary upstream research for Decision 59

- **Waylite** advertises Fabric support for Minecraft 1.21.9–1.21.11, coordinate waypoints, a compass display mode, distance display, and optional automatic death waypoints. Its listed license is ARR (All Rights Reserved), so do not copy, modify, or integrate its code/assets without explicit permission or another clearly applicable authorization. It is a strong functional reference, not an approved code source. Source: https://modrinth.com/mod/waylite
- **WayPointMod** advertises Fabric 1.21.11 support, a compass-style waypoint locator, editable coordinate waypoints, and automatic death points. Its listed license is CC-BY-NC-ND-4.0; the NoDerivatives condition makes it unsuitable for adapting its code into VYRO. Treat it as a feature reference only unless licensing terms are authoritatively clarified. Source: https://modrinth.com/mod/waypointmod
- **WayFinder+** advertises Fabric 1.21.11 support, coordinate waypoints, on-screen direction indicators, and name/distance labels, but its listed license is ARR. Do not reuse its implementation without permission. Source: https://modrinth.com/mod/wayfinderr
- Before choosing any upstream implementation, inspect its exact source repository, license text, dependencies, and target-version build. No external mod has been imported or approved for code reuse by this research alone.

## Decision 60 — Block Counter

| # | Feature | Decision / status | Category | Required notes |
|---:|---|---|---|---|
| 60 | Block Counter | Accepted | HUD / Survival | Show the count of the user-selected block type currently available in the player's inventory. Keep it compact, update reliably as inventory changes, and provide a way to select/change the tracked block and toggle the feature. Do not add a broad inventory-summary overlay. |

## Decision 61 — Quick Screenshot

| # | Feature | Decision / status | Category | Required notes |
|---:|---|---|---|---|
| 61 | Quick Screenshot | Rejected | Other / QoL | User declined. Do not add a separate quick-screenshot feature or keybind as part of this audit. |

- Decisions 58–61 were confirmed by the user on 2026-12-25.


## Decision 59 — Add-on selection and integration architecture (user clarification, 2026-12-25)

The user selected **Waylite** and **WayFinder+** as the preferred upstream candidates to investigate for the navigation/waypoint capability. The user's preferred architecture is to keep each upstream mod as a separate, unmodified optional add-on rather than merge or rewrite its source code. VYRO should present an integration/control layer so the user can manage the optional capability as part of the VYRO feature experience, with clear source/author attribution and links.

**Mandatory legal gate**
- Both Modrinth project pages currently identify the selected projects as **ARR (All Rights Reserved)**: Waylite and WayFinder+. A source link or attribution alone does not grant redistribution, bundling, mirroring, or sublicensing rights.
- Do not package, redistribute, mirror, or automatically download either JAR as part of VYRO unless the author gives explicit permission or the applicable license/terms are changed to clearly permit that exact distribution method.
- If permission is not obtained, VYRO may link users to the authors' official project pages and document them as optional external dependencies; do not include their files in VYRO.
- Preserve each upstream mod unmodified if permission is obtained. Keep author, project URL, exact version, license/permission evidence, and required notices in a third-party attribution record.

**Runtime/technical gate**
- The user wants optional modules to be switchable without leaving a Minecraft world/server. Treat this as a desired UX, not a confirmed capability. Fabric Loader does not provide a general safe mod unload/reload lifecycle; mods can register global state, mixins, registries, event handlers, and inter-mod references that cannot reliably be undone. Do not promise arbitrary third-party mod hot-unloading.
- Investigate whether each selected mod has a supported in-game enable/disable setting that safely disables its own behavior. If so, expose/control that supported toggle through VYRO only if there is a stable documented integration API and permission to do so. Otherwise, mark it as requiring restart or offer a VYRO-owned enable/disable switch only for independently implemented VYRO code.
- Do not inject into, patch, modify, or reverse-engineer the selected add-on code to force runtime toggling. The user explicitly prefers the upstream add-ons to remain unmodified.
- If the authors object or permission is withdrawn, remove any unauthorized bundled copy promptly; do not treat possible takedown as a substitute for obtaining permission beforehand.

**Research references**
- Waylite: https://modrinth.com/mod/waylite — Modrinth currently lists Fabric client-side support for Minecraft 1.21.9–1.21.11 and ARR.
- WayFinder+: https://modrinth.com/mod/wayfinderr — Modrinth currently lists Fabric client-side support for Minecraft 1.21.11 and ARR.
- Fabric Loader discussion of runtime mod unloading: https://github.com/FabricMC/fabric-loader/issues/855 — describes the lifecycle/state cleanup difficulties; this is a technical discussion, not a supported API guarantee.

This clarification does not authorize bundling either mod until the legal and technical gates above are satisfied.


## Decision 59 — Unified VYRO waypoint/compass module (latest user clarification, 2026-12-25)

The user's preferred technical result is now **one unified VYRO mod/module**, not two separately presented add-on mods. The user wants to combine the existing implementations of Waylite and WayFinder+ into one integrated codebase, preserve their useful functionality, resolve overlap/conflicts between them, and expose the result as one VYRO feature. The user does not want a from-scratch reimplementation if the existing implementations can be lawfully reused.

**Required functionality to reconcile**
- Compass/directional indicator.
- User-created coordinate waypoints.
- Death-location markers where available to the client.
- Direction/bearing and distance in blocks to the selected marker.
- Avoid duplicate compass/marker renderers and conflicting keybinds/settings.
- Keep the final VYRO user experience as one feature/module, with coherent settings and Russian user-facing text.

**Mandatory source-rights condition**
- The current project listings identify Waylite and WayFinder+ as ARR (All Rights Reserved). Merging their code, renaming it, or packaging it as one VYRO mod does not transfer copyright or grant permission.
- Do not copy, merge, adapt, distribute, or publish either project's source/binaries unless explicit written permission from the relevant rights holders is obtained or the applicable license is changed to permit the intended use.
- If permission is obtained, preserve the original notices/attribution and record the exact upstream revisions, scope of permission, and any conditions in the repository's third-party notices.
- If permission cannot be obtained, the lawful options are to request a suitable license from the authors, use only a documented API under its terms, or build an independently implemented equivalent without copying protected source. Do not present an unauthorized merge as VYRO-owned code.

**Engineering conditions if permission is obtained**
- Inspect both full source trees, dependency graphs, mixins, registries, event handlers, keybinds, rendering layers, settings, and supported MC/Fabric versions before merging.
- Make a compatibility plan first; then integrate in coherent batches and run CI.
- Do not claim that the two implementations are conflict-free until source-level review, build/tests, and in-game verification are complete.
- The intended deliverable is one VYRO module/feature, not two separately exposed add-ons.


## Decision 59 — Binary-only bundled backends and mutually exclusive selection (latest user clarification, 2026-12-25)

The user reports that **both Waylite and WayFinder+ authors have agreed** to the proposed arrangement: VYRO may include/use their original mod JARs as part of the VYRO distribution, while VYRO presents a single navigation feature and ensures that only one of the two implementations is active at a time. The authors do not wish to provide their source code. The user therefore chooses a **binary-only integration**; do not request, decompile, copy, merge, or rewrite their private source code.

**Intended user experience**
- Present one VYRO navigation/waypoint feature in the VYRO interface.
- Offer a backend choice: Waylite, WayFinder+, or Off.
- Enforce mutual exclusion: never initialize/run both waypoint implementations simultaneously.
- Keep the selected upstream JAR unmodified. Preserve the original project name, author attribution, official project link, version, license text/notices, and any additional conditions supplied by each author.
- Reconcile overlapping user-facing controls/settings at the VYRO integration layer only where supported; do not patch either upstream JAR.
- The user wants the active choice to behave as a VYRO feature rather than requiring them to manage two mods manually.

**Permission and provenance requirements**
- The user reports receiving affirmative replies from both authors, including an explicit “I'm giving permission” from the Waylite author and a follow-up “yes, I agree” from the WayFinder+ author after clarification.
- Preserve the exact permission messages and, before release, confirm that each author's permission covers redistribution of the original unmodified JAR inside the VYRO package, the intended packaging method, and the target distribution channels. Record any limits, expiry, attribution, or revocation conditions. A general statement of agreement must not be stretched beyond its actual scope.
- The public project listings currently identify both projects as ARR. Written permission from the relevant rights holders is therefore essential; retain the messages as evidence and follow any conditions exactly.
- Do not claim VYRO owns the upstream implementations. Attribute each implementation to its original author and identify its version/license/permission basis.

**Technical constraints**
- Fabric normally discovers mods from its configured mod locations at startup; simply placing a JAR inside another JAR does not automatically make it a loadable nested mod. Investigate supported packaging/loading options and dependencies before choosing the distribution layout.
- Do not promise safe arbitrary runtime mod unloading. If a backend is loaded by Fabric at startup, switching backends may require a client restart unless that backend exposes a supported safe in-game disable mechanism.
- Prefer a VYRO selector that chooses exactly one backend before initialization. If switching in-world is not technically supported, explain this clearly and apply the new selection on the next client restart rather than attempting unsafe hot-unloading.
- Validate dependencies, mixins, registries, keybinds, rendering hooks, Minecraft 1.21.11/Fabric compatibility, and client/server behavior. Run build checks and in-game tests before marking integration complete.
- Do not decompile or reverse-engineer the binary to recreate private source. Use only supported integration points and the authors' expressly permitted original binaries.

This latest binary-only, mutually exclusive backend plan supersedes the earlier preference to merge both source implementations into one codebase. The desired VYRO-facing experience remains one navigation feature, but the upstream JARs remain separate, unmodified implementations under the VYRO integration layer.


## Decision 59 — Keep the two author-approved candidates while researching open-source alternatives (user clarification, 2026-12-25)

The user clarified that **Waylite and WayFinder+ should both remain on the candidate list**; do not discard either project or treat the open-source search as an immediate replacement decision. The user also wants VYRO to investigate open-source implementations and find the strongest overall option for the unified waypoint/compass feature.

**Research and selection requirements**
- Keep Waylite and WayFinder+ as fallback/reference candidates under the previously recorded author-permission and binary-only integration conditions.
- In parallel, search for genuinely open-source projects whose licenses permit the exact intended use in VYRO. Prefer a compatible, maintained Fabric implementation for Minecraft Java 1.21.11.
- Evaluate candidates by functional coverage (coordinate waypoints, compass/direction, distance, death markers), source availability, license compatibility, dependencies, maintenance/activity, performance, stability, and integration effort.
- Do not choose a project merely because it is labeled “open source”; inspect the actual license and its conditions, including attribution, copyleft, non-commercial, and no-derivatives restrictions.
- Prefer the best technically and legally suitable candidate, not necessarily the first one found. Present a concise comparison and explain any missing functionality before selecting an implementation.
- Do not import, copy, bundle, or adapt any candidate until its source, exact license, dependencies, and Minecraft/Fabric 1.21.11 compatibility have been checked.
- The intended result remains one coherent VYRO-facing waypoint/compass feature. If an open-source candidate is selected, preserve required notices and integrate it lawfully. If none meets the requirements, retain Waylite and WayFinder+ as possible author-permitted binary backends or consider an independent implementation.

This clarification supplements the binary-only Waylite/WayFinder+ plan; it does not revoke the user's reported permissions or authorize any additional reuse.


## Decision 59 — Full minimap, coordinate-entry navigation, death markers, and cardinal compass (user clarification, 2026-12-25)

The user clarified the exact required scope of the unified VYRO navigation feature. A waypoint list or compass-only overlay is insufficient: the feature must include a visible minimap and practical turn-by-turn-style navigation toward entered coordinates.

**Required functionality**
- **Minimap:** continuously visible, configurable corner placement, size, shape, zoom, and opacity; show the player's position/orientation and the selected waypoint. Keep rendering lightweight and allow the minimap to be disabled independently.
- **Manual XYZ entry:** provide fields for X, Y, and Z coordinates, plus a waypoint name; create a visible marker at those coordinates. Allow editing, selecting, hiding, and deleting waypoints.
- **Navigation to target:** display a clear direction/arrow or locator toward the selected waypoint, including when it is outside the visible terrain/minimap area; show remaining distance in blocks, preferably with vertical difference/height information too. Indicate when the player reaches the destination.
- **Automatic death waypoint:** record the local player's death location when the client has reliable access to it; show it on the minimap and in-world navigation, with distance and direction. Retain prior death markers subject to user-configurable history/cleanup.
- **Cardinal compass:** show all four cardinal directions (N/E/S/W, with Russian labels С/В/Ю/З where localized), the player's current facing direction, and the bearing toward the selected waypoint where supported.
- **Russian localization:** all VYRO-facing settings, labels, and notices must be in Russian.
- **Target environment:** Minecraft Java 1.21.11, Fabric, client-side, Android/MojoLauncher. Prioritize low CPU/RAM/GPU overhead and avoid cluttering the crosshair/hotbar.

**Candidate research note (not yet selected or approved for integration)**
- Velorise Simple Map is a promising open-source candidate: its repository describes a minimap and fullscreen map, Go-To Coordinates accepting X/Z or X/Y/Z, HUD waypoint modes, and Minecraft 1.21.11 Fabric target; repository identifies MIT licensing. Its exact source, dependencies, performance, death-marker behavior, and compass details still require review.
- Diorama is another promising open-source candidate: its repository describes Fabric support through Minecraft 1.21.11, minimap/fullscreen map, world/in-world waypoints, death-location marker, waypoint distances, and MIT licensing. Confirm whether its UI supports direct manual XYZ entry and the required four-direction compass; inspect exact version sources and performance before selection.
- Do not select either candidate based on feature descriptions alone. Verify the exact 1.21.11 branch/build, LICENSE text, source provenance, dependencies, compatibility, security, and actual behavior before integration. Keep Waylite and WayFinder+ as previously agreed fallback/reference candidates under their existing permission conditions.
- The desired final VYRO experience is one coherent navigation feature, not several competing minimaps or waypoint systems. Reuse an upstream implementation only within its license terms and preserve attribution/notices; do not merge incompatible implementations blindly.


## Decision 59 — Select Velorise Simple Map as the chosen minimap/navigation upstream candidate (user decision, 2026-12-25)

The user selected **option 2: Velorise Simple Map** as the preferred upstream project for the VYRO navigation/minimap feature. This selection supersedes the earlier preliminary preference for Diorama. Diorama remains only an unselected research alternative; Waylite and WayFinder+ remain fallback/reference candidates under the previously recorded author-permission conditions.

**Selected upstream project**
- Project: Velorise Simple Map.
- Source repository: https://github.com/velorise2206/Simple-Map (verify canonical repository URL, exact default branch, tags/releases, and current source state before implementation).
- The project was identified in preliminary research as advertising Fabric support for Minecraft 1.21.11 and an MIT license. These claims must be confirmed against the exact repository revision and LICENSE file before code is imported.
- Do not claim the mod has already been downloaded, integrated, tested, or committed as source. This decision records the user's selection of the project, not completion of technical/legal validation.

**Plan for turning it into one VYRO Client feature**
1. Inspect the complete upstream repository, exact 1.21.11-compatible revision, LICENSE, copyright notices, dependencies, assets, mixins, entrypoints, keybinds, config handling, and build scripts.
2. Confirm MIT conditions and preserve copyright/license notices and attribution. Record the exact upstream commit/tag and imported files in a third-party notices/attribution document.
3. Build and test the upstream project independently against Minecraft Java 1.21.11 and the target Fabric Loader/API before integration.
4. Map its existing features to VYRO requirements: minimap, fullscreen map if available, direct XYZ entry, named waypoint markers, visible in-world direction/locator, distance in blocks, death-location marker, and cardinal compass labels (С/В/Ю/З).
5. Reuse the upstream implementation as an internal VYRO capability rather than presenting it as a separate user-managed mod. Keep its useful logic and behavior intact; localize user-facing strings into Russian without changing behavior.
6. Integrate through a maintainable internal module/adapter or source integration permitted by the license. Avoid blindly copying incompatible files or duplicating minimap renderers, keybinds, settings, or event handlers.
7. Add one VYRO settings/control surface for enabling/disabling the feature and configuring minimap placement, size, zoom, opacity, waypoint selection, and navigation display where upstream supports them.
8. Resolve any missing required functionality only after the upstream audit. Prefer small VYRO-owned extensions around stable integration points; do not claim upstream supports a feature until verified.
9. Validate performance and compatibility on the actual target setup (Minecraft 1.21.11, Fabric, Android/MojoLauncher). Run build/tests/CI and then in-game tests; measure CPU/RAM/frame-time impact instead of promising FPS gains.
10. Keep provenance clear: identify upstream authors/project and MIT license; VYRO's integration layer must not claim ownership of upstream code.

**Required end-state**
- One coherent VYRO-facing minimap/navigation feature.
- User can enter X/Y/Z and navigate to a visible waypoint with remaining distance in blocks.
- Automatic death waypoint when death coordinates are available to the client.
- Compass with all four cardinal directions, localized as С/В/Ю/З.
- Compact, configurable HUD that does not obscure crosshair or hotbar.
- No separate duplicate minimap/waypoint mods exposed in the user's normal VYRO workflow.

**Research gate**
- The user also asked to continue finding new useful client features. Continue the feature audit in coherent batches, avoid repeating already accepted/rejected items #1–61, and immediately append each new batch's decisions to this document after the user responds.


## Upstream selection correction — Velorise Simple Map source and release verification (2026-12-25)

The canonical public repository URL is **https://github.com/velorise2206/Simple-Map** (not the provisional URL previously written in the selection note). The repository currently documents shared sources and a dedicated `1.21.11/fabric/` target, with Java 21 for the 1.21.11 edition, and identifies the project as MIT licensed. Its README documents minimap/fullscreen map, Go-To Coordinates accepting X/Z or X/Y/Z, HUD waypoint modes (Locator Bar / In-World), waypoint manager, and death markers. The Modrinth 1.21.11 Fabric release listing currently shows version 2.3.0. Treat these as upstream claims pending local source/build review; do not assume the compass's four Russian cardinal labels are already implemented exactly as VYRO requires.

Research sources:
- Repository and README: https://github.com/velorise2206/Simple-Map
- 1.21.11 Fabric release: https://modrinth.com/plugin/velorise-simple-map/version/vkfY5P61

The user selected this project as the upstream basis. This is a source-selection decision only: no upstream source has yet been copied into VYRO, no JAR has been committed, and no integration/build/device test is claimed.


## Decision 62 — Inventory Sorting (accepted; reuse an open-source implementation, 2026-12-25)

The user accepted Inventory Sorting and explicitly asked VYRO to find and use an existing implementation with publicly available source code rather than writing the feature from scratch.

**Preferred upstream candidate**
- Project: Inventory Sorting by Kyrptonaught.
- Modrinth release: https://modrinth.com/mod/inventory-sorting/version/2.1.2%2Bfabric-1.21.11
- Version: 2.1.2 for Fabric 1.21.11.
- License listing: MIT.
- The release listing describes support for Minecraft 1.21.11 and Fabric, with Fabric API and Cloth Config API required; Mod Menu is optional.
- Before importing, locate and inspect the canonical source repository and exact tag/commit, read its LICENSE and notices, inspect dependencies and code, and verify that the source matches this exact release. Preserve MIT copyright/license notices and upstream attribution.
- Integrate the sorting capability as a VYRO Client feature with Russian UI and an individual VYRO enable/disable control where technically supported; do not expose a separately managed add-on in the normal VYRO workflow.
- Audit actual behavior and avoid unintended movement of protected/locked slots, equipped items, or items under cursor. Check interaction with existing Inventory Lock (#47) and Auto Tool Switch (#34); do not silently override their behavior.
- Do not claim source integration, build success, or in-game testing until those steps have actually happened.

**Research reference**
- Modrinth 1.21.11 Fabric release and MIT listing: https://modrinth.com/mod/inventory-sorting/version/2.1.2%2Bfabric-1.21.11

## Decision 63 — Advanced Mouse Tweaks (accepted; reuse an open-source implementation, 2026-12-25)

The user accepted Advanced Mouse Tweaks and explicitly asked VYRO to find and use an existing implementation with publicly available source code rather than writing the feature from scratch.

**Selected upstream candidate**
- Project: Mouse Tweaks by YaLTeR and contributors.
- Source project: https://github.com/YaLTeR/MouseTweaks
- Modrinth 1.21.11 Fabric release: https://modrinth.com/mod/mouse-tweaks/version/i1duwnJl
- Version: 2.30 for Fabric / Minecraft 1.21.11.
- License listing: BSD-3-Clause.
- The upstream description documents improved right-click dragging, two left-click dragging modes, and quick item movement using the scroll wheel. A sources JAR is listed for this exact release.
- Before importing, inspect the canonical repository, exact source revision corresponding to 2.30, BSD-3-Clause LICENSE and notices, dependencies, mixins, and behavior. Preserve copyright/license notices and attribution.
- Integrate as a VYRO Client feature with Russian-facing settings/text and a VYRO enable/disable control where technically supported; do not expose a separately managed add-on in the normal VYRO workflow.
- Test interactions with containers, cursor-held stacks, touch/mobile input, Inventory Sorting (#62), Inventory Lock (#47), and server-side inventory rules. Ensure no item duplication/loss or unintended transfers; do not claim server bypasses.
- Do not claim source integration, build success, or in-game testing until those steps have actually happened.

**Research reference**
- Modrinth exact 1.21.11 Fabric release, BSD-3-Clause, and sources JAR listing: https://modrinth.com/mod/mouse-tweaks/version/i1duwnJl
- Canonical source repository: https://github.com/YaLTeR/MouseTweaks

## Audit count update

Decisions #62 and #63 are accepted. The running accepted-feature count is now **41** (previously 39); **39 additional accepted features** are needed to reach the user's target of 80. These are accepted feature decisions, not claims that the implementations are already integrated or tested.


## Decision 64 — Chat Heads (rejected, 2026-12-25)

The user rejected Chat Heads. Do not add player-head/avatar icons beside Minecraft chat messages as a separate VYRO feature.

## Decision 65 — Paginated Advancements (rejected, 2026-12-25)

The user rejected Paginated Advancements. Do not add a separate paginated/expanded advancements-screen feature based on this proposal.


## Decision 66 — Item Pickup Log (rejected, 2026-12-25)

The user rejected Item Pickup Log. Do not add a separate HUD notification/history feature for recently collected items.

## Decision 67 — Chat Search (accepted, 2026-12-25)

The user accepted Chat Search (the user's “СЫКСЕВЕН” refers to the second proposal, #67). Add search across the Minecraft chat history so the player can find messages by player name, word, or phrase.

**Implementation requirements**
- Search only messages available in the local client's chat history; do not imply access to messages that were never received or retained.
- Provide a clear search interface and readable matching results, with navigation to the relevant message/context where feasible.
- Keep the feature lightweight; avoid expensive repeated scans on every keystroke. Bound or reuse the locally retained history.
- All VYRO-facing labels, settings, and messages must be in Russian.
- Research a compatible Minecraft Java 1.21.11 / Fabric implementation before custom development. The previously mentioned EMUtils candidate is unverified and must not be imported until its exact source, release, license, dependencies, and feature coverage are confirmed.
- Do not claim implementation, build success, or in-game testing until actually completed.

## Decision 68 — Item Visual Customizer (accepted, 2026-12-25)

The user accepted Item Visual Customizer. Add per-item visual customization for how held items and inventory item renders are displayed.

**Required scope**
- Allow adjustment of item display size.
- Allow adjustment of horizontal (X) and vertical (Y) position.
- Support individual settings for different items where technically feasible.
- Clearly distinguish first-person held-item rendering from inventory-slot rendering; expose only controls that can be implemented consistently and safely in the target environment.
- Keep settings configurable and resettable; avoid changing item behavior, hitboxes, server state, or gameplay mechanics.
- Target Minecraft Java 1.21.11, Fabric, Android / MojoLauncher. Check touch/mobile usability and performance.
- All VYRO-facing settings and text must be in Russian.
- Research an exact compatible implementation before reuse. The previously mentioned ItemViz candidate is unverified: inspect its canonical source, exact 1.21.11 release, license, dependencies, mixins, and behavior before importing. Preserve all required attribution and notices.
- Do not claim implementation, build success, or in-game testing until actually completed.

## Audit count update

Decision #66 was rejected; decisions #67 and #68 are accepted. The running accepted-feature count is now **43**; **37 additional accepted features** are needed to reach the user's target of 80. These are accepted feature decisions, not claims that the implementations are already integrated or tested.


## Decision 69 — Enhanced Subtitles (rejected, 2026-12-25)

The user rejected Enhanced Subtitles. Do not add a separate customizable sound-subtitle panel with sound icons, categories, or configurable placement/appearance.

## Decision 70 — Durability Numbers (accepted, 2026-12-25)

The user accepted Durability Numbers. Show an item's current durability numerically directly on its inventory and/or hotbar icon, so the value can be read without hovering over the item.

**Implementation requirements**
- Display the remaining durability as a clear numeric value on the item icon; choose a compact presentation that remains readable on the target mobile screen.
- Keep the overlay unobtrusive and avoid obscuring the item texture or other important slot information.
- Apply only to damageable items; handle undamaged and non-damageable items cleanly without misleading values.
- Keep rendering lightweight and avoid unnecessary per-frame work.
- Preserve the distinct scope of #49: #49 shows the exact durability percentage on hover, while #70 places a numeric durability indicator directly on the inventory/hotbar icon. Coordinate the two features so they complement rather than duplicate or conflict.
- All VYRO-facing labels/settings must be in Russian.
- The previously researched Show Durability candidate is preliminary only. Before reuse, verify its exact 1.21.11 Fabric source/release, license text, dependencies, rendering behavior, and compatibility. Preserve required notices and attribution.
- Do not claim implementation, build success, or in-game testing until actually completed.

## Decision 71 — Vanilla HUD Customizer (rejected, 2026-12-25)

The user rejected Vanilla HUD Customizer. Do not add a separate feature for moving, resizing, or hiding vanilla boss bars, scoreboards, action bars, or tab-list elements. Do not introduce a competing HUD editor alongside the existing HUD Editor (#10).

## Audit count update

Decision #69 was rejected, decision #70 was accepted, and decision #71 was rejected. The running accepted-feature count is now **44**; **36 additional accepted features** are needed to reach the user's target of 80. These are accepted feature decisions, not claims that the implementations are already integrated or tested.


## Decision 72 — Horse Statistics (rejected, 2026-12-25)

The user rejected Horse Statistics. Do not add a separate feature that displays horse or other rideable-animal statistics such as movement speed, jump strength, or health.

## Decision 73 — Player Message Highlighter (rejected, 2026-12-25)

The user rejected Player Message Highlighter. Do not add a separate feature for assigning colors to selected players' chat messages.

## Decision 74 — Sign Preview (rejected, 2026-12-25)

The user rejected Sign Preview. Do not add a separate preview feature for sign contents or framed maps.

## Audit count update

Decisions #72, #73, and #74 were all rejected. The running accepted-feature count remains **44**; **36 additional accepted features** are needed to reach the user's target of 80. These are accepted feature decisions, not claims that the implementations are already integrated or tested.


## Decision 75 — Inventory Layout Profiles (rejected, 2026-12-25)

The user rejected Inventory Layout Profiles. Do not add a feature for saving, switching, or applying named inventory/container slot-layout presets.

## Decision 76 — Advanced Item Data (rejected, 2026-12-25)

The user rejected Advanced Item Data. Do not add a separate advanced NBT/item-component data inspector or expanded technical item-data tooltip.

## Decision 77 — Block Contents Inspector (rejected, 2026-12-25)

The user rejected Block Contents Inspector. Do not add a separate targeted-block contents inspector for information such as bookshelf contents, beehive contents, or honey level.

## Audit count update

Decisions #75, #76, and #77 were all rejected. The running accepted-feature count remains **44**; **36 additional accepted features** are needed to reach the user's target of 80. These are accepted feature decisions, not claims that the implementations are already integrated or tested.


## Decision 78 — Dedicated Offhand Use (rejected, 2026-12-25)

The user rejected Dedicated Offhand Use. Do not add a separate keybind or feature for explicitly using the offhand item independently of the normal Use key.

## Decision 79 — Statistics Search (rejected, 2026-12-25)

The user rejected Statistics Search. Do not add a search bar or filtering feature to the Minecraft statistics screen.

## Decision 80 — Crafting Grid Tools (rejected, 2026-12-25)

The user rejected Crafting Grid Tools. Do not add crafting-grid clearing, balancing, or pattern-rotation utilities.

## Audit count update

Decisions #78, #79, and #80 were all rejected. The running accepted-feature count remains **44**; **36 additional accepted features** are needed to reach the user's target of 80. These are accepted feature decisions, not claims that the implementations are already integrated or tested.


## Decision 81 — Memory Footprint Optimizer (accepted; candidate FerriteCore, 2026-12-25)

The user accepted Memory Footprint Optimizer for the Optimization category and wants the FerriteCore project investigated as the preferred upstream candidate.

**Preferred candidate**
- Project: FerriteCore.
- Project page: https://modrinth.com/mod/ferrite-core
- Preliminary research indicates MIT licensing and Fabric support for Minecraft 1.21.11. Verify the exact source revision, release metadata, LICENSE, dependencies, and compatibility before integration.
- Inspect what memory structures and allocations the selected release actually optimizes; do not assume or promise a fixed RAM reduction.
- Preserve upstream copyright/license notices and attribution if code is reused.
- Benchmark memory usage and garbage-collection behavior on the target Android/MojoLauncher setup before and after integration. Check for compatibility with the other selected performance modules.
- Integrate as an internal VYRO capability rather than requiring the user to manage a separate add-on, where technically and legally feasible.
- Do not claim implementation, build success, memory savings, or device testing until actually verified.

## Decision 82 — Hit Timing Trainer (rejected as a duplicate, 2026-12-25)

The user rejected the proposed separate Hit Timing Trainer because VYRO already has a self-developed hit-timing/attack-readiness feature that the user likes and finds convenient. Preserve the existing VYRO implementation and its current behavior; do not add a duplicate module or replace it with a third-party mod. This rejection applies only to the newly proposed duplicate feature, not to the existing implementation.

## Decision 83 — Aim Assist / Aim Bot (accepted; port the complete Aoba aim-bot section, 2026-12-25)

The user accepted the Aim Assist feature and explicitly selected Aoba as the upstream candidate. The request is to extract/port the **entire Aim Bot section from Aoba**, not to build a reduced approximation or select only one small part of it.

**Required source and integration work**
- Inspect the exact Aoba repository/source revision and identify the complete Aim Bot module/section, including all related settings, target-selection logic, rotation/smoothing logic, event handlers, mixins, helper classes, utilities, rendering/UI components, and any other supporting code it relies on.
- Trace the full dependency graph. Bring over all necessary Aoba-owned supporting components and dependencies required for the Aim Bot section to function correctly; do not omit a helper merely because it is outside the main module file.
- Separate reusable Aim Bot code from unrelated Aoba features. Do not import the entire Aoba client wholesale unless a dependency audit proves that a broader framework component is required.
- Preserve original behavior and available settings where compatible with the target. Integrate the module into VYRO Client's Cheats category with VYRO controls and Russian-facing text; do not misclassify it under PvP or Optimization.
- Verify Minecraft Java 1.21.11, Fabric, Java 21, and Android/MojoLauncher compatibility. Resolve API/version differences explicitly rather than silently dropping functionality.
- Verify the exact upstream license and obligations at the selected revision before copying. Aoba-related prior work references GPLv3; confirm this against the actual source tree. Preserve copyright headers, author attribution, LICENSE and required notices, and comply with source-distribution/copyleft requirements. Do not assume a license from an earlier module automatically proves the license for every Aoba component.
- Audit interactions with existing VYRO combat modules, including Trigger Bot (#3), Anti-Invisibility (#30), Hitbox Visualizer (#12), Reach Display (#6), and Target Information (#18). Avoid conflicting keybinds, target state, rotation writes, or duplicated event handling.
- Test enable/disable, settings persistence, target filtering, rotation behavior, edge cases, and compatibility in-game. Do not claim the port is complete until it builds and is tested in MojoLauncher.

**Provenance and scope**
- Preferred upstream candidate: Aoba (exact canonical repository and revision must be confirmed during source inspection).
- This decision authorizes porting the complete Aim Bot section and all necessary supporting code, not unrelated Aoba modules.
- Keep a clear upstream attribution/provenance record and document every imported dependency.

## Audit count update

Decision #81 and #83 are accepted; decision #82 is rejected as a duplicate of an existing VYRO implementation. The running accepted-feature count is now **46**; **34 additional accepted features** are needed to reach the user's target of 80. These are accepted feature decisions, not claims that the implementations are already integrated or tested.


## Decision 84 — Adaptive Render Resolution (conditionally retained; pending existing-mod verification, 2026-12-25)

The user conditionally retained this proposal only if a ready-made, compatible implementation already exists and can be integrated. The user explicitly does not want VYRO to spend an excessive amount of time building dynamic resolution from scratch.

**Acceptance gate**
- Do not begin a custom implementation.
- Research an existing source-available mod that implements dynamic render/framebuffer resolution for Minecraft Java 1.21.11, Fabric, and the Android/MojoLauncher target.
- Verify that the exact implementation is compatible with the project's renderer stack (including the actual Sodium/rendering setup), and that it can be integrated lawfully with its license and dependencies.
- If a complete, compatible implementation is found, propose that exact source/release for approval or proceed under the user's existing integration policy.
- If no suitable ready-made implementation exists, mark this proposal rejected/not accepted and do not build it from scratch.
- This is **conditional/pending**, not yet counted as an accepted feature.

## Decision 85 — Smart Block Entity Render Distance (accepted, 2026-12-25)

The user accepted Smart Block Entity Render Distance for Optimization.

**Required behavior and implementation notes**
- Allow independent render-distance limits for supported Block Entity types (for example, chests, signs, banners, and other suitable block entities).
- Objects should become visible again when the player approaches; do not change world state, block interaction, or server data.
- Provide sensible defaults, per-type controls where feasible, and a master enable/disable setting.
- Preserve important gameplay/UI-relevant objects where hiding them would make interaction confusing.
- Preferred candidate from the proposal: Block Entity Render Distance. Its exact source, release, license, dependencies, Minecraft 1.21.11/Fabric support, and renderer compatibility are **not yet verified**. Do not import until audited.
- Complexity: medium. Expected CPU/RAM overhead should be low; GPU work may decrease in scenes with many block entities, but no FPS gain is promised without device measurements.
- Test on Android/MojoLauncher with the actual VYRO renderer stack and check visual pop-in and interaction edge cases.

## Decision 86 — Jump Reset Analyzer (rejected, 2026-12-25)

The user rejected Jump Reset Analyzer, describing the proposal as useless. Do not add a separate Jump Reset statistics/training feature.

## Decision 87 — Knockback Direction Predictor (accepted; clarified behavior, category: Cheats, 2026-12-25)

The user clarified that the desired feature is not merely a post-hit indicator. It should **predict and show in advance which direction an opponent is expected to be knocked back after the player's hit**.

**Required behavior**
- Display a compact directional prediction for the currently relevant target before the hit, using only information and physics the client can legitimately calculate.
- Make clear visually that this is a prediction, not a guaranteed server outcome.
- Do not automatically aim, attack, rotate, move the player, or alter packets.
- If server-side knockback modifiers, latency, hidden state, or other unknown variables make a reliable prediction impossible, show an uncertainty state or suppress the prediction rather than inventing a direction.
- The user explicitly wants this retained. Because it provides predictive opponent-combat information and an unfair combat advantage, place it in the **Cheats** category under the project's existing category policy, not ordinary PvP.
- Complexity: medium, subject to confirming which relevant client-side inputs are available. Expected CPU/RAM/GPU overhead should be low if calculated only for the current target and rendered as a small indicator; measure rather than promise.
- The earlier proposed Ballistics/Knockback Visualizer candidate is preliminary only. Verify its exact source, license, dependencies, target version, and whether it actually predicts pre-hit knockback. Do not assume a post-hit visualizer satisfies this clarified requirement.

## Decision 88 — Freecam (accepted; prefer Aoba, 2026-12-25)

The user accepted Freecam and specifically requested checking Aoba first; if Aoba does not contain a suitable implementation, research another existing mod rather than immediately writing it from scratch.

**Research result and preferred upstream**
- Aoba's official module documentation lists Freecam and describes a detached camera that can move independently while the player remains at the original position. The official Aoba wiki also documents a configurable camera speed.
- Research references: https://www.aobaclient.com/wiki/hacks/freecam and https://www.aobaclient.com/wiki
- Aoba's official download page lists a Minecraft 1.21.11 build, but the exact source revision corresponding to that build and its full license/dependency state must be verified before code reuse.
- Preferred candidate: Aoba's complete Freecam module, if the exact 1.21.11 source is available and compatible. If not, search for another source-available Fabric implementation matching Minecraft 1.21.11.
- Port the full Freecam module and all necessary supporting code (camera state/controller, input handling, settings, events, mixins, utilities, rendering integration, and required framework pieces). Do not copy only the visible module class or import unrelated Aoba features wholesale.
- Integrate it as a VYRO feature in **Cheats**, with Russian-facing controls and an individual enable/disable setting.
- Verify camera restoration on disable, death, disconnect, world change, GUI transitions, and exceptions. Check compatibility with Sodium and Android/MojoLauncher.
- Verify the exact upstream license at the selected revision; preserve copyright headers, author attribution, LICENSE/notices, and all applicable license obligations. Aoba's repository has historically identified GPLv3, but do not assume without checking the selected revision.
- No source import, build, or in-game test is claimed yet.

## Decision 89 — Player ESP (accepted; complete Aoba module port, 2026-12-25)

The user accepted Player ESP and explicitly requested the complete Aoba implementation, including the full ESP mechanics and every necessary supporting component so the feature works correctly.

**Research result and preferred upstream**
- Aoba's official module/wiki listings include entity/player ESP functionality; its command documentation also lists a PlayerESP toggle. This confirms that Aoba has a relevant feature, but not yet that the exact source revision is ready to transplant unchanged.
- Research references: https://www.aobaclient.com/wiki and https://www.aobaclient.com/wiki/basics/commands
- Preferred upstream: Aoba's complete Player ESP implementation for the exact Minecraft 1.21.11-compatible source revision, subject to source and license verification.
- Inspect and port the entire Player ESP module and its dependency graph: entity/player filtering, render hooks, outline/box/tracer/name/distance components actually included by the upstream module, settings, event handlers, mixins, helpers, utilities, and any Aoba framework code required for correct operation. Preserve the actual upstream feature set; do not invent unsupported modes or copy unrelated modules wholesale.
- Integrate into VYRO's **Cheats** category with Russian UI, a VYRO enable/disable control, and settings exposed through VYRO's interface.
- Audit interaction and avoid duplicate/conflicting entity rendering with Anti-Invisibility (#30), Hitbox Visualizer (#12), Target Information (#18), and other ESP/outline systems. Avoid excessive per-frame allocations and test scenes with many players/entities.
- Confirm what entities/data the server actually sends; never claim that ESP can reveal players or entities absent from the client's received world data.
- Verify exact Aoba source revision, Minecraft/Fabric compatibility, Java version, Android/MojoLauncher behavior, license and dependencies. Preserve all upstream author attribution, copyright headers, LICENSE and notices; comply with the exact selected revision's license (historical Aoba sources identify GPLv3, but verify the actual revision).
- No source import, build, or in-game test is claimed yet.

## Audit count update

Decisions #85, #87, #88, and #89 are accepted; #86 is rejected; #84 remains conditional and is not counted until a complete, compatible existing implementation is verified. The running accepted-feature count is now **50**; **30 additional accepted features** are needed to reach the user's target of 80. These are accepted feature decisions, not claims that the implementations are already integrated or tested.


## Decision 90 — Smart Entity Update Scheduler (rejected, 2026-12-25)

The user rejected Smart Entity Update Scheduler. Do not add a scheduler that reduces visual entity update frequency based on distance or priority.

## Decision 91 — Better Block Entity Renderer (rejected, 2026-12-25)

The user rejected Better Block Entity Renderer. The proposed upstream candidate has its own license, which the user does not want to adopt for this feature; implementing an equivalent renderer independently would take too much development time. Do not import this candidate or begin a lengthy custom implementation.

## Decision 92 — Duel Alert Detector (rejected, 2026-12-25)

The user rejected Duel Alert Detector as unsuitable for their SMP-server use case. Do not add duel-acceptance/start chat parsing, notifications, or server-specific duel message patterns.

## Decision 93 — Shield Stun Tracker (rejected, 2026-12-25)

The user rejected Shield Stun Tracker. Do not add shield-disable/stun attempt tracking, statistics, or fight summaries.

## Decision 94 — Chest ESP (rejected, 2026-12-25)

The user rejected Chest ESP. The user wants VYRO Client to remain a useful client and does not want this more aggressive cheat-style container-highlighting feature. Do not add Chest ESP or equivalent highlighting of storage containers.

## Decision 95 — X-Ray (accepted; complete Aoba port, 2026-12-25)

The user accepted X-Ray and explicitly requested reusing the complete Aoba implementation ("take/copy everything from Aoba") rather than developing an equivalent feature from scratch.

**Required source and integration work**
- Use Aoba's X-Ray implementation as the preferred upstream. Inspect the exact canonical repository and source revision compatible with Minecraft Java 1.21.11 and Fabric before importing.
- Port the complete X-Ray feature, not only its main module class: include all required block-selection/whitelist logic, fluid settings, render hooks, mixins, event handlers, settings, helpers, utilities, and every Aoba-owned framework component or dependency required for it to function.
- Preserve the actual Aoba feature behavior and supported settings; do not silently omit components to create a reduced approximation.
- Integrate it as a VYRO feature in the **Cheats** category, with VYRO enable/disable control and Russian-facing settings and descriptions.
- Audit compatibility with Sodium/Iris and VYRO's rendering features, including Player ESP (#89), Anti-Invisibility (#30), and Smart Block Entity Render Distance (#85). Resolve render-pipeline conflicts and avoid unnecessary per-frame allocations.
- Respect the client/server boundary: X-Ray can only render block information that the client has received; do not claim it can reveal blocks or data never sent to the client.
- Verify the exact Aoba source revision's license and obligations before copying. Preserve copyright headers, author attribution, LICENSE and required notices, and comply with the applicable license. The user's request to reuse Aoba code does not authorize removing or bypassing its license.
- Verify Minecraft 1.21.11, Fabric, Java 21, Android/MojoLauncher compatibility, and test enable/disable, whitelist/fluid settings, world changes, and rendering conflicts.
- No source import, successful build, or in-game test is claimed until actually completed.

## Audit count update

Decisions #90, #91, #92, #93, and #94 were rejected; #95 is accepted. The running accepted-feature count is now **51**; **29 additional accepted features** are needed to reach the user's target of 80. These are accepted feature decisions, not claims that the implementations are already integrated or tested.


## Decision 96 — Dynamic Lights (accepted, 2026-12-25)

The user accepted Dynamic Lights.

- Add dynamic illumination from supported held or moving light sources, such as torches and lanterns, without placing a block in the world.
- Provide an individual VYRO enable/disable control and practical settings where supported (for example, light-source handling and visual range).
- This is client-side visual lighting; do not imply it changes server world lighting or places real light blocks.
- Research compatible source implementations for Minecraft Java 1.21.11/Fabric and the project's Sodium/Iris renderer stack. Verify exact release, license, source revision, dependencies, and Android/MojoLauncher compatibility before reuse.
- Complexity: high because of rendering integration. Expected CPU/GPU cost is scene- and implementation-dependent; RAM overhead should be low. Benchmark rather than promise FPS impact.
- Russian UI and settings are required.

## Decision 97 — Block Placement Preview (accepted, 2026-12-25)

The user accepted Block Placement Preview.

- Show a translucent/ghost preview of the block that would be placed, including its expected orientation/state where the client can determine it.
- Support a compact outline or translucent model presentation and an individual VYRO enable/disable control.
- Do not automatically place blocks or change player input.
- Research compatible Minecraft Java 1.21.11/Fabric implementations before custom development; verify source, license, dependencies, renderer compatibility, and target-device behavior.
- Complexity: medium to high depending on block-state/orientation coverage; expected CPU/RAM overhead low, GPU overhead low to medium. Measure actual impact.
- Russian UI and settings are required.

## Decision 98 — Inventory Full Alert (accepted, 2026-12-25)

The user accepted Inventory Full Alert.

- Monitor available storage in the player's inventory and issue a compact warning when the configurable low-free-slot threshold is reached.
- Avoid repeated notification spam; provide controls for threshold, sound, and enable/disable.
- Keep the implementation event-driven/lightweight; do not add a large inventory overlay.
- Research compatible Minecraft Java 1.21.11/Fabric source and verify license/dependencies before reuse. Russian UI is required.
- Expected CPU/RAM/GPU overhead: very low. Complexity: low.

## Decision 99 — Chat Message Copy (rejected, 2026-12-25)

The user rejected Chat Message Copy. Do not add a separate chat text-selection/copying feature.

## Decision 100 — Persistent Chat History (rejected, 2026-12-25)

The user rejected Persistent Chat History. Do not add a separate per-server chat-history persistence and restoration feature.

## Decision 101 — Architect's Measuring Tool (accepted, 2026-12-25)

The user accepted Architect's Measuring Tool.

- Allow the player to mark two points in the world and display a compact selection outline and the dimensions (length, width, height) in blocks.
- Where feasible, show the selected volume/block count and allow clearing/resetting the measurement.
- This is a measurement/visualization utility only; it must not alter blocks or send world-edit operations.
- Research a compatible Minecraft Java 1.21.11/Fabric implementation. Verify exact source/release, license, dependencies, and Android/MojoLauncher rendering/input behavior before reuse.
- Expected CPU/RAM overhead low; GPU overhead low to medium depending on selection size and outline rendering. Complexity medium.
- Russian UI and measurements are required.

## Decision 102 — Survival Region Builder / Fast Region Fill (accepted; compatible-version verification pending, 2026-12-25)

The user additionally requested a Java Edition building mod that allows selecting a three-dimensional region and filling it with a chosen block in Survival mode, then asked to include this functionality in VYRO.

**Closest identified candidate**
- Project: Survival Builder.
- Project page: https://www.curseforge.com/minecraft/mc-mods/survival-builder
- The available project description identifies it as a Fabric mod for Minecraft 1.20.1. It allows selecting two corners of a 3D region, choosing a fill block from the inventory, and placing blocks using normal vanilla placement logic while consuming real inventory blocks. Its described speed options are 10, 20, or 40 blocks per second.
- This is a close functional match to the user's description, but the surfaced release is for 1.20.1, not the VYRO target 1.21.11. Do not assume compatibility or import it unchanged.
- Research the exact source/release, license, dependencies, and whether a maintained 1.21.11 Fabric port or compatible alternative exists. If no compatible release exists, report the gap before deciding on a port/backport.
- Preserve Survival-mode constraints: require actual blocks in inventory and consume them; do not silently create blocks, bypass server permissions, or claim that client-only changes can force edits on a server. On multiplayer servers, placement speed and region edits remain subject to server acceptance, protection plugins, and anti-cheat rules.
- Integrate as a distinct VYRO building utility with Russian UI, individual enable/disable, visible region preview, clear progress/stop behavior, and safe handling of unloaded chunks, dimension changes, disconnects, and insufficient materials.
- Complexity high. CPU/network load and placement throughput depend on implementation and server response; benchmark and do not promise a fixed completion time.
- Status: accepted as a requested capability, but upstream compatibility and legal reuse remain unverified. No source import or implementation is claimed.

## Audit count update

Decisions #96, #97, #98, and #101 are accepted; #99 and #100 are rejected. Decision #102 is also accepted as a requested Survival building capability, with compatible 1.21.11/Fabric source verification pending. The running accepted-feature count is now **56**; **24 additional accepted features** are needed to reach the user's target of 80. These are accepted feature decisions, not claims that the implementations are already integrated or tested.

## Clarification — VYRO Cheats design philosophy (2026-12-25)

The user clarified that VYRO is not intended to remove the Cheats category or reject all cheat-like features. VYRO may include selected, relatively mild/useful cheat features; each proposal must be judged individually by its intensity, usefulness, and the user's stated preference. Rejection of Chest ESP (#94) applies to that specific aggressive container-highlighting feature and is not a blanket rejection of Cheats. Continue classifying cheat-like features under **Cheats**, but do not assume that category itself is unwanted.


## Decision 103 — Effortless Building / Survival Shape Builder (accepted; exact candidate confirmed by user, 2026-12-25)

The user confirmed that **Effortless Building** is exactly the Minecraft mod they meant, including the viral-style fast region/shape building workflow they had described.

**Preferred upstream candidate**
- Project: Effortless Building.
- Project page: https://modrinth.com/mod/effortless-building
- The candidate's documented feature set includes shape/region building tools such as Cube, Floor, Wall, Sphere, Cylinder, Mirror, and Array. The user's confirmation identifies this as the intended mod.
- The surfaced project information indicates Fabric support including Minecraft 1.21.11 and Survival use. Re-check the exact downloadable release, source revision, dependencies, and license metadata before integration; the project has been identified with LGPL licensing, but verify the exact license file and obligations for the selected revision.

**Required behavior and integration**
- Port/integrate the complete relevant Effortless Building functionality rather than a superficial imitation: region/shape selection, previews, placement modes, supported shape tools, orientation/mirroring/array behavior, settings, keybinds, and all required helper/render/input components.
- Include Survival-compatible placement: consume actual blocks from the player's inventory and respect ordinary placement constraints. Do not generate free blocks or bypass server permissions/protection.
- Make the feature available as a VYRO Client building capability with Russian UI, configurable controls, clear previews, progress/stop/cancel behavior, and sensible limits.
- On multiplayer servers, placement remains subject to server acceptance, protection plugins, rate limits, and anti-cheat rules. Do not promise that large builds will complete in a fixed number of seconds.
- Verify Minecraft Java 1.21.11, Fabric, Java 21, Sodium/Iris compatibility, Android/MojoLauncher input/rendering behavior, and interactions with the existing placement preview (#97) and measuring tool (#101).
- Preserve all required upstream copyright notices, author attribution, license files, and LGPL obligations. Verify whether the integration model requires source disclosure or relinking/replacement provisions for the exact selected release.
- Complexity: high due to broad placement modes, rendering previews, input handling, server constraints, and compatibility. Benchmark CPU/network/rendering overhead and test small and large selections.
- Status: accepted as feature #103; candidate identity confirmed by the user. Source import, compatibility, successful build, and in-game testing are not yet claimed.

## Audit count update

Decision #103 is accepted. The running accepted-feature count is now **57**; **23 additional accepted features** are needed to reach the user's target of 80. These are accepted feature decisions, not claims that the implementations are already integrated or tested.


## Decisions 104–110 — Batch review (2026-12-25)

### Decision 104 — Fullbright (accepted)
- Add a client-side brightness/visibility option for dark environments, with enable/disable and intensity controls where technically supported.
- Must not create real server-side light sources or modify world lighting.
- Complexity: low–medium; expected overhead very low.
- Candidate: Aoba was proposed, but the exact source module, revision, dependencies, and license obligations must be verified before porting. No import or compatibility test is claimed.

### Decision 105 — Auto Eat (rejected)
- The user rejected automatic food consumption. Do not add this feature based on this proposal.

### Decision 106 — Fast Place (rejected)
- The user rejected accelerated block placement and questioned whether Aoba contains this feature. Do not claim Aoba has a Fast Place module or use it as an upstream source without new evidence and explicit approval.

### Decision 107 — NoSlowdown (rejected)
- The user rejected this feature. Do not add it based on this proposal.

### Decision 108 — Trajectory Preview (accepted)
- Add a visual prediction of the trajectory and approximate landing point for supported thrown/projectile items.
- Account for gravity and block collision where practical; update prediction as the player's aim changes.
- Visual guidance only: no automatic aiming or throwing.
- Complexity: high; expected overhead low–medium depending on prediction frequency and collision checks.
- Candidate Aoba was proposed; exact module/revision/dependencies/license and 1.21.11 compatibility remain to be verified before integration.

### Decision 109 — Auto Respawn (accepted)
- Add an optional automatic activation of the Respawn action after death, with configurable delay and a clear enable/disable setting.
- Do not trigger unrelated death-screen actions.
- Complexity: low; expected overhead negligible.
- Candidate PvPClient was proposed (MIT); verify exact source revision, license file, dependencies, and 1.21.11/Fabric compatibility before reuse. No source import is claimed.

### Decision 110 — No Fog (accepted)
- Add a client-side option to disable supported visual fog effects, with separate controls for fog types where feasible.
- Must not change server data or render distance. Test compatibility with Sodium and Iris; note that increased visibility may increase GPU load in some scenes.
- Complexity: medium; expected overhead low, with possible GPU cost from additional visible scene content.
- Candidate Aoba was proposed; verify exact source module/revision, dependencies, license, and compatibility before porting.

## Decision 111 — Smart Optimization Selector (accepted; user-proposed, 2026-12-25)

The user proposed an optimizer-selection mode inside VYRO's **Optimization** section: the client itself evaluates which available optimization functions should be enabled to achieve the best practical performance and visual quality on the current device/setup.

**Required behavior**
- Analyze the current device/runtime and available VYRO optimization modules, their settings, compatibility, dependencies, and known conflicts.
- Select a coherent set of optimization features rather than enabling every option indiscriminately.
- Consider performance, image quality, stability, and compatibility together; provide at least a balanced recommendation, with a way to prioritize performance or visual quality if appropriate.
- Explain briefly why each selected optimization is recommended and what trade-offs it introduces.
- Prefer a preview/recommendation followed by user confirmation before changing settings. If the user later requests a one-tap automatic mode, it may apply the selected profile and provide a clear undo/restore option.
- Do not claim guaranteed FPS gains. Where practical, compare before/after measurements using consistent test conditions and avoid attributing unrelated changes to the selector.
- Keep a record of the selected profile and allow returning to the previous settings.
- Complexity: high. Expected overhead during analysis is low–medium; normal runtime overhead should be negligible after the profile is applied. Actual performance effect depends on hardware, world, mods, and workload.
- Status: accepted as feature #111. This is a decision/specification only; implementation and device benchmarking are not yet claimed.

## Audit count update

Decisions #104–#111 are recorded. Accepted in this batch: #104, #108, #109, #110, and #111 (5 accepted); rejected: #105, #106, and #107 (3 rejected). The running accepted-feature count is now **62**; **18 additional accepted features** are needed to reach the user's target of 80. These are accepted feature decisions, not claims that implementations are already integrated or tested.


## Decision 112 — Hide Cheats section / alternate menu label (accepted with anti-cheat limitation, 2026-12-25)

The user requested an option to hide the **Cheats** section from the ordinary VYRO menu, replace its visible label with **«Лучший клиент»**, and reopen the section by tapping that label three times.

**Accepted UI behavior**
- Add a setting to hide/show the Cheats section in the VYRO navigation.
- When hidden, replace the navigation label with the exact text **«Лучший клиент»**.
- Three consecutive taps on that label reveal/open the Cheats section. Implement a deliberate tap sequence with a small timeout and reset after an incorrect/late sequence; do not make accidental activation likely.
- Provide an ordinary setting or documented recovery path so the user cannot permanently lose access to the section.
- This is a menu-organization/customization feature only. It must not alter, spoof, conceal, or tamper with Minecraft/server anti-cheat telemetry, scans, process/module inspection, packet behavior, or detection mechanisms.
- Hiding a menu category does **not** disable its modules, remove their code from the client, or guarantee that a server's anti-cheat will not detect active cheat functionality. Users can still be banned for using prohibited features, even if the menu is hidden. Do not market or describe this feature as anti-cheat bypass or ban protection.
- Consider a separate, explicit disable-all-cheats action if the user wants a genuinely inactive profile; hiding the section alone must never be treated as disabling features.
- Complexity: low–medium; expected runtime overhead negligible.
- Status: accepted as #112 with the above scope and limitation. No implementation or anti-cheat compatibility claim is made.

## Audit count update

Decision #112 is accepted as a UI customization feature, not as anti-cheat evasion. The running accepted-feature count is now **63**; **17 additional accepted features** are needed to reach the user's target of 80.


## Decisions 113–120 — Batch review (2026-12-25)

### Decision 113 — Opponent Remaining Consumables Estimator (accepted with uncertainty limits)
- The user wants to see **how many consumable items the opponent may still have**, rather than merely how many times the opponent has used them, and confirmed the feature should be kept.
- The display should estimate remaining quantities for supported consumables (for example, ender pearls, golden apples, and cobwebs) using only legitimately available client-side observations and a clearly stated/defensible starting-count assumption.
- Show confidence/uncertainty and distinguish an estimate from a verified inventory count. Never present an inferred number as exact.
- If the client has no reliable starting quantity or sufficient observations, display “unknown” or a broad estimate rather than inventing a count. Do not inspect hidden server inventory, exploit packet behavior, or claim access to information the client is not legitimately given.
- Keep observed-use events as internal inputs to the estimate, not the primary user-facing feature.
- Complexity: high because replenishment, item pickup, crafting, inventory changes, deaths, and missed observations can invalidate estimates. Expected runtime overhead low.
- Status: accepted as #113 with the above limits. Implementation and accuracy are not yet established.

### Decision 114 — Incoming Projectile Warning (rejected)
- The user rejected the proposed warning indicator for incoming projectiles. Do not add it based on this proposal.

### Decision 115 — Background FPS Manager (accepted)
- Add separate FPS behavior/limits for the game in the foreground versus when it is unfocused or minimized, with configurable values and prompt restoration when focus returns.
- Avoid changing active gameplay performance while the user is playing.
- Candidate Dynamic FPS was suggested (MIT; project page indicates Fabric/1.21.11); verify exact source revision, license file, dependencies, and MojoLauncher behavior before integration. No import or benchmark is claimed.
- Complexity: medium; expected overhead very low.

### Decision 116 — Smart Texture Memory Manager (accepted)
- Add a carefully engineered texture-memory management capability that monitors texture use and manages eligible unused resources without unloading anything still required for rendering.
- Must account for Sodium, Iris, resource packs, and Android GPU/memory behavior. Measure actual memory pressure and stutter; do not promise fixed memory savings or FPS gains.
- Candidate Optis was suggested (MIT; project page indicates Fabric/1.21.11); exact source, revision, dependencies, compatibility, and whether it truly implements the described texture-memory behavior must be audited before adoption. Do not assume its feature set based only on the project listing.
- Complexity: very high; runtime overhead should be minimized and measured.

### Decision 117 — Villager Trade Ledger (rejected)
- The user rejected the proposed villager trade database. Do not add it based on this proposal.

### Decision 118 — Boss Encounter Tracker (rejected)
- The user rejected the proposed boss encounter statistics/tracker. Do not add it based on this proposal.

### Decision 119 — Auto Totem (rejected)
- The user rejected the proposed automatic totem equip feature. Do not add it based on this proposal.

### Decision 120 — Auto Armor (rejected)
- The user rejected the proposed automatic armor selection/equip feature. Do not add it based on this proposal.

## Audit count update

Decisions #113–#128 are now resolved. Accepted in this batch: #113, #115, and #116 (3 accepted); rejected: #114, #117, #118, #119, and #120 (5 rejected). The running accepted-feature count is now **66**; **14 additional accepted features** are needed to reach the user's target of 80. These are decisions only, not claims that implementations have been integrated or tested.


## Decisions 121–128 — Batch review (2026-12-25)

### Decision 121 — Combat Session Analyzer (rejected)
- The user rejected the proposed combat-session statistics and history feature. Do not add it based on this proposal.

### Decision 122 — Hit Confirmation Indicator (accepted; distinctive sound requested)
- Add a clear visual indication when a hit is actually registered; do not confuse an attack swing/attempt with a confirmed hit.
- Support player and mob targets where the client can reliably distinguish them. Keep the indicator compact and provide independent visual/sound settings.
- The user specifically wants an unusual/distinctive confirmation sound rather than a generic default click. Select or create an original short sound effect that is clearly recognizable but not disruptive; provide volume and mute controls. Do not use copyrighted audio without permission.
- Keep the feedback lightweight and avoid repeated/spammy playback from duplicate events.
- Category: PvP (legitimate feedback utility, not a cheat).
- Complexity: medium; expected CPU/RAM/GPU overhead negligible, with only brief audio playback on confirmed events.

### Decision 123 — Adaptive Frame Pacing (accepted)
- Add an adaptive frame-pacing option that observes frame-time stability and selects a reasonable frame cap to reduce uneven pacing.
- Include automatic and manual modes, account for the display refresh rate when available, and use hysteresis/cooldowns so the cap does not oscillate rapidly.
- Preserve user control and provide a clear way to disable/restore the previous cap. Do not promise higher average FPS; the goal is steadier frame delivery and reduced unnecessary load.
- Category: Optimization.
- Complexity: high; expected ongoing CPU/RAM overhead low. Validate on Android/MojoLauncher and measure frame-time behavior on the target device.

### Decision 124 — Shader Compatibility Guard (rejected)
- The user rejected this proposal. Do not add a separate shader compatibility guard/profile feature based on this item.

### Decision 125 — Mob Farm Efficiency Monitor (rejected)
- The user rejected the proposed mob-farm statistics and efficiency monitor. Do not add it based on this proposal.

### Decision 126 — Spawner Activation Visualizer (accepted)
- Add a visualizer for the supported spawner's activation range and spawn area, including the player's current position relative to the activation zone.
- Display only information that can be derived reliably from the client-visible world and known Minecraft mechanics; clearly indicate when state is approximate or unavailable. Do not claim access to hidden server state.
- Keep the visualization toggleable, configurable, and visually restrained. Avoid continuous expensive scans; update only when relevant player position/world state changes.
- Category: PvE (legitimate gameplay information).
- Complexity: medium; expected CPU/RAM overhead low and GPU overhead low–medium while the overlay is visible.

### Decision 127 — Auto Refill (rejected)
- The user rejected the proposed automatic hotbar refill feature. Do not add it based on this proposal.

### Decision 128 — Auto Fish (accepted as a complete Aoba module port; existing VYRO equivalent must be audited)
- The user says the Auto Fish feature already exists in the candidate/source context and explicitly requests copying the **entire Aoba Auto Fish module**, not writing a partial substitute.
- Audit the existing VYRO Auto Fish implementation first. Avoid duplicate registrations or duplicate menu entries; replace/upgrade the existing implementation as appropriate so the resulting VYRO feature exposes the complete intended Aoba functionality.
- Port the full module and every required supporting/helper component, settings, event hooks, utilities, and dependency in its dependency graph. Do not copy only the main class or omit “extra” supporting pieces needed for complete behavior.
- Inspect the exact Aoba source revision and module behavior before copying. Verify the applicable license (Aoba is expected to require GPLv3 compliance), preserve copyright notices and attribution, include required license/source notices, and ensure the integration/distribution model complies with the exact upstream terms.
- Validate Minecraft Java 1.21.11, Fabric, Java 21, and Android/MojoLauncher compatibility. Test interaction with existing VYRO inventory/input modules and server behavior. Respect server rules; do not add bypasses for server restrictions or anti-cheat.
- Category: **Cheats** (all cheat-like automation belongs exclusively in this category).
- Complexity: medium–high depending on Aoba's dependency graph; expected runtime CPU/RAM overhead low, but measure actual behavior. Russian UI/settings are required.
- Status: accepted for full-source audit and integration planning. No source has been imported, built, or tested as part of this decision record.

## Global Optimization Compatibility Requirement (user-mandated, 2026-12-25)

The user explicitly requires every feature/module placed in VYRO's **Optimization** section to work compatibly with the other Optimization features.

- Preferred outcome: the user can enable the entire Optimization section at once and all enabled modules work together without conflicts, duplicate hooks, competing settings, resource races, or unstable frame pacing.
- Before integration, maintain an explicit compatibility/dependency/conflict matrix for Optimization modules. Test individual modules, relevant pairs, and the complete supported combined profile on the target Minecraft/Fabric/Sodium/Iris/Android environment.
- Do not assume compatibility merely because each module works individually. Resolve conflicts at the shared API/configuration/resource-management level where practical.
- If two or more features cannot safely coexist, implement explicit conflict/dependency checks: when the user enables one feature, VYRO must prevent enabling a conflicting feature (or disable it only with clear user confirmation and explanation). Show which feature conflicts and why; never silently leave both active in a broken state.
- The Smart Optimization Selector (#111) must use the same compatibility data and must never recommend an invalid combination.
- Provide a one-action “enable all compatible optimizations” path if feasible; it must enable the maximum verified compatible set, not blindly toggle every item.
- Any Optimization module that cannot pass the compatibility checks must remain unavailable/blocked from the combined profile until fixed. Document known limitations and retest after updates.
- This is a mandatory architecture and QA requirement for the Optimization category, not an optional convenience. Do not promise that every future third-party mod will be compatible without testing.

## Audit count update

Decisions #121–#128 are now resolved. Accepted in this batch: #122, #123, #126, and #128 (4 accepted); rejected: #121, #124, #125, and #127 (4 rejected). The running accepted-feature count is now **70**; **10 additional accepted features** are needed to reach the user's target of 80. #128 is an accepted full-module port request, not a claim that the Aoba source has already been imported or that the existing VYRO implementation has been verified.

## Decisions 129–136 — Batch review (2026-12-25)

### Decision 129 — Cooldown Tracker (rejected)
- The user rejected this proposal. Do not add it based on this proposal.

### Decision 130 — Armor Durability HUD (accepted; duplicate reported, not previously recorded)
- The user marked this proposal as a duplicate of a previously discussed feature, but it was not present in this decision document. Per the user's explicit instruction, record it as accepted rather than silently dropping it.
- Show durability for each equipped armor piece in a compact HUD, with configurable low-durability warning thresholds, colors, and display options.
- Avoid duplicate implementation/menu entries if an equivalent feature already exists in the codebase; audit existing code before implementation.
- Complexity: low; expected runtime overhead very low.

### Decision 131 — Chunk Loading Optimizer (accepted)
- Add an optimizer for client-side chunk loading/processing queues to reduce sudden workload spikes and prioritize chunks most relevant to the player's current view/location.
- Respect Minecraft/Fabric/Sodium threading and lifecycle constraints; do not move unsafe world operations across threads or alter server-side world data.
- Include bounded background work/adaptive scheduling and safe fallback behavior under load. Avoid causing missing chunks, visual pop-in, corruption, or worse frame pacing.
- Must participate in the mandatory Optimization compatibility matrix and combined-profile testing. It must coexist with every other enabled Optimization module or be blocked with a clear conflict explanation.
- Complexity: high; expected CPU overhead low–medium depending on workload, memory overhead low; actual impact must be benchmarked on Android/MojoLauncher.

### Decision 132 — Memory Leak Watchdog (accepted)
- Add lightweight diagnostics that monitor memory-use trends and flag sustained/unusual growth that may indicate a leak.
- Provide a bounded history/diagnostic report and useful warnings; distinguish suspected leaks from normal temporary allocation/garbage-collection behavior.
- Do not claim to identify or automatically fix every leak. Avoid aggressive forced garbage collection or unsafe unloading of resources.
- Must participate in the mandatory Optimization compatibility matrix and combined-profile testing.
- Complexity: high; expected monitoring overhead low, with bounded storage and sampling frequency.

### Decision 133 — Mob Awareness (rejected)
- The user rejected this proposal. Do not add it based on this proposal.

### Decision 134 — Tool Condition Monitor (accepted; duplicate reported, not previously recorded)
- The user marked this proposal as a duplicate of a previously discussed feature, but it was not present in this decision document. Per the user's explicit instruction, record it as accepted.
- Show the durability/condition of the currently used tool, with configurable warnings before it breaks. Support relevant tool types, including fishing rods where applicable.
- Audit the existing VYRO feature set and implementation before adding anything; consolidate with an equivalent feature rather than creating duplicate modules or menu entries.
- Complexity: low; expected runtime overhead very low.

### Decision 135 — Freecam (accepted; duplicate reported, not previously recorded)
- The user marked this proposal as a duplicate of a previously discussed feature, but it was not present in this decision document. Per the user's explicit instruction, record it as accepted.
- Record the requested Freecam capability for a full implementation audit: detached client camera with configurable movement speed and a reliable return-to-player control. It must not move the server-side player.
- Audit existing VYRO code and previously discussed/accepted requirements before implementation; do not create a duplicate module.
- Clearly document that server rules may prohibit Freecam and that acceptance is not a claim of server compatibility or anti-cheat safety.
- Complexity: high; runtime CPU/RAM overhead low, GPU overhead may vary with rendered view distance and camera movement.

### Decision 136 — Auto Tool (accepted; duplicate reported, not previously recorded)
- The user marked this proposal as a duplicate of a previously discussed feature, but it was not present in this decision document. Per the user's explicit instruction, record it as accepted.
- Record automatic selection of the best suitable tool available in the hotbar for the block being mined, with safe restoration of the previous slot when appropriate.
- Audit existing VYRO modules and earlier accepted decisions first; consolidate with an equivalent implementation rather than creating duplicate modules/menu entries.
- Respect user input/manual slot changes and server rules; do not bypass server restrictions.
- Complexity: medium; expected runtime CPU/RAM overhead very low.

## Audit count update

Decisions #129–#136 are now resolved. Accepted in this batch: #130, #131, #132, #134, #135, and #136 (6 accepted); rejected: #129 and #133 (2 rejected). The running accepted-feature count is now **76**; **4 additional accepted features** are needed to reach the user's target of 80. For #130, #134, #135, and #136, the user explicitly identified them as duplicates; because no corresponding decision records were found in this repository document, they are recorded as accepted per the user's instruction. Their existing implementations/earlier decisions still need codebase audit to avoid duplicates. These are decision records, not claims that implementations have been integrated or tested.


## Decisions 137–140 — Final audit batch (2026-12-25)

### Decision 137 — Potion Effect HUD (accepted as covered by an existing feature; duplicate)
- The user said this had already been proposed and should remain if it was not recorded in the repository.
- The repository already contains accepted Decision #5, Potion Tracker, which covers the active potion/effect display. Treat #137 as the same capability, not a second feature or menu entry.
- Preserve and improve the existing Potion Tracker rather than creating a duplicate. Ensure active effects, levels, remaining duration, and compact configurable presentation are covered where supported by the existing specification.
- No additional accepted-feature count is added because the equivalent accepted feature is already recorded as #5.

### Decision 138 — Target Information HUD (accepted; replace custom implementation with a compatible upstream mod)
- The user identified the proposed custom-built implementation as a duplicate of work already done in VYRO and explicitly instructed that this custom implementation be removed.
- Do not retain or extend the custom Target Information implementation. First identify and audit the exact upstream mod previously discussed/selected; integrate its complete compatible implementation as one individually toggleable VYRO feature, not as a separately exposed installed mod.
- Preserve the upstream feature's behavior and required supporting code/dependencies. Verify the exact source revision, Minecraft Java 1.21.11/Fabric compatibility, license, attribution/notices, and Android/MojoLauncher compatibility before integration. Localize user-facing UI into Russian without changing behavior.
- Keep a single Target Information feature/menu entry; remove duplicate custom registrations/settings/hooks. Do not delete unrelated target/player-information functionality without confirming it belongs to the superseded custom implementation.
- Category: **Cheats** if the imported behavior exposes cheat-like target/player information; otherwise classify according to the actual audited behavior. Do not label it PvP merely because it is used in combat.
- The precise upstream mod identity must be confirmed from the prior proposal/context before source integration. No removal, import, build, or test is claimed by this decision record.

### Decision 139 — Dynamic Render Distance (rejected)
- The user explicitly rejected this proposal previously and reaffirmed rejection in this batch.
- Do not add automatic/dynamic render-distance adjustment. Preserve manual render-distance control.

### Decision 140 — Reach Display (accepted as an existing feature; duplicate)
- The user confirmed this had already been proposed and accepted.
- The repository already contains accepted Decision #6, Reach Display, categorized exclusively under **Cheats**. Treat #140 as confirmation of that existing feature, not a second module or menu entry.
- Preserve the existing accepted Reach Display specification and audit the code for a single implementation/registration. Do not create a duplicate.
- No additional accepted-feature count is added because the equivalent accepted feature is already recorded as #6.

## Audit count update

Decisions #137–#140 are resolved. #137 and #140 are duplicates of already accepted Decisions #5 and #6, respectively; #139 is rejected; #138 is accepted as a replacement of the custom implementation with the exact compatible upstream mod, pending identification and source audit. Therefore this batch adds **1 accepted feature** (#138) and **1 rejected feature** (#139); the two duplicate confirmations add no new accepted features. The running count is **77 accepted / 80**, with **3 additional distinct accepted features** needed. This is a decision record only: it does not claim that custom code has been removed or an upstream mod imported, built, or tested.


## Decisions 141–148 — Batch review (2026-12-25)

### Decision 141 — Combat Direction Indicator (rejected)
- The user rejected this proposal. Do not add it.

### Decision 142 — Combat Hotbar Assistant (rejected)
- The user rejected this proposal. Do not add it.

### Decision 143 — Mob Health Bars (rejected)
- The user rejected this proposal. Do not add it.

### Decision 144 — Mob Information Inspector (accepted; upstream-mod-first)
- The user accepted this feature.
- Required behavior: when the player aims at a mob, show a compact information card with its name/type, health when legitimately available to the client, and other reliable known characteristics. Clearly omit or mark unavailable data rather than infer hidden server state.
- Before any custom implementation, search for an existing open-source Minecraft Java 1.21.11 Fabric mod that substantially or fully provides this behavior. If a suitable compatible project exists and its license permits integration, reuse its complete implementation and supporting dependencies as an individually toggleable VYRO feature; do not develop a duplicate from scratch.
- Verify source revision, exact license and obligations, dependencies, Fabric/Minecraft compatibility, Android/MojoLauncher behavior, and Russian localization. No import/build/test is claimed.

### Decision 145 — Performance Profiler (accepted; upstream-mod-first)
- The user accepted this feature.
- Required behavior: diagnose client performance using CPU, memory, frame-time, and expensive client-task measurements where available; identify likely bottlenecks and provide a useful report/recommendations. Avoid unsupported attribution of load to individual mods.
- Before custom implementation, search for an existing open-source Minecraft Java 1.21.11 Fabric profiler/diagnostic mod that substantially or fully provides this behavior. Prefer integrating a suitable compatible project as an individually toggleable VYRO feature, including all required supporting code/dependencies, rather than reimplementing it.
- Verify source revision, exact license and obligations, dependencies, Fabric/Minecraft compatibility, Android/MojoLauncher behavior, overhead, and Russian localization. No import/build/test is claimed.

### Decision 146 — Startup Load Optimizer (rejected)
- The user rejected this proposal. Do not add it.

### Decision 147 — Player Tracers (rejected)
- The user rejected this proposal. Do not add it.

### Decision 148 — NoHurtCam (accepted; upstream-mod-first)
- The user accepted this feature.
- Required behavior: disable only the local visual camera hurt/shake effect. Do not alter damage, knockback, server-side mechanics, or other gameplay behavior.
- Before custom implementation, search for an existing open-source Minecraft Java 1.21.11 Fabric mod that provides this exact behavior. If a suitable compatible project exists and its license permits integration, reuse the complete implementation as an individually toggleable VYRO feature rather than writing a duplicate.
- Verify source revision, exact license and obligations, dependencies, Fabric/Minecraft compatibility, Android/MojoLauncher behavior, and Russian localization. No import/build/test is claimed.

## Mandatory upstream-mod-first integration policy (user instruction, 2026-12-25)

- For every accepted VYRO feature, research existing Minecraft mods/projects before considering custom development. Search for open-source projects compatible with the target Minecraft Java 1.21.11 + Fabric environment.
- If a suitable project fully or substantially implements the accepted feature and its license permits the intended integration, prefer reusing/integrating the complete implementation, including required helper classes, resources, hooks, and dependencies. Expose it as a native individually toggleable VYRO feature; do not present it to the user as a separate installed mod or duplicate menu entry.
- Do not implement an accepted feature from scratch merely because the first search did not find a match. Search alternative names, Modrinth/GitHub sources, and relevant upstream projects; document the search and compatibility findings first.
- “Open source” does not mean “license-free.” A project with no explicit license is not automatically free to copy, modify, or redistribute; treat its code as unavailable for reuse unless the author grants permission or a suitable license is established. Prefer permissive licenses where possible, but comply with the actual license (including copyleft obligations) and preserve attribution/copyright notices.
- For each candidate, verify the exact source repository/revision, license file and obligations, target version, loader, dependencies, maintenance/build status, and Android/MojoLauncher compatibility. Do not claim compatibility or integration before testing.
- If no suitable, license-compatible project exists after a reasonable search, report the gap and ask/record the user's decision before proposing custom implementation.
- This is a project-wide rule for all accepted features, not only decisions #144, #145, and #148.

## Audit count update

Decisions #141–#148 are resolved. Accepted: #144, #145, and #148 (3); rejected: #141, #142, #143, #146, and #147 (5). The running count is **80 accepted / 80 target**. This completes the accepted-feature count, but does not mean all features are implemented or that the project itself is finished. The three newly accepted features are decisions/specifications only; upstream source discovery, license review, integration, build, and device testing remain outstanding.

## Upstream mod discovery register — initial candidates (2026-12-25)

Этот реестр связывает найденные сторонние проекты с конкретными функциями VYRO. Назначение проекта в реестре означает только найденного кандидата, а не одобренную интеграцию. Перед переносом обязательно проверить исходный код на точном коммите, лицензию, зависимости, целевую версию, сборку и работу в Android/MojoLauncher.

| Функция VYRO | Найденный проект-кандидат | Лицензия / заявленная совместимость | Предварительная оценка и следующий шаг |
|---|---|---|---|
| #144 Mob Information Inspector | EasyEntityInfo — https://modrinth.com/mod/easyentityinfo | MIT; Fabric; заявлена поддержка Minecraft 1.21.2–1.21.11; клиентский мод | Сильное соответствие: информация о сущности, на которую наведён прицел, включая здоровье и предметы. Проверить исходный репозиторий/точную ревизию, полный состав зависимостей, доступность данных на сервере и совместимость с MojoLauncher. |
| #145 Performance Profiler | Performance Profiler — https://github.com/Fractal420/Performance-Profiler-Mod | MIT; Fabric; проект заявляет поддержку 1.21.11 | Основной кандидат: профилирование/диагностика клиента, отчёты и показатели производительности. Проверить реальный охват CPU/frame time/memory, корректность атрибуции, overhead, точную сборку для 1.21.11 и Android. |
| #145 Performance Profiler | spark — https://modrinth.com/mod/spark | GPL-3.0-only; существует сборка для Fabric 1.21.11 | Альтернативный кандидат для профилирования CPU и памяти. Проверить, насколько его клиентские возможности закрывают требования VYRO; изучить GPLv3-обязательства и возможность встроить нужный интерфейс как модуль VYRO. |
| #145 Performance Profiler | TaskManager — https://modrinth.com/mod/o5oHJO2w | PolyForm-Noncommercial-1.0.0; заявлена поддержка Fabric 1.21.6–1.21.11 | Дополнительный кандидат: заявлены клиентские показатели нагрузки по модам/CPU/GPU и памяти. Лицензия ограничивает коммерческое использование; не интегрировать, пока не проверены полный текст лицензии и соответствие модели распространения VYRO. |
| #148 NoHurtCam | BetterHurtCam — https://modrinth.com/mod/betterhurtcam | MIT; Fabric; заявлена поддержка Minecraft 1.21.11 | Сильное соответствие: отключение визуального эффекта тряски камеры при получении урона. Проверить исходный код, зависимости, точную ревизию и что мод не меняет урон, отбрасывание или серверную механику. |

### Статус первичного поиска

- Кандидаты выше — всё, что найдено в первичном поиске для функций #144, #145 и #148 на данный момент; список не является исчерпывающим аудитом всех 80 принятых функций.
- Для #145 Performance Profiler из GitHub отмечен как основной кандидат для дальнейшей проверки; spark и TaskManager сохранены как альтернативы, а не как решение подключить все три.
- Ни один из перечисленных проектов ещё не импортирован, не собран и не проверен в игре. Наличие страницы/заявленной версии не заменяет проверку исходников и фактическую сборку.
- Все новые находки в следующих поисковых пакетах добавлять сюда с явной привязкой к номеру и названию функции VYRO. Если проект подходит нескольким функциям, перечислять каждую связь отдельно; если совпадение частичное или лицензия/версия не подтверждена — явно отмечать это.

## Clarification — acceptable upstream match strength (2026-12-25)

- A candidate mod does **not** have to be an exact 100% match to be worth recording. The user explicitly allows projects that are a **good/substantial fit** for an accepted VYRO feature.
- Record good-fit candidates as well as exact matches, and map each candidate to the precise VYRO feature number and name. If one mod covers multiple accepted features, create a separate mapping for each feature.
- For every mapping, state what requested behavior is covered, what is missing or different, and whether the gap is small, material, or disqualifying. Do not silently claim full coverage when only part of a feature is supported.
- Prioritize a practical integration candidate with source availability, compatible license, Minecraft Java 1.21.11 + Fabric support, dependencies, and plausible Android/MojoLauncher compatibility. A good functional match still must pass source/license/dependency/build/device checks before integration.
- Keep rejected features excluded from the candidate mapping unless the user explicitly reopens them. Existing accepted duplicates must map to their canonical feature rather than creating duplicate VYRO modules.
- Maintain the feature-to-mod register in this file as research proceeds; do not treat a discovery list as proof of integration or completed testing.

## Upstream mod research — feature mappings, batch 1 (2026-12-25)

**Interpretation:** entries below are research candidates, not approved integrations. “Good fit” means the project's published feature description substantially overlaps the VYRO requirement. Russian localization has not been confirmed unless explicitly stated; VYRO must provide Russian labels/settings/tooltips/messages where the upstream language is not Russian. Exact source revision, full dependency graph, Android/MojoLauncher operation, and integration build still require audit.

### Aoba-first research for Cheats

Primary upstream: https://github.com/Cocolots/Aoba-Client — README states GPL-3.0. The official download page lists an older Minecraft 1.21.11 build but explicitly labels those builds outdated and unsupported; current builds have moved to Minecraft 26.3. Therefore, Aoba is the first source to inspect for the accepted cheat modules, but the exact 1.21.11 source revision and porting effort must be checked before copying. Preserve GPLv3 notices and obligations. The user-selected Aoba-first mapping is:

| VYRO feature | Aoba source candidate | Research status / gap |
|---|---|---|
| #3 Trigger Bot | Aoba TriggerBot | User-confirmed existing VYRO port; audit current source and dependencies only if changes are needed. |
| #6 Reach Display | Aoba Reach | Candidate named in Aoba feature ecosystem; verify exact module source and match with VYRO display behavior. |
| #12 Hitbox Visualizer | Aoba hitbox-related module, if present in target source | Not yet source-confirmed; search exact source tree before considering it found. |
| #30 Anti-Invisibility | Aoba AntiInvis | Explicit user-selected full-module port; verify complete module/dependencies and target revision. |
| #83 Aim Assist / Aim Bot | Aoba Aim Bot | Explicit user-selected complete-section port; verify exact source, dependencies, and license. |
| #88 / #135 Freecam | Aoba Freecam | Aoba documentation previously identified this module; inspect complete camera/input/rendering dependency graph. #135 is a duplicate of the canonical Freecam capability, not a second module. |
| #89 Player ESP | Aoba PlayerESP | Aoba docs/commands previously identified PlayerESP; inspect full render/filter/settings dependency graph. |
| #95 X-Ray | Aoba X-Ray | Explicit user-selected complete-module port; inspect all block-selection and render hooks. |
| #104 Fullbright | Aoba Fullbright | Candidate from the previously recorded proposal; exact source module/revision still to verify. |
| #108 Trajectory Preview | Aoba Trajectory | Candidate from the previously recorded proposal; inspect prediction logic and target-version hooks. |
| #128 Auto Fish | Aoba AutoFish | Explicit user-selected complete-module port; audit existing VYRO implementation first and avoid duplicate registrations. |
| #138 Target Information HUD | Aoba target/player information module, if the prior selected module is present | Exact upstream identity is still unresolved; do not assume it is the same as Mob Information Inspector. |
| #140 Reach Display | Same canonical feature as #6 | Duplicate confirmation only; do not create a second module. |

### Other good-fit candidates found

| VYRO feature | Candidate project | License / target evidence | Fit, gaps, and next check |
|---|---|---|---|
| #1 FPS Counter | Magic HUD — https://modrinth.com/project/magic-hud | MIT; Fabric 1.21.6–1.21.11 | Good fit for lightweight FPS widget; inspect source and Russian localization. Existing VYRO counter already exists, so compare/repair rather than duplicate. |
| #1 FPS Counter; #5 Potion Tracker; #14 Armor Status; #16 Coordinates HUD; #17 Direction HUD; #22 Frame Time Display; #23 RAM Monitor; #38 Keystrokes HUD | EvergreenHUD — https://modrinth.com/mod/1yIQcc2b | GPL-3.0 with Minecraft Linking Exception; Fabric 1.21.10–1.21.11; needs OneConfig, Fabric Language Kotlin, Fabric API | Broad feature coverage. Good reference/candidate, but OneConfig and extra dependencies may be heavy for Android/MojoLauncher. Audit GPL terms and mobile dependency cost before integration. |
| #5 Potion Tracker; #14 Armor Status; #16 Coordinates HUD; #23 RAM Monitor; #38 Keystrokes HUD | Eltra's HUD — https://modrinth.com/project/i5OngQ29 | MIT; Fabric 1.21.4–1.21.11; client-side | Good multi-widget HUD candidate. Verify source, actual module coverage, dependencies, and mobile input/layout behavior. |
| #5 Potion Tracker; #14 Armor Status; #49 Item Durability Percentage; #70 Durability Numbers; #58 Effect Expiration Warning | DuraHUD — https://modrinth.com/mod/durahud | MIT; Fabric 1.21.11; English and Turkish translations listed | Strong fit for durability/effect timers and inventory potion counts. It does not by itself cover every requested armor/tooltip interaction; inspect source and add Russian localization. |
| #14 Armor Status; #15 Durability Warning; #130 Armor Durability HUD | Armor HUD — https://modrinth.com/mod/armor-hud | MIT; Fabric 1.21.11; client-side | Strong fit for armor durability and pre-break warnings. Consolidate with existing Armor Status; do not add duplicate HUDs. |
| #51 Container Preview | Shulker Box Tooltip — https://modrinth.com/mod/shulkerboxtooltip | MIT; Fabric 1.21.11; client-side; Fabric API required | Strong fit: shulker and other supported container previews; latest 1.21.11 release adds generic container component preview. Inspect full source/dependencies and translate UI to Russian. |
| #52 Better Tooltips | Held Item Tooltips — https://modrinth.com/mod/held-item-tooltips | MPL-2.0; Fabric 1.21.7–1.21.11; requires Puzzles Lib, Fabric API and Forge Config API Port | Strong fit for enchantments, durability, potion effects, attributes, container contents and customizable item details. Audit MPL obligations and dependencies; Russian localization required. |
| #59 Compass and Waypoint Navigation; #4 Waypoints; #11 Death Markers | Waydot — https://modrinth.com/mod/waydot | Waydot Source Available License 1.0; Fabric 1.21.11 | Good waypoint feature fit with tags, holograms, import/export and backups. Its custom source-available license is not automatically an OSI open-source license; inspect permissions before reuse. Death-marker behavior still needs separate verification. |
| #45 Chat Timestamps | Chat Utilities — https://modrinth.com/project/chat-utilities | MIT; Fabric 1.21.10–1.21.11; client-side | Strong fit for timestamp format/color/position; also includes chat tabs/windows and filters. Search function not established; do not map it to #67 Chat Search without source confirmation. |
| #104 Fullbright; #110 No Fog | No Fog + FullBright — https://modrinth.com/mod/no-fog-plus-fullbright | LGPL-3.0-only; Fabric 1.21.4–1.21.11; client-side | Strong fit for both separate visual capabilities. Verify settings granularity and LGPL obligations; translate settings to Russian. |
| #39 Zoom | Scope — https://modrinth.com/mod/scope | MIT; Fabric 1.21.11; client-side | Good fit for hold/toggle zoom and configurable behavior; inspect exact source and keybind handling. |
| #39 Zoom | ZoomX — https://modrinth.com/mod/zoomx | MIT; Fabric 1.21.4–1.21.11; Fabric | Alternative lightweight candidate; compare code size, dependencies, and Sodium behavior with Scope. |
| #97 Block Placement Preview | Blocks Previewer — https://modrinth.com/mod/blocks-previewer | MIT; Fabric 1.21.10–1.21.11; client-side | Good fit for previewing block orientation before placement. It may not provide every placement ghost/position adjustment requested; inspect source and compare with Build Better. |
| #97 Block Placement Preview | Build Better — https://modrinth.com/project/build-better | MIT; Fabric 1.21.1–1.21.11 | Stronger placement preview/adjustment candidate, including orientation and precise nudging. Verify server interaction, source, and dependency graph. |
| #98 Inventory Full Alert | StatusHud — https://modrinth.com/project/satushudinv | CC0-1.0; Fabric 1.21.11 | Partial fit: displays free inventory slots and related status, but an alert threshold/notification behavior is not confirmed. |
| #103 Effortless Building | Effortless Building — https://modrinth.com/mod/effortless-building | LGPL-3.0-only; Fabric 1.21.11 | Strong confirmed candidate for Survival shape/region building, mirrors, arrays and randomizer. Verify exact source revision and server-side requirements. |
| #109 Auto Respawn | PvPClient — previously named in decision #109 | MIT was recorded in the decision log; exact project/release URL not yet revalidated | Candidate only; re-find exact upstream project and verify 1.21.11/Fabric support before counting as a match. |
| #115 Background FPS Manager | Dynamic FPS — https://modrinth.com/mod/dynamic-fps | MIT; Fabric 1.21.11 | Strong fit for background/unfocused FPS behavior. Verify Android/MojoLauncher focus semantics and source integration. |
| #81 Memory Footprint Optimizer | FerriteCore — https://modrinth.com/mod/ferrite-core | MIT; Fabric 1.21.3–1.21.11 | Strong memory optimization candidate, but measure on target device and inspect whether all transformations are suitable for client-only integration. |
| #85 Smart Block Entity Render Distance | No confirmed candidate in this batch | — | Keep searching. Do not equate general Entity Culling with configurable per-block-entity render distance. |
| #126 Spawner Activation Visualizer | SpawnerHUD — https://modrinth.com/mod/spawnerhud | MIT; Fabric 1.21.8–1.21.11 | Partial fit only: reads the displayed mob type from a spawner; it does not implement the requested activation-range/area visualizer. Continue searching; if no better match exists, this function remains a custom-development candidate. |
| #145 Performance Profiler | Performance Profiler — https://github.com/Fractal420/Performance-Profiler-Mod | MIT; project states Fabric 1.21.11 support | Primary candidate from initial research; verify actual CPU/frame-time/memory coverage, dependencies, Android support and source revision. |
| #145 Performance Profiler | TaskManager — https://modrinth.com/mod/o5oHJO2w | PolyForm-Noncommercial-1.0.0; Fabric 1.21.6–1.21.11 | Good profiling coverage, but non-commercial restriction must be reviewed against VYRO's intended distribution; do not integrate unless permitted. |
| #145 Performance Profiler | spark — https://modrinth.com/mod/spark | GPL-3.0-only; Fabric release for 1.21.11 | Alternative CPU/memory profiling candidate; verify client-side measurements and GPL obligations. |
| #148 NoHurtCam | BetterHurtCam — https://modrinth.com/mod/betterhurtcam | MIT; Fabric 1.21.11 | Strong exact-behavior candidate; verify source and ensure only local camera shake is affected. |

### Candidates explicitly not accepted as open-source reuse yet

- OFF Client is ARR, so its existence does not satisfy the user's open-source-source-reuse requirement.
- InventoryHUD+ is ARR; do not reuse its code under the current policy.
- DeathLogPlus is ARR; it is not an approved source-reuse candidate for Death Markers.
- Entity Culling uses a custom protective license; do not assume it permits source integration. Inspect exact terms separately.
- Waydot's custom Source Available License must be reviewed; source visibility alone does not establish open-source reuse rights.

### Research boundaries and next work

- This batch covers only candidates found in this search pass; it is not a completed search for all accepted VYRO functions.
- A candidate is not marked “found/ready” until its actual source repository, exact commit/release, license text, dependencies, Fabric 1.21.11 build, and Android/MojoLauncher behavior have been checked.
- The Aoba 1.21.11 binaries are labelled outdated/unsupported by Aoba's official download page. Treat Aoba as the first source to inspect, but do not assume a current 1.21.11-ready source tree exists.
- For every feature still lacking a suitable open-source implementation after the full search, record “custom VYRO implementation required” with the searches performed and reason; do not prematurely label it missing after one search.



## Upstream mod research — feature mappings, batch 2 (2026-12-25)

**Scope:** this pass covers accepted non-combat features #47, #56, #57, #67, #84 (conditional), and #85. These are discovery candidates only; no source has been imported, built, or tested on Android. User-facing text must be Russian. Preserve each feature's existing VYRO specification, especially user-selected keybind requirements.

| VYRO feature | Candidate project | License / target evidence | Fit, gaps, and next check |
|---|---|---|---|
| #47 Inventory Lock | LockSlot — https://modrinth.com/mod/lockslot | MIT; Fabric client-side; Minecraft 1.21.11; release notes list English and Russian localization | Strong match: individual hotbar/inventory slot locks, multiple protection modes, protected item types, intentional-drop shortcut. Russian is already listed upstream. Inspect exact source/revision, verify all drop paths and interactions, dependencies/config UI, and whether the code can be embedded as a VYRO module without exposing a separate mod. |
| #47 Inventory Lock | Drop Prevent — https://modrinth.com/project/drop-prevent | MIT; Fabric client-side; Minecraft 1.21.11; Fabric API + Mod Menu | Alternative partial match: selected hotbar/inventory slots protected from normal drop actions, with optional warning. Less configurable than LockSlot; compare source size and dependency footprint. |
| #56 Food Effects Display | AppleSkin — https://modrinth.com/mod/appleskin | Unlicense; Fabric 1.21.11 release; client-side, optional server component | Strong candidate for food values, saturation/exhaustion HUD, held-food preview, and food tooltips. Important limitation: accurate saturation/exhaustion values require the mod on the server to synchronize them; do not promise exact server values on client-only installations. Check Unlicense terms, source structure, and whether only the required feature subset can be embedded cleanly. |
| #56 Food Effects Display | eXc BetterInfo — https://modrinth.com/mod/exc-betterinfo/ | MIT; Fabric client-side; Minecraft 1.21.11 | Partial alternative: client-only food saturation display, held-food preview, food tooltips, and effect timers. Effect timers overlap the separately specified #58 and must not create a duplicate always-visible potion list. Verify actual nutrition coverage and source/dependencies. |
| #57 Coordinates Copy | CoordsClip — https://modrinth.com/project/coordsclip | MIT; Fabric client-side; Minecraft 1.21.8–1.21.11; Fabric API | Strong functional match for clipboard copy in plain XYZ or command format, with actionbar confirmation. VYRO requirement says no default keybind; remove/leave the upstream default unassigned and expose a user-configurable VYRO binding. Check Android clipboard behavior and screen/key capture. |
| #57 Coordinates Copy | QuickCords — https://modrinth.com/project/quickcords | MIT; Fabric client-side; Minecraft 1.21.8–1.21.11; Fabric API | Alternative: single-key coordinate copy and optional actionbar confirmation. Same required change: no default keybind in VYRO. |
| #67 Chat Search | ChattingEnthusiast — https://modrinth.com/mod/lFPFkoWc | GPL-3.0-only; Fabric client-side; Minecraft 1.21.9–1.21.11 | Strong match: searches chat messages and jumps to results; also provides extended chat history and persistence. Audit GPLv3 obligations and whether its broader chat replacement can be reduced to the search feature without changing behavior. Russian localization required if not already present. |
| #67 Chat Search | [AdvancedChatLog] Simply Updated — https://modrinth.com/mod/advancedchatlog-simply-updated | MPL-2.0; Fabric client-side; Minecraft 1.21.11 release listed | Strong alternative for searching extended chat history (literal, regex, case-insensitive), with persistent history. Requires AdvancedChatCore Simply Updated; audit both repositories, exact compatible versions, MPL obligations, and Android storage behavior. |
| #84 Adaptive Render Resolution (conditional only) | RenderScale — https://modrinth.com/mod/renderscale | MIT; Fabric client-side; Minecraft 1.21.4–1.21.11 | Promising candidate: configurable internal render scale separate from UI; project information also describes dynamic scaling toward a target FPS and FSR 1 support on 1.21.11. This is not yet a pass of the user's acceptance gate: verify the exact 1.21.11 source/release, whether dynamic scaling is present in that release, Sodium/Iris compatibility, Android GPU/OpenGL support, and stability/performance on MojoLauncher. Do not start a custom implementation if this fails. |
| #84 Adaptive Render Resolution (conditional only) | Better Resolution — https://modrinth.com/mod/better-resolution | ARR; Fabric client-side; Minecraft 1.21.11 | Functionally relevant but source-reuse eligibility is not established because the listed license is ARR. Do not integrate or copy code unless explicit reuse permission is established. |
| #85 Smart Block Entity Render Distance | Block Entity Render Distance — https://modrinth.com/mod/XFFWVlUE | MIT; Fabric/Quilt client-side; Minecraft 1.21.10–1.21.11 | Strong match: configurable rendering distance for block entities such as chests, signs, and banners. Check whether per-type limits are supported in the exact source, how it treats interaction-critical objects, renderer compatibility, and visual pop-in on Android. |

### Batch 2 conclusions and audit status

- Best current candidates to inspect first: LockSlot for #47, AppleSkin for #56, CoordsClip for #57, ChattingEnthusiast for #67, RenderScale for conditional #84, and Block Entity Render Distance for #85.
- #84 remains conditional and is not counted as an accepted feature unless the existing implementation passes the user's compatibility and integration gate. If no suitable ready-made implementation passes, reject the proposal rather than writing it from scratch.
- For #56, the server synchronization requirement of AppleSkin is a material limitation on multiplayer servers where the server does not install/support it. A client-only fallback candidate exists, but its exact data coverage must be verified.
- No project in this batch has been approved for import. Exact source commit, full license text, dependency graph, target-version build, Russian UI, and Android/MojoLauncher testing remain outstanding.


## Upstream mod research — feature mappings, batch 3 (2026-12-25)

**User's explicit source-code requirement:** only consider projects whose source is publicly accessible and whose license actually permits copying/modifying and redistributing the relevant code. A Modrinth/CurseForge page, downloadable JAR, or a visible source link alone is not sufficient. Record the exact license; do not treat ARR, custom restrictive terms, or an unclear license as open-source reuse permission. Prefer MIT/BSD/Apache/CC0 or compatible copyleft with all obligations satisfied. Source JARs are useful but must be matched to the exact upstream release/revision.

| VYRO feature | Candidate project | License / target evidence | Fit, gaps, and next check |
|---|---|---|---|
| #60 Block Counter | Item Counter — https://modrinth.com/mod/item-counter-einfachalex124 | CC0-1.0; Fabric client-side; Minecraft 1.21.11 | Good fit for tracking user-selected item counts in the inventory/HUD; includes hotbar, inventory, offhand, and nested shulker/bundle contents. VYRO asks for a selected block type specifically, so filter the selection to blocks and simplify the UI. CC0 is compatible with source reuse; verify canonical source repository, exact 1.21.11 source, and Android layout/input. |
| #68 Item Visual Customizer | ItemViz — https://modrinth.com/mod/itemviz | MIT; Fabric client-side; Minecraft 1.21.11 | Strong match: per-item size and X/Y offset customization for both first-person held items and inventory rendering, with in-game editor. Inspect source/revision, mixins, dependencies, and mobile editor behavior; translate all UI to Russian. |
| #68 Item Visual Customizer | C.I.M.I.H. — https://modrinth.com/project/FdIfpRbG | MIT; Fabric client-side; Minecraft 1.21.7–1.21.11 | Alternative for first-person held-item position, rotation, scale, and swing animation. It does not clearly cover inventory-slot rendering, so ItemViz is the closer complete candidate for VYRO's combined requirement. |
| #68 Item Visual Customizer | View Model Customizer — https://modrinth.com/mod/viewmodel-customizer | MIT; Fabric client-side; Minecraft 1.21.11 | Additional alternative for first-person item movement/rotation/scale and animation profiles; does not establish inventory item rendering support. Compare source complexity only if ItemViz has mobile or integration blockers. |
| #70 Durability Numbers | Show Durability — https://modrinth.com/project/show-durability | MIT; Fabric client-side; Minecraft 1.21.11; sources JAR listed for 1.1.3 | Strong exact match: numeric durability displayed directly on inventory/hotbar items. Fabric API required. Verify source JAR corresponds to exact release, overlay positioning/readability, Russian keybind/category strings, and compatibility with #49/#14/#130 so there is one consolidated durability renderer rather than duplicate overlays. |
| #96 Dynamic Lights | iammojogo's Dynamic Lighting — https://modrinth.com/mod/iammojogos-dynamic-lighting | MIT; Fabric; Minecraft 1.21.11 | Promising candidate: held/offhand items, dropped items, and supported entities emit dynamic light. Project description says full functionality requires both client and server; verify what actually works on an ordinary multiplayer server without server installation and whether the client-only subset meets VYRO's specification. Verify source repository and current maintenance before integration. |
| #96 Dynamic Lights | LambDynamicLights — https://github.com/LambdAurora/LambDynamicLights | Public source repository; Modrinth lists a custom “Lambda License”; Fabric 1.21.11 release exists | Functionally strong and mature, but the listed custom license is not automatically an OSI-approved open-source license. Do not copy/relicense it until the exact LICENSE text is reviewed and confirms the required rights. Keep as a research reference, not an approved source-reuse candidate for now. |
| #101 Architect's Measuring Tool | Architect's Measuring Tape — https://modrinth.com/mod/architectsmeasuringtape | MIT; Fabric client-side; Minecraft 1.21.10–1.21.11 | Strong match: select world points/blocks, create 3D measurement regions, display edge dimensions, count/visualize shapes, and provide shape modes. Verify exact source and ensure the VYRO integration uses measurement/visualization only; no block placement or world-edit behavior is needed. Adapt radial controls for touch/mobile. |
| #123 Adaptive Frame Pacing | Stable FPS — https://modrinth.com/mod/stablefps-xyz | MIT; Fabric; Minecraft 1.21.11; project states Sodium compatibility | Partial but useful candidate: improves vanilla FPS limiter timing/frame pacing. It does not itself establish VYRO's full adaptive policy that selects a cap based on measured stability/refresh rate. Inspect source and isolate only the compatible frame-pacing mechanism; desktop-specific input-thread changes may be unsuitable on Android. |
| #123 Adaptive Frame Pacing | FramePacer — https://modrinth.com/mod/framepacer | MIT; lists broad Fabric version support including 1.21.x | Alternative frame limiter algorithm focused on stable capped FPS. Exact 1.21.11 build and Android behavior need source-level verification. It is not a complete adaptive cap selector by itself. |
| #126 Spawner Activation Visualizer | Spawn Radar — https://modrinth.com/mod/spawn-radar | MIT; Fabric; Minecraft 1.21.10–1.21.11; client and server | Strong partial candidate: scans vanilla spawners, groups them by activation ranges, and can display spawn/mob-cap volumes. Gaps: it is oriented around spawner clusters/farms and scan commands, not necessarily a simple live per-spawner activation-zone visualizer around the player. Verify source, server requirements, data accuracy, and whether its visualization can be embedded without the unrelated farm-management UI. |
| #131 Chunk Loading Optimizer | SeamlessChunks — https://modrinth.com/mod/schunks | MIT; Fabric; Minecraft 1.21.1–1.21.11; client and server; beta | Partial candidate only: prioritizes chunks by view direction/predicted movement and adapts server chunk-send scheduling. Main gains require server installation; client features and worker-pool behavior need exact source inspection. This is not yet a verified client-only replacement for VYRO's client chunk-processing queue optimizer. Test compatibility with Sodium and all Optimization modules; do not assume the server-side scheduler can be copied into a client mod. |
| #132 Memory Leak Watchdog | No suitable exact source candidate confirmed in this pass | — | No verified 1.21.11 Fabric project found that safely monitors sustained client memory growth and distinguishes leaks from normal GC/allocation behavior. Keep as a likely custom VYRO diagnostics implementation unless a later source search finds a substantial match. Do not use aggressive forced GC or automatic resource unloading. |

### Batch 3 conclusions and source eligibility

- Best current candidates for deeper source audit: Item Counter (#60), ItemViz (#68), Show Durability (#70), Architect's Measuring Tape (#101), and Spawn Radar (#126).
- #96 has an MIT candidate, but its server-install requirement must be tested. LambDynamicLights has public source but a custom Lambda License; it is **not** approved for copying until the exact license terms establish permission.
- #123 has reusable frame-pacing candidates, but neither result proves the complete adaptive cap-selection behavior requested by VYRO.
- #131 SeamlessChunks is only a partial server/network scheduling candidate; it does not prove a client-only chunk processing optimizer.
- #132 remains a custom-development candidate pending further search.
- No source has been imported, built, or tested on Android in this batch. Each exact source revision, full dependency graph, license obligations, and mobile compatibility remain to be audited.


## Upstream mod research — feature mappings, batch 4 (2026-12-25)

**Scope:** this pass records further source-discovery results for accepted features. Candidates are not approved integrations. Public source and a permissive/compatible license are required; exact revision, full dependency graph, Android/MojoLauncher behavior, and VYRO embedding still need review.

| VYRO feature | Candidate project | License / target evidence | Fit, gaps, and next check |
|---|---|---|---|
| #102 Survival Region Builder | Survival Builder — https://www.curseforge.com/minecraft/mc-mods/survival-builder | Project description identifies Fabric 1.20.1; source/license and a 1.21.11 build were not established in this pass | Close functional match for selecting a 3D region, choosing inventory blocks, previewing and placing them in Survival while consuming real materials. The surfaced target is 1.20.1, so it is not an eligible 1.21.11 source yet. Continue searching for a maintained 1.21.11 source/port; do not copy or port without confirming source availability, license, dependencies, and server constraints. |
| #109 Auto Respawn | Cobblestone Helper Mod — https://github.com/JandBDavenport/Cobblestone-Helper-Mod | Public GitHub source; GPL-3.0; repository describes a Fabric client-side mod for Minecraft 1.21.11 | Partial candidate: includes configurable delayed Auto Respawn, disabled by default. However, the project is tailored to one named server and contains unrelated server-specific features. Inspect only the isolated respawn code and its dependencies; comply with GPL-3.0 if reuse is considered. It is not yet approved for VYRO integration. |
| #116 Smart Texture Memory Manager | Optis — https://modrinth.com/project/optis | Modrinth lists MIT, Fabric client-side, Minecraft 1.21.11; its description claims Sodium/Iris/ImmediatelyFast test coverage | Strong functional candidate: texture-use tracking, VRAM budget, texture residency management, asynchronous restoration, debug overlay, and protection for critical/atlas textures. Important gate: this pass did not establish the canonical source repository/revision or exact source-to-release correspondence. Do not copy based on the Modrinth page alone. Locate and inspect the actual source and license file, then validate GPU API support and resource lifecycle on Android/MojoLauncher. |
| #122 Hit Confirmation Indicator | No suitable source candidate confirmed in this pass | — | Searches did not establish a public, license-compatible Fabric 1.21.11 project that reliably distinguishes a registered hit from an attack attempt and supplies the requested visual indicator plus configurable distinctive sound. Continue searching for exact event semantics; otherwise record the gap before any custom implementation decision. |
| #126 Spawner Activation Visualizer | Spawn Radar — https://modrinth.com/mod/spawn-radar | Modrinth lists MIT; Fabric client-side; Minecraft 1.21.10–1.21.11; source link is provided | Strong partial candidate: scans vanilla spawners, groups them by activation ranges, displays clusters, and can show spawn/mob-cap volumes and activation-region information. Its workflow is scan/farm oriented rather than a minimal live visualizer for one targeted spawner. Inspect the source and isolate only the activation-zone and player-position visualization; avoid unrelated farm/teleport controls. |
| #128 Auto Fish | AutoFish for Everyone — https://github.com/North-West-Wind/AutoFish | Public GitHub source; GPL-3.0; Gradle properties list Fabric 1.21.11 among configured versions | Alternative source candidate only. It establishes a public GPL-3.0 AutoFish codebase and a 1.21.11 build target, but it does not establish parity with the complete Aoba Auto Fish module requested by the user. The preferred source remains the exact Aoba module and its required supporting classes/dependencies. Compare full behavior and source revisions before considering this alternative; preserve GPL obligations and do not duplicate the existing VYRO module. |

### Batch 4 conclusions and status

- #116 Optis is the strongest new Optimization lead, but its canonical source repository and exact release-to-source mapping remain unverified. It is not yet eligible for copying.
- #126 Spawn Radar is a strong partial match with MIT and a source link; inspect the exact repository and trim the integration scope to activation visualization only.
- #109 has a public GPL-3.0 1.21.11 client mod containing configurable Auto Respawn, but its server-specific design makes it a partial candidate.
- #128 has a separate public GPL-3.0 AutoFish source with 1.21.11 configured, but it is not a substitute for the requested complete Aoba module until feature parity is checked.
- #102 still lacks a verified 1.21.11-compatible open-source source candidate; the surfaced Survival Builder description targets 1.20.1.
- #122 remains without a verified source match in this pass.
- No source was imported, built, or tested on Android. No feature is marked implemented or integration-ready by this research batch.


## Upstream mod research — feature mappings, batch 5 (2026-12-25)

**Scope:** this pass verifies additional accepted functions against public repositories, exact Minecraft/Fabric version claims, and explicit licenses. A Modrinth project page alone is not treated as proof of a copyable source repository. No code has been imported or tested on Android.

| VYRO feature | Candidate project | License / target evidence | Fit, gaps, and next check |
|---|---|---|---|
| #135 Freecam | Freecam — https://github.com/MinecraftFreecam/Freecam | Public GitHub source; MIT; Modrinth release 1.5.1 for Minecraft 1.21.11 Fabric, client-side | Strong match for detached camera, configurable horizontal/vertical speed, and restoring the original player position. README warns multiplayer servers may consider it cheating and notes that server detection is possible; VYRO must not describe it as undetectable or safe from bans. For VYRO, keep interactions disabled by default, do not port server-interaction options, and test camera/player restoration, disconnects, dimensions, and mobile controls. Translate UI to Russian. Source and license are verified at repository level; exact release commit still needs pinning. |
| #136 Auto Tool | Toolbot — https://modrinth.com/mod/toolbot | Modrinth lists MIT, Fabric client-side, Minecraft 1.21.11; this pass did not establish a canonical source repository link | Functional match for switching to the appropriate block-breaking tool and switching back. It remains a discovery lead, not an approved source-reuse candidate until the author’s actual source repository and LICENSE file are located and the exact 1.21.11 source is verified. Keep VYRO scope strictly to block mining; exclude weapon/combat switching. |
| #136 Auto Tool | iammojogo's Auto Switch Tool — https://modrinth.com/mod/iammojogos-auto-switch-tool | Modrinth lists MIT and Minecraft 1.21.11, but describes full functionality as requiring both client and server | Partial candidate: block-mining tool switching is present, but the project also switches to a sword against hostiles and needs server installation for full behavior. Do not port combat switching. Verify canonical source and whether a client-only block-mining subset works on ordinary servers before considering reuse. |
| #144 Mob Information Inspector | easyentityinfo — https://github.com/KacovDev/easyentityinfo | Public GitHub source with MIT LICENSE; Modrinth release lists Fabric client-side and Minecraft 1.21.2–1.21.11 | Strong match: customizable HUD for the entity under the crosshair, including health and held items. VYRO must restrict the feature to the accepted mob-inspection scope, show only values legitimately available to the client, and avoid treating inferred/hidden server data as fact. Inspect the small upstream repository, exact commit and dependencies; translate all UI into Russian. |
| #145 Performance Profiler | Performance Profiler — https://github.com/Fractal420/Performance-Profiler-Mod | Public GitHub source; MIT LICENSE; README documents a client-side Fabric build for 1.21.11 using Java 21 | Strong candidate: statistical client-thread sampler with per-mod attribution, entity/particle/chunk counters, memory and GC statistics, graphics options dump, loaded-mod list, lightweight HUD, and saved reports. Important caveat: per-mod attribution is based on sampled client-thread time and must be presented as an estimate, not definitive proof of causation. Pin exact commit; inspect sampling overhead and Android file/report handling; localize UI and report labels. |
| #116 Smart Texture Memory Manager | Optis — https://modrinth.com/project/optis | Modrinth metadata lists MIT, Fabric client-side, Minecraft 1.21.11; no canonical project source repository was verified in this pass | Strong functional description: texture tracking, configurable VRAM budget, residency management, asynchronous restoration, debug overlay, and protection for critical/atlas textures. However, the page's general Modrinth footer link is not the mod's source repository. Keep as an unverified lead only; do not copy code until the author source link, exact revision, and LICENSE file are established. Android GPU/OpenGL and Sodium/Iris lifecycle testing remain mandatory. |
| #122 Hit Confirmation Indicator | HitMarkerEnhanced — https://modrinth.com/mod/hitmarkerenhanced | Modrinth lists MIT, Fabric/Quilt and 1.21.x; exact 1.21.11 build and canonical source repository not established here | Partial functional match only: a visual marker and optional sound are described for confirmed projectile hits (arrows, eggs, tridents). It does not establish melee hit confirmation or the full requested event coverage; the source repository must also be verified. Do not use it as a complete replacement. |
| #122 Hit Confirmation Indicator | BetterHitSounds — https://github.com/Hardik-Verma/BetterHitSounds | Public GitHub source; CC0-1.0; README describes Fabric client-side Minecraft 1.21.11 | Audio-only partial candidate: custom sounds for player/mob, normal/combo/critical categories, presets and imported sounds. Its stated trigger is attacking entities, which does not prove a server-confirmed hit event. Do not wire it to attack attempts and call them confirmed hits; inspect event semantics before any reuse. |
| #132 Memory Leak Watchdog | MemoryLeakFix — https://github.com/FxMorin/MemoryLeakFix | Public GitHub source; LGPL-2.1; author explicitly says merging into clients/other mods requires permission | Not eligible for direct integration without author permission. It fixes known Minecraft memory leaks rather than monitoring memory trends or detecting suspected leaks, so it is not a functional match for VYRO's watchdog. Keep as background reference only; no copying. |
| #131 Chunk Loading Optimizer | SeamlessChunks — https://modrinth.com/mod/schunks | Modrinth lists MIT, Fabric 1.21.1–1.21.11, client and server; exact source repository/revision not verified in this pass | Still only a partial server/network chunk-send scheduler. It does not establish a client-only optimizer for VYRO's local chunk-processing queue. Do not integrate the server scheduler as if it were client queue management; continue source discovery. |
| #102 Survival Region Builder | No qualifying 1.21.11 source confirmed | Previously surfaced Survival Builder description targets Fabric 1.20.1; no matching 1.21.11 source/license was verified in this pass | Keep unresolved. The intended behavior requires real inventory blocks to be consumed and normal server placement rules to remain in force. Do not port the 1.20.1 project without source/license and version compatibility review. |

### Batch 5 conclusions and source eligibility

- **Best source-verified candidates:** Freecam (#135), easyentityinfo (#144), and Performance Profiler (#145). Their public repositories and explicit MIT licenses were verified. They still require exact commit pinning, dependency review, Russian localization, and Android/MojoLauncher testing.
- **#136 Auto Tool:** Toolbot is functionally close, but its source repository was not verified. Keep it as a lead, not approved copyable code. Restrict any eventual integration to block-mining tools.
- **#116 Optis:** promising function and MIT metadata, but the actual mod source repository and license file remain unverified. No copying yet.
- **#122 Hit Confirmation:** available candidates are partial; neither verified candidate establishes the full confirmed-hit semantics for all supported hit types.
- **#132 Memory Leak Watchdog:** MemoryLeakFix is not a watchdog and its author prohibits merging without permission. No suitable source match confirmed.
- **#131 and #102:** no qualifying client-side 1.21.11 source match confirmed in this pass.
- No code was imported, modified, built, or tested. No feature is claimed to be implemented or integration-ready.


## Upstream mod research — feature mappings, batch 6 (2026-12-25)

**Scope:** this pass rechecks the remaining candidate leads and confirms an exact 1.21.11 source repository for #148. Source artifacts are distinguished from canonical repositories; an available sources JAR is not treated as inspected source until its contents and license notices are reviewed.

| VYRO feature | Candidate project | License / target evidence | Fit, gaps, and next check |
|---|---|---|---|
| #148 NoHurtCam | BetterHurtCam — https://github.com/uku3lig/betterhurtcam | Public GitHub repository; explicit MIT license; Modrinth release 1.12.0+mc1.21.11 is Fabric client-side; Fabric API required, Mod Menu optional | Strong exact match for disabling local hurt-camera bobbing and adjusting its intensity. Repository contains common and Fabric source sets. For VYRO, reuse only the local camera effect; preserve the requirement not to change damage, knockback, or server mechanics. Pin the exact source commit corresponding to the 1.21.11 release, inspect mixins/dependencies, and localize settings. This is a source-verified candidate, not an imported implementation. |
| #136 Auto Tool | Toolbot 1.0.8 — https://modrinth.com/mod/toolbot/version/1.0.8 | Modrinth lists MIT and Fabric client-side 1.21.11; Fabric API required; Mod Menu optional. The exact release page lists a 7.58 KiB `toolbot-1.0.8-sources.jar` artifact | Strong functional match for selecting the correct block-breaking tool and switching back. This materially improves source availability: an exact-version source JAR is published. However, the artifact is labelled with an unknown file type and was not inspected in this pass; no canonical GitHub repository or embedded LICENSE file was verified. Treat as a source-artifact candidate, not yet approved for copying. Next inspect the JAR contents, source completeness, copyright/license notices, and exact mapping to the MIT-licensed release. Keep integration limited to block mining. |
| #122 Hit Confirmation Indicator | HitMarkerEnhanced 1.0.1-1.21.11 — https://modrinth.com/mod/hitmarkerenhanced/version/1.0.1-1.21.11 | Modrinth lists MIT; exact Fabric/Quilt client-side Minecraft 1.21.11 release confirmed | Partial match: the documented hit marker is for confirmed hits on mobs/players using throwable projectiles such as arrows, eggs, and tridents, with selectable visual styles and sound toggle. It does not cover ordinary melee hit confirmation or prove the full event coverage and distinctive custom sound requested by VYRO. No canonical source repository link was confirmed in this pass. Keep as a limited candidate only; do not treat it as a complete replacement. |
| #116 Smart Texture Memory Manager | Optis — https://modrinth.com/mod/optis | Modrinth lists MIT, Fabric client-side 1.21.11, and required Fabric API. Its project description claims texture tracking, configurable VRAM budget, residency management, asynchronous restoration, debug overlay, and protection for critical/atlas textures | The current project page still does not expose a verified canonical source repository link or exact source revision in the inspected page. The MIT metadata and functional description are not enough to establish copyable source. Keep as an unverified lead; do not copy the binary or infer source availability. |
| #102 Survival Region Builder | No qualifying source found in this pass | The previously identified Survival Builder remains a 1.20.1 description; no public 1.21.11 Fabric source/license match was established | Still unresolved. Preserve Survival constraints: real inventory blocks must be consumed, and placement remains subject to server permissions/protection. Continue searching for a maintained 1.21.11 source project before considering a port. |
| #132 Memory Leak Watchdog | No suitable source found in this pass | MemoryLeakFix remains a separate leak-fixing project, not a leak-monitoring watchdog; author permission is required for merging | No verified 1.21.11 Fabric source candidate currently meets the required monitoring behavior (trend history, suspected-leak warning, distinction from normal GC/allocation). Keep unresolved; do not substitute a leak patcher for diagnostics. |
| #131 Chunk Loading Optimizer | No suitable client-only source found in this pass | SeamlessChunks remains a partial client/server chunk-send scheduler; exact source/revision and client queue behavior remain unverified | No confirmed source candidate for the required local chunk-processing queue prioritization. Keep unresolved; do not misrepresent server-side chunk transmission scheduling as a client-side queue optimizer. |

### Batch 6 conclusions and status

- #148 BetterHurtCam is now a source-verified MIT candidate with an exact 1.21.11 Fabric client release and a public repository. It remains pending exact commit pinning, source integration review, and Android testing.
- #136 Toolbot publishes an exact 1.21.11 sources JAR under an MIT-listed release, but the archive contents and license notices were not inspected. It is not yet approved for copying.
- #122 HitMarkerEnhanced confirms a 1.21.11 partial implementation for projectile hits only; it does not satisfy full VYRO hit-confirmation scope.
- #116 Optis still lacks a verified source repository/revision in the inspected project page despite its MIT metadata and detailed feature claims.
- #102, #131, and #132 remain unresolved after this pass.
- No source was imported, modified, built, or tested on Android. No feature is claimed to be implemented or integration-ready.


## Upstream mod research — feature mappings, batch 7 (2026-12-25)

**Scope:** this pass inspected public source repositories, license files, version-specific branches, and relevant implementation paths. A public source repository is necessary but not sufficient: each candidate still needs code review, dependency/license accounting, and device compatibility testing.

| VYRO feature | Candidate project | License / target evidence | Fit, gaps, and next check |
|---|---|---|---|
| #131 Chunk Loading Optimizer | Afterburner — https://github.com/HamdanProfessional/afterburner-optimization/tree/fabric-1.21.11 | Public GitHub source; MIT LICENSE; exact Fabric 1.21.11 branch and release 0.3.13+1.21.11. Branch commit inspected: `d3a37d7429c797ddfe93df3d3025d3cf4650a624`. Fabric API and Fabric Loader required; JDK 21 for building. | Strong partial candidate for client chunk mesh scheduling, not a complete replacement for VYRO's chunk-loading/processing queue. `OffscreenBuilds` scans dirty render sections, prioritizes nearer sections, limits work per frame and avoids scheduling when the compile queue is full; the mod also has a client chunk cache/network subsystem. The distinction matters: this is partly render-mesh preparation and cached chunk payload handling, not a generic client-side chunk task queue. Inspect the exact queue/cache lifecycle, network protocol and server dependency before reuse. The README notes `./gradlew build` currently fails its mixin check on `PurescalePacingMixin` because Purescale is absent from the test classpath; do not assume upstream branch builds cleanly. Test with Sodium/Iris and MojoLauncher; the project explicitly disables some rendering optimizations when Sodium is present. |
| #81 Memory Footprint Optimizer | Lomka — https://github.com/Starlevka/Lomka | Public GitHub source; LGPL-3.0-only LICENSE; 1.21.11 is stated as the main and most-tested version, with Fabric support. Current inspected repository commit: `b2ea6af5a33ecf60e3ef0a4b8959dd4e9d272a4b`. No external dependencies for modern Fabric builds are stated in README. | Partial candidate/reference: reduces allocations and retained heap in selected data structures, releases generated mip levels after upload, reduces native buffer reallocations, and optimizes chunk/light data structures. It is not a runtime memory-footprint manager with a user-configurable budget or a live RAM governor. Use only after reviewing individual mixins and LGPL obligations; do not transplant the entire optimization bundle blindly. Compatibility claims include Sodium/Iris but are explicitly not guaranteed. |
| #81 Memory Footprint Optimizer / #116 Smart Texture Memory Manager | Afterburner client memory and texture subsystems — same repository/branch as above | Same MIT source and exact 1.21.11 Fabric branch as the #131 entry | Additional partial reference: client-side memory trimming, smaller chunk buffers, texture/sprite cap and freeing paths exist in source. This does not provide Optis-style texture residency tracking with a configurable VRAM budget. Keep these functions separate and avoid describing them as a full texture memory manager. |
| #102 Survival Region Builder | Grand Builder — https://github.com/login34245/Grand-Builder | Public GitHub source; MIT LICENSE; Minecraft 1.21.11 Fabric; Fabric Loader 0.18.2+ and Fabric API 0.139.4+1.21.11 documented. Repository main tree inspected. Russian and English language resources are included. | **Not an eligible implementation for VYRO #102.** It has useful preview, animated construction, pause/resume, rollback and structure import, but source inspection shows the server places captured blueprint block states directly with `level.setBlock`. The only configurable survival consumption found is a custom Structure Core item; it does not consume the actual inventory blocks required by VYRO's accepted survival rules. Keep as UI/preview design reference only; do not copy its placement logic into #102. |
| #102 Survival Region Builder | SimpleBuilding — https://github.com/Ouzzi/simplebuilding | Public GitHub source and Modrinth lists GPL-3.0-only, Fabric 1.21.10–1.21.11; repository metadata/license file still needs direct verification | Possible functional lead: building wands and configurable placement modes are described as survival-friendly and likely closer to inventory-based construction. This pass did not establish the exact license file in the source repository or inspect the wand's placement/consumption implementation. Not approved for copying yet. Next inspect exact 1.21.11 source, block consumption, server-side checks, and GPL obligations. |
| #116 Smart Texture Memory Manager | Opticores — https://github.com/Potatochip-p/Opticores | Public GitHub source; MIT LICENSE. However, the inspected repository README targets Fabric 1.21.1, while the surfaced Modrinth 1.21.11 release page lists NeoForge only. | Not a valid Fabric 1.21.11 VYRO dependency based on current evidence. Its source describes asynchronous visibility and chunk/render scheduling rather than Optis-style texture residency management. Do not copy or integrate into the current Fabric target unless a matching 1.21.11 Fabric branch/release is established. This is a separate project from Optis. |
| #132 Memory Leak Watchdog | No suitable source confirmed | Buffer was surfaced by a third-party index as a possible cleanup mod, but its canonical source repository and LICENSE were not verified in this pass. | Do not treat periodic cleanup as a leak watchdog. A qualifying match must monitor memory trends and report suspected leaks while distinguishing normal allocation/GC behavior. Keep unresolved pending direct source and license verification. |

### Batch 7 conclusions and status

- **Afterburner** is the strongest new source-verified lead for #131's chunk mesh scheduling and a partial reference for #81/#116. Exact Fabric 1.21.11 source branch, MIT license, and branch commit are recorded. It is not yet integrated or Android-tested.
- **Lomka** is a useful source-verified LGPL-3.0 optimization reference for reducing allocations and retained memory, but it does not implement a live memory budget manager.
- **Grand Builder** is explicitly excluded as a #102 implementation because its normal block placement does not consume the player's actual block inventory; its survival-mode custom core consumption is not equivalent to VYRO's requirement.
- **SimpleBuilding** remains a lead only until its exact source license and block-inventory consumption path are checked.
- **Opticores** is not approved for the current Fabric 1.21.11 target based on the source branch and release loader evidence; do not confuse it with Optis.
- No source was imported, modified, built, or tested on Android. No feature is claimed to be implemented or integration-ready.


## Upstream mod research — feature mappings, batch 8 (2026-12-25)

**Scope:** deeper source audit of the #102 Survival Region Builder candidate and another pass over #132 memory diagnostics. This entry distinguishes source-level behavior from Modrinth metadata.

| VYRO feature | Candidate project | License / target evidence | Fit, gaps, and next check |
|---|---|---|---|
| #102 Survival Region Builder | Building Wands — https://github.com/nicguzzo/wands | Public source repository; Apache-2.0 `License.txt`; repository commit inspected: `fedbaed1c4f61e906ee6c412027f47cea6313795`; exact `versions/1.21.11-fabric/gradle.properties` sets Minecraft 1.21.11 and Fabric API 0.141.4+1.21.11. Repository supports Fabric 1.21.11 and has `src/resources_per_version/1.21.11`. | **Strong source-verified candidate.** Source inspection confirms actual survival material accounting: `Wand` calculates required materials, checks availability before placement, increments placed-material accounting only after successful placement, then consumes the corresponding stacks from the player's inventory. `InventoryManager` walks player inventory and offhand, handles shulkers/magic bags and optional external material sources. `ClaimDispatch` checks PLACE/BREAK/REPLACE against supported claim integrations and preflights multipart blocks. Includes 14 modes, preview, block limits, undo/redo, and Russian locale `assets/wands/lang/ru_ru.json`. This is substantially closer to VYRO's survival rules than Grand Builder. However, the full mod is a server-aware item/tool architecture with many systems and compatibility integrations; it is not a drop-in client-only VYRO feature. Prefer selectively porting the preview/selection geometry and inventory-accounting design, then implement VYRO's own placement flow with server-authoritative validation, real inventory consumption, chunk-loaded checks, claim/protection checks, and explicit limits. Apache-2.0 requires retaining license/attribution notices and marking modified files. Before importing code, pin the exact 1.21.11 source revision, inspect all transitive/shaded dependencies and any third-party code/assets, and test with Fabric 1.21.11, Sodium/Iris, and MojoLauncher. |
| #132 Memory Leak Watchdog | TaskManager — https://modrinth.com/mod/o5oHJO2w | Modrinth lists Fabric client-side 1.21.6–1.21.11, but license is PolyForm-Noncommercial-1.0.0 | Stronger monitoring/profiling functionality than a simple RAM HUD: live per-mod CPU attribution, estimated per-mod heap, class summaries, GC/runtime data, session recording and exports. **Not approved as a source to copy into VYRO** because the noncommercial license is not compatible with unrestricted commercial reuse, and its memory estimates are not proof of a leak. Could be used only as a research reference for diagnostic concepts, not copied code. |
| #132 Memory Leak Watchdog | zalk's stats — https://modrinth.com/mod/zalks-stats | Modrinth lists CC0-1.0 and Fabric client 1.21.11 | Partial only: background FPS threshold monitor logs a warning below 20 FPS and records hardware details. It does not monitor heap growth, retained objects, or likely memory leaks. Not a replacement. Canonical source and exact source revision still need verification before any reuse. |
| #132 Memory Leak Watchdog | Memory Usage Screen Reborn — https://modrinth.com/project/memory-usage-screen-reborn | Modrinth lists GPL-3.0-only and Fabric client 1.21.11 | Not a watchdog: displays a memory bar during startup/world loading and can be toggled. No trend detection or leak diagnosis. Do not treat as a functional match. |
| #132 Memory Leak Watchdog | Light Core — https://modrinth.com/mod/light-core | Project page lists ARR; no public source identified | Has periodic FPS, JVM heap, physical memory and CPU samples with scoring/history, but is not open for source reuse and does not diagnose memory leaks. Excluded from code reuse. |

### Batch 8 conclusions and status

- **Building Wands is the first strong source-verified candidate for #102.** Its exact 1.21.11 Fabric target, Apache-2.0 license, Russian translation, real survival inventory accounting, and claim checks were confirmed directly in source. Candidate is approved for a selective port review, not wholesale integration.
- Grand Builder remains excluded for #102: its placement path does not consume actual inventory blocks.
- TaskManager is a useful diagnostic reference but its PolyForm-Noncommercial license prevents treating it as a generally reusable code source.
- zalk's stats and Memory Usage Screen Reborn do not implement leak detection; Light Core has no verified reusable source.
- #132 remains unresolved. A VYRO-native watchdog may ultimately be required, with cautious trend-based warnings rather than claiming that ordinary GC activity is a leak.
- No source was imported, modified, built, or tested on Android. No feature is claimed to be implemented or integration-ready.


## Upstream mod research — feature mappings, batch 9 (2026-12-25)

**Scope:** source-level recheck of the Auto Fish/Aoba lead and renewed eligibility checks for #116 and #136. Source repositories, exact target-version configuration, and binary/source artifacts are kept distinct. No code was imported.

| VYRO feature | Candidate project | License / target evidence | Fit, gaps, and next check |
|---|---|---|---|
| #128 Auto Fish | AutoFish for Everyone — https://github.com/North-West-Wind/AutoFish | Public GitHub repository; repository LICENSE is GPL-3.0; root Gradle properties declare GPL-3.0 and list Fabric 1.21.11 among supported common/Fabric versions. The repository has shared Java implementation in common/src/main/java/in/northwestw/autofish/ and a Fabric entry point in fabric/src/main/java/. The version-specific versions/1.21.11/gradle.properties exists. | **Source-available candidate, not yet approved as the Aoba port.** The source layout and version configuration support further review, but this pass did not inspect the actual fishing event/handler implementation or build the exact 1.21.11 Fabric variant. GPL-3.0 obligations must be followed if code is copied or combined into a covered derivative; retain notices, mark modifications, provide corresponding source, and review whole-work licensing implications before integration. Keep automation disabled by default and only use where the world/server rules allow it. |
| #128 Auto Fish | Aoba Client AutoFish.java — https://github.com/Cocolots/Aoba-Client/blob/master/src/main/java/net/aoba/module/modules/misc/AutoFish.java | Public repository currently declares GPL-3.0. The exact current source file was inspected; its header states GPL-3.0-or-later. However, the current master gradle.properties targets Minecraft 26.3, while the repository separately has historical 1.21.11 builds. The inspected file is from current master, not a pinned 1.21.11 source revision. | **Aoba source confirmed, but exact-version source not yet confirmed.** The module listens for the fishing bobber splash sound packet, then invokes its rod-casting path; settings include automatic rod switching and auto-disable when no rod is found in the hotbar. Do not copy this current-master file as if it were the 1.21.11 implementation. Next step is to locate the exact 1.21.11 release commit/tag and inspect the module plus any required Aoba framework classes. GPL attribution and source-distribution obligations apply. |
| #136 Auto Tool | Toolbot 1.0.8 — https://modrinth.com/mod/toolbot/version/1.0.8 | Exact Fabric client 1.21.11 release page lists MIT and publishes toolbot-1.0.8-sources.jar (7.58 KiB); Fabric API required, Mod Menu optional. | The published source archive is a useful exact-release source lead, but its contents, completeness, embedded license/copyright notices, and correspondence to the MIT metadata have still not been inspected. No canonical GitHub repository was confirmed. **Do not copy or integrate yet.** Keep any eventual VYRO scope limited to legitimate block-mining tool selection; do not extend it to combat switching. |
| #116 Smart Texture Memory Manager | Optis — https://modrinth.com/project/optis | Modrinth describes a Fabric client-side 1.21.11 project and lists MIT; it advertises texture tracking, VRAM budgeting, texture residency, asynchronous restoration, and a debug overlay. | Another source-discovery pass did not establish a canonical public source repository, exact source revision, or inspectable source archive. Metadata/license labels alone do not prove source is available or that the published code matches the described behavior. **Still not approved for copying.** Continue seeking the creator's canonical source link or a verifiable source artifact; otherwise implement a VYRO-native alternative only after documenting the gap. |
| #132 Memory Leak Watchdog | No qualifying source confirmed | TaskManager remains noncommercial-licensed; zalk's stats is an FPS-threshold logger; Memory Usage Screen Reborn only shows a memory bar during loading; Light Core has no verified reusable source. | No newly verified source candidate meets the required leak-monitoring behavior. Keep unresolved; avoid false positives from normal allocation/garbage collection and do not substitute a leak-fix patch for a watchdog. |

### Batch 9 conclusions and status

- **#128:** AutoFish for Everyone is a genuine public GPL-3.0 source repository with a Fabric 1.21.11 configuration and shared Java source. It is a viable source-review candidate, but its actual fishing handler and exact target build still need inspection. Aoba's current AutoFish source file was inspected, but current master targets 26.3; do not treat it as the exact 1.21.11 source until the historical release revision is pinned.
- **#136:** Toolbot's exact 1.21.11 source JAR is publicly listed, but remains uninspected. No copying until source and license notices are checked.
- **#116:** Optis still has no verified canonical source repository/revision in this pass. Its MIT metadata is not sufficient for code reuse.
- **#132:** remains unresolved; no suitable open-source watchdog found.
- No source was imported, modified, built, or tested on Android/MojoLauncher. No feature is claimed implemented or integration-ready.


## Upstream mod research — feature mappings, batch 10 (2026-12-25)

**Scope:** pinned Aoba 1.21.11 source verification for #128, source-level behavior review of AutoFish for Everyone, and version/source-availability recheck for #136 and #116. No source was imported.

| VYRO feature | Candidate project | License / exact source evidence | Fit, gaps, and decision |
|---|---|---|---|
| #128 Auto Fish | Aoba Client AutoFish — https://github.com/Cocolots/Aoba-Client/blob/34c4e100ddae6cdf45142140859e9b0553a1f5e2/src/main/java/net/aoba/module/modules/misc/AutoFish.java | Public source; GPL-3.0-or-later header. Pinned commit 34c4e100ddae6cdf45142140859e9b0553a1f5e2, whose gradle.properties explicitly targets Minecraft 1.21.11, Fabric API 0.141.1+1.21.11, Sodium 0.8.2 and Iris 1.10.4+1.21.11. Commit message: migration to Mojang mappings + 1.21.11. | **Exact-version source confirmed.** Module listens for the fishing bobber splash sound packet, finds/switches to a hotbar rod, and calls useItem twice. It depends on Aoba's Module/event/settings/item-search/swap framework, so this is not a standalone class. Functional scope is simpler than a full fishing manager. Copy only with GPL-3.0-or-later compliance and attribution; port the required framework behavior deliberately rather than transplanting the entire Aoba client. Do not promise server acceptance: automatic fishing may be disallowed by individual servers; leave disabled by default and respect server rules. |
| #128 Auto Fish | AutoFish for Everyone — https://github.com/North-West-Wind/AutoFish | Public source; GPL-3.0. Root gradle.properties declares Fabric and common 1.21.11 among supported versions. Source file common/src/main/java/in/northwestw/autofish/handler/AutoFishHandler.java inspected. | **Strong source candidate for broader behavior.** Handler detects bobber movement/float state, schedules reel-in and recast delays, tracks inventory changes, can filter/drop selected caught items, protects rod durability, and can replace a worn rod from the hotbar. Shared source uses version-conditioned code including a 1.21.11 inventory branch. Exact 1.21.11 Fabric build and all transitive/common code still need a clean build/review. GPL-3.0 obligations apply. This is more feature-rich than Aoba's simple splash-packet handler; choose based on VYRO's approved feature scope, not feature count alone. |
| #136 Auto Tool | Aoba Client AutoTool — https://github.com/Cocolots/Aoba-Client/blob/ad881c5c56980151cfb457d003f042db71376dfa/src/main/java/net/aoba/module/modules/world/AutoTool.java | Public GPL-3.0-or-later source. The commit that added AutoTool is ad881c5c56980151cfb457d003f042db71376dfa; its gradle.properties targets Minecraft 26.1.2, not 1.21.11. | **Not an exact-version candidate.** Source exists, but this implementation was added after the project moved to 26.1.2. Do not copy it as 1.21.11-compatible. Could be used only as a behavior reference after a separate port/compatibility review, not as the primary exact-version source. |
| #136 Auto Tool | Toolbot 1.0.8 — https://modrinth.com/mod/toolbot/version/Dow4mRzI | Modrinth release identifies MIT, Fabric client 1.21.11, and lists toolbot-1.0.8-sources.jar (7.58 KiB) as a supplementary source archive. The archive download could not be retrieved and inspected in this pass. | **Source artifact advertised but not yet verified.** MIT metadata and the existence of a source-JAR link are encouraging, but contents, license notices, completeness, and exact correspondence to the release remain unverified. Keep as a candidate only; do not copy until the archive is inspected. Restrict VYRO use to block-mining tool selection and honor server rules. |
| #116 Smart Texture Memory Manager | Optis — https://modrinth.com/project/optis | Modrinth lists MIT and Fabric client 1.21.11; page advertises texture tracking, VRAM budget, residency management, asynchronous restoration, and debug overlay. No canonical source repository or inspectable source artifact was found in this pass. | **Not approved for source reuse.** The published MIT label does not itself establish that the source is available. Keep as a functional reference only until the creator publishes a verifiable source repository/archive with matching revision and license. |
| #132 Memory Leak Watchdog | No qualifying project confirmed | No new project found with an inspectable permissively/copy-licensed source and actual leak-watchdog behavior. | Remains unresolved. Continue with a VYRO-native design if no qualifying source emerges; distinguish heap growth trends from normal GC/allocation patterns. |

### Batch 10 conclusions and status

- **#128:** Aoba's exact 1.21.11 AutoFish source is now pinned to commit 34c4e100ddae6cdf45142140859e9b0553a1f5e2. AutoFish for Everyone is also a strong source candidate with a richer shared handler and explicit 1.21.11 version configuration. Both are GPL family; review copyleft obligations before any port. No code has been copied.
- **#136:** Aoba AutoTool source is public but its inspected introduction commit targets 26.1.2, not 1.21.11. Toolbot's exact 1.21.11 source JAR is advertised but not yet retrievable/inspected. No source candidate is currently approved for copying.
- **#116:** Optis remains a no-source-verified candidate; no copying.
- **#132:** remains unresolved.
- No source was imported, modified, built, or tested on Android/MojoLauncher. No feature is claimed implemented or integration-ready.


## Upstream mod research — feature mappings, batch 11 (2026-12-25)

**Scope:** renewed source-availability check for #116 and #136, plus evaluation of a similarly named memory-leak testing project for #132. No source was imported.

| VYRO feature | Candidate project | License / target evidence | Fit, gaps, and decision |
|---|---|---|---|
| #116 Smart Texture Memory Manager | Optis — https://modrinth.com/project/optis | Official Modrinth project and version pages list MIT, Fabric client, and a 1.21.11 release (1.0.0). The page describes texture-use tracking, VRAM budgeting, residency management, asynchronous restoration, and a debug overlay. A third-party catalog explicitly reports that source code is not published; no canonical public source repository or inspectable source archive was found in this pass. | **Not approved for source reuse.** The 1.21.11 binary/release and MIT metadata are confirmed, but no matching source code was verified. MIT metadata does not grant practical permission to copy code that has not been made available. Keep only as a functional reference; request/pursue the author's source publication before reconsidering. Do not reverse-engineer or copy the binary. |
| #136 Auto Tool | Toolbot 1.0.8 — https://modrinth.com/mod/toolbot/version/1.0.8 | Official release page confirms Fabric client-side Minecraft 1.21.11, MIT metadata, Fabric API requirement, and a supplementary `toolbot-1.0.8-sources.jar` (7.58 KiB). The source-JAR link is visible on the official page, but attempts to retrieve the archive for inspection failed in this pass. | **Still a candidate only; source contents not verified.** Cannot confirm archive completeness, embedded license/copyright notices, exact source correspondence, or implementation details until bytes can be inspected. Do not copy yet. If later verified, restrict VYRO behavior to selecting a suitable tool for block breaking and preserve user control; check server rules and avoid combat automation. |
| #132 Memory Leak Watchdog | Memory Leak — https://modrinth.com/mod/memory-leak/ | Official Modrinth page lists MIT and Fabric releases including 1.21.10–1.21.11, but explicitly describes a **dedicated-server-only** administrator/developer tool for intentionally creating controlled memory leaks during stress tests. | **Not a functional match.** It generates test memory pressure; it does not monitor a player's client heap, identify sustained growth, or warn about suspected leaks. It must not be used on public/production servers as a substitute for diagnostics. Keep #132 unresolved. |
| #132 Memory Leak Watchdog | Lomka — https://github.com/Starlevka/Lomka | Previously inspected public source, LGPL-3.0-only, with Minecraft 1.21.11 support. | **Optimization reference only, not a watchdog.** Its allocation/retained-memory optimizations can reduce memory pressure but do not provide leak-trend monitoring or suspected-leak reporting. Keep its role separate from #132. |

### Batch 11 conclusions and status

- **#116:** Optis has a confirmed Fabric 1.21.11 release and MIT metadata, but no verifiable public source was found. It remains ineligible for source copying until a matching source repository/archive is available.
- **#136:** Toolbot's official 1.21.11 page advertises a 7.58 KiB source JAR, but the archive could not be retrieved and inspected. Keep it as an unverified candidate; no source reuse is approved.
- **#132:** The similarly named Memory Leak project is a dedicated-server stress-test utility that intentionally creates memory pressure, not a client watchdog. It is not suitable for VYRO's feature. #132 remains unresolved and should likely be implemented natively with bounded trend sampling and conservative warnings.
- No source was imported, modified, built, or tested on Android/MojoLauncher. No feature is claimed implemented or integration-ready.


## Upstream mod research — feature mappings, batch 12 (2026-12-25)

**Scope:** source-level review of a new diagnostics framework candidate for #132 and a version/license-drift recheck of the #102 SimpleBuilding lead. No source was imported.

| VYRO feature | Candidate project | License / exact source evidence | Fit, gaps, and decision |
|---|---|---|---|
| #132 Memory Leak Watchdog | Fern — https://github.com/ftbxx1/Fern | Public GitHub source; MIT LICENSE directly inspected. Pinned inspected repository commit: `b7d4ed95078ef3c0f9bb89fe982cb6b9d02a40e0`. `gradle.properties` at the inspected default branch declares Minecraft 1.21.11, Fabric Loader 0.19.3, Fabric API 0.141.6+1.21.11, Java 21. README and docs/COMMANDS.md describe heap/max heap, GC counts and pause time, total allocated bytes, frame-time stats, and instrumented/sampling profilers. | **Useful source-verified diagnostics foundation, not a complete leak watchdog.** The inspected docs confirm measurements and profiling but do not describe retained-object tracking, leak trend classification, or suspected-leak alerts. Could be studied for metrics collection and bounded profiling/report design; do not claim it detects leaks. A VYRO-native layer would still need sustained-growth windows, GC-aware trend analysis, conservative confidence labels, bounded history, and false-positive controls. Review source classes/dependencies and test on Android before any selective port. MIT notices must be retained. |
| #102 Survival Region Builder | SimpleBuilding — https://github.com/Ouzzi/simplebuilding | Modrinth's 1.21.10–1.21.11 Fabric release metadata lists GPL-3.0-only and client+server support. The current GitHub README/default branch has moved to Minecraft 26.1.2 and Java 25. Direct retrieval of a root `LICENSE` file from the repository returned 404 in this pass; the older release's license metadata was not independently reconciled against a pinned source revision. | **Still not approved for copying.** The project has building wands and is a functional lead, but current source branch/version has drifted beyond VYRO's 1.21.11 target. Do not mix the current branch with the older Modrinth release or assume that the current default branch's code has the older release's GPL terms. Need a pinned historical 1.21.11 commit/source archive, matching license text, and direct inspection of survival inventory consumption and server-side placement checks. Building Wands remains the stronger #102 source-verified candidate. |

### Batch 12 conclusions and status

- **#132:** Fern is the first strong source-verified MIT diagnostics foundation found in this pass. It targets Fabric 1.21.11/Java 21 and reports heap, GC, allocations, and profiling data. It does **not** implement leak detection or warning logic; keep #132 unresolved as a full feature, but retain Fern as a potential source reference.
- **#102:** SimpleBuilding's 1.21.11 release metadata and current GitHub source describe different project generations. Until the historical source revision and license are pinned, do not copy it. Building Wands remains the stronger candidate.
- No source was imported, modified, built, or tested on Android/MojoLauncher. No feature is claimed implemented or integration-ready.


## Upstream mod research — feature mappings, batch 13 (2026-12-25)

**Scope:** renewed source/license audit for #84 Adaptive Render Resolution and #122 Hit Confirmation. No source was imported.

| VYRO feature | Candidate project | License / exact source evidence | Fit, gaps, and decision |
|---|---|---|---|
| #84 Adaptive Render Resolution | RenderScale — https://github.com/Zolo101/RenderScale; upstream ResolutionControl++ — https://github.com/ModLabsCC/Resolution-Control | RenderScale's public README describes render resolution independent of UI, FSR 1, dynamic scale targeting FPS, and compatibility intent for Sodium/Iris. The inspected fork's root LICENSE path was absent (404), and its README does not establish a license. Its stated support table covers Fabric 1.21.2+ but does not pin the exact 1.21.11 source revision/build. The upstream ResolutionControl++ repository has a directly inspected MIT LICENSE, but its inspected `gradle.properties` pins Minecraft 1.21.4 / Fabric API 0.114.2+1.21.4. | **Promising functional lead, not yet approved for VYRO source reuse.** The current RenderScale fork may contain the needed dynamic scaling, but no matching license was verified. The MIT upstream is a different, older codebase/version and cannot be treated as proof that the fork itself is MIT or that the 1.21.11 implementation matches. Need the fork's explicit license, pinned 1.21.11 commit, dependency/source audit, then test on Sodium/Iris and MojoLauncher. |
| #84 Adaptive Render Resolution | Pulse Adaptive Performance — https://github.com/Yashh-Penchi/Pulse-Adaptive-Performance | Public source; inspected `LICENSE` is a custom Non-Commercial Open Source License. `gradle.properties` pins Minecraft 1.21.11, Fabric API 0.141.6+1.21.11, Fabric Loader 0.18.4, Cloth Config and Java 21. README describes adaptive changes to render/simulation distance, entity scaling and particles, not render framebuffer resolution. | **Do not copy.** The custom license prohibits inclusion of substantial source in commercial/monetized products without written permission. It is also adaptive graphics-setting control, not render-resolution scaling. Can be considered only as non-copying functional research; no code reuse approved. |
| #122 Hit Confirmation | Combat Tracker — Modrinth https://modrinth.com/project/7JSA9Abz | Modrinth lists MIT, client-side Fabric 1.21.11, Fabric API 0.141.4+1.21.11, Cloth Config, and a public GitHub source link. Its description focuses on recording combat-session timing/statistics and producing local reports. | **Not a hit-confirmation implementation.** It is a combat-session analysis/recording tool rather than a lightweight confirmation marker/sound for each confirmed hit. Do not map it as a complete #122 solution. Could be revisited only if VYRO's accepted #122 scope explicitly includes post-session combat statistics; do not expand scope based on this candidate. |
| #122 Hit Confirmation | Hit Marker — https://modrinth.com/project/hit-marker | Modrinth page describes client-side projectile hit markers and configurable sounds, including 1.21.1–1.21.11, but lists ARR. | **Functional match, not a source-reuse candidate.** All-rights-reserved does not grant permission to copy/modify source. Keep as feature reference only; no binary copying or reverse engineering. |

### Batch 13 conclusions and status

- **#84:** RenderScale is the strongest newly found functional lead, but the inspected fork's license and exact 1.21.11 source revision remain unverified. The MIT ResolutionControl++ upstream is pinned to 1.21.4 and cannot substitute for the fork's missing license. Pulse is excluded from copying because its custom license prohibits commercial/monetized derivatives and its function is adaptive settings, not adaptive render resolution.
- **#122:** Combat Tracker is MIT and 1.21.11 but is not a hit-confirmation overlay. Hit Marker is a functional match but ARR, so it is not eligible for source reuse.
- No source was imported, modified, built, or tested on Android/MojoLauncher. No feature is claimed implemented or integration-ready.


## Upstream mod research — feature mappings, batch 14 (2026-12-25)

**Scope:** source-level recheck of #85 Smart Block Entity Render Distance. No source was imported.

| VYRO feature | Candidate project | License / exact source evidence | Fit, gaps, and decision |
|---|---|---|---|
| #85 Smart Block Entity Render Distance | Block Entity Render Distance — https://github.com/Lolip-p/Block-Entity-Render-Distance | Official Modrinth page links this public GitHub repository, lists MIT, client-side Fabric and a Minecraft 1.21.11 release. Repository LICENSE was directly inspected and is MIT (copyright Lolip-p, 2025). Source repository is small and contains Java source/build files. However, the current default-branch `gradle.properties` pins Minecraft 1.21.10, Yarn 1.21.10+build.3, Loader 0.18.1, Fabric API 0.138.3+1.21.10. | **Strong functional/source-available lead, but exact 1.21.11 source revision not yet verified.** The mod configures per-block-entity render distances and checks player distance periodically; this is a close match for #85. Modrinth's 1.21.11 binary metadata does not prove that the current default-branch source corresponds to that release. Before copying, locate and pin the historical 1.21.11 source revision/archive, inspect source/mixins and license notices, and verify behavior with Sodium/Iris and MojoLauncher. If the matching source cannot be pinned, implement the feature natively rather than copy a different version. The Modrinth description documents Russian localization, so user-facing VYRO UI still needs consistent Russian terminology. |

### Batch 14 conclusions and status

- **#85:** Block Entity Render Distance is now a confirmed public MIT source repository and a strong functional match. Important version caveat: inspected source branch targets 1.21.10 while Modrinth separately lists a 1.21.11 Fabric release. Do not mark the 1.21.11 source as verified until a matching revision is pinned.
- No source was imported, modified, built, or tested on Android/MojoLauncher. No feature is claimed implemented or integration-ready.


## Upstream mod research — feature mappings, batch 15 (2026-12-25)

**Scope:** resolve the previously open source/license/version questions for #84 Adaptive Render Resolution, and recheck #132 Memory Leak Watchdog. This batch supersedes the earlier *unverified-license* status for RenderScale in batch 13. No source was imported.

| VYRO feature | Candidate project | License / exact source evidence | Fit, gaps, and decision |
|---|---|---|---|
| #84 Adaptive Render Resolution | RenderScale — https://github.com/Zolo101/RenderScale | Public canonical GitHub repository. Directly inspected `LICENSE.txt`: MIT. Directly inspected `stonecutter.properties.toml`: `[fabric."1.21.11"]` explicitly sets Minecraft 1.21.11, Fabric API 0.139.4+1.21.11, Iris 1.10.2+1.21.11, Sodium 0.8.12, Cloth Config 21.11.151, Mod Menu 17.0.0-alpha.1; module metadata declares MIT and client-only. Modrinth's exact Fabric 1.21.11 release 1.3.6 lists MIT and provides `renderscale-fabric-1.21.11-1.3.6-sources.jar`. | **Source-verified strong candidate; previous batch 13 caveat is resolved.** Implements independent 3D render resolution, FSR 1 upscaling, sharpening, and dynamic scaling to target FPS. Upstream README explicitly says dynamic scaling is unavailable with shaders because of stuttering; support aims to include Sodium/Iris but does not guarantee every combination. For VYRO, selectively port or adapt the render-scale controller and UI, localize settings/tooltips into Russian, retain MIT notices, and avoid assuming shader-enabled dynamic scaling. Before integration, pin the 1.21.11 source archive/revision, inspect render mixins and dependencies, and test actual MojoLauncher/Android GPU drivers with and without Sodium/Iris. Do not copy binaries as a substitute for source review. |
| #132 Memory Leak Watchdog | Fern — https://github.com/ftbxx1/Fern (previous batch 12) | MIT source and 1.21.11 configuration were already verified in batch 12. New search pass did not identify a stronger source-verified 1.21.11 client leak watchdog. | **Still unresolved as a complete feature.** Fern remains a useful metrics/profiling foundation, but no verified retained-object leak detector, sustained-growth classification, or suspected-leak alert has been established. A VYRO-native layer is still required. Do not use a server-side intentional-leak stress-test plugin as a client watchdog. |

### Batch 15 conclusions and status

- **#84 RenderScale:** promote from “license/source uncertain” to **MIT + public source + explicit Fabric 1.21.11 build configuration verified**. Exact Modrinth 1.21.11 release also supplies a sources JAR. This is currently the strongest reusable upstream candidate for adaptive render resolution.
- **#132:** no new qualifying direct implementation found; Fern remains diagnostics-only foundation.
- A separate search for #122 did not establish a source-verified candidate that meets VYRO's exact hit-confirmation scope; do not import a superficially similar mod without source and behavior audit.
- No source was imported, modified, built, or tested on Android/MojoLauncher. No feature is claimed implemented or integration-ready.


## Upstream mod research — feature mappings, batch 16 (2026-12-25)

**Scope:** inspect source availability for #136 Auto Tool and revisit #132 Memory Leak Watchdog. Public source, license permission, exact game version, and functional match are treated as separate checks.

| VYRO feature | Candidate project | License / exact source evidence | Fit, gaps, and decision |
|---|---|---|---|
| #136 Auto Tool | Toolbot 1.0.8 — https://modrinth.com/mod/toolbot/version/1.0.8 | Modrinth's exact release page lists Fabric client, Minecraft 1.21.11, MIT, and a supplementary `toolbot-1.0.8-sources.jar` (7.58 KiB). It does not expose a canonical GitHub source repository. Attempted retrieval of the linked source archive failed in this audit, so archive contents and embedded license/attribution notices could not be inspected. | **Not yet approved for source reuse.** The documented behavior is client-side selection of the appropriate tool while breaking blocks, followed by switch-back. This is a functional match for block-mining automation only. Keep VYRO's scope limited to ordinary block-mining tool selection; do not extend it to combat/tool switching for PvP. Respect server rules: upstream warns that some servers may prohibit this automation. Revisit only after the exact source archive can be downloaded, inspected, and matched to release 1.0.8. |
| #132 Memory Leak Watchdog | RamLeakFIX — CurseForge project https://www.curseforge.com/minecraft/mc-mods/ramleakfix | CurseForge lists MIT, client-side Fabric, and a 1.21.11 release (ram-leak-fix-1.0.0.jar). The project page exposes no source repository link, and no public source archive/repository was verified in this pass. Secondary descriptions claim cleanup of unused dynamic skin textures and removed-entity data, plus scheduled garbage collection, but these are not source-verified here. | **Not approved for source reuse; not a watchdog match.** MIT metadata alone does not provide the source needed for copying. Its advertised role is leak cleanup, not sustained heap-growth diagnosis, retained-object tracking, or leak alerts. Do not copy its binary or infer implementation details from the description. |
| #132 Memory Leak Watchdog | Memory Leak Fix (UNOFFICIAL) — https://github.com/JustHari01/MemoryLeakFix-1.21.1-Fabric-Port | Public source repo reported by its CurseForge page; LGPL-2.1-only; port explicitly targets Minecraft 1.21.1, Fabric Loader 0.16.14+, Java 21. It is an unofficial port of selected upstream MemoryLeakFix patches. | **Not a #132 solution and not a 1.21.11 candidate.** It fixes three known Minecraft leaks in 1.21.1; it does not monitor leaks or alert on growing heap. It is a useful historical reference only. Respect LGPL obligations and original upstream notices if ever studying it. |
| #132 Memory Leak Watchdog | Put A Plug In it! (PAPI) — https://modrinth.com/mod/put-a-plug-in-it%21 | Modrinth lists LGPL-3.0-or-later and Fabric 1.21.11 client/client+server builds. Its stated purpose is to patch known leaks in selected other mods and optimize memory use; it is not a general leak monitor. | **Not a watchdog match.** Could be studied as a bug-fix reference only after pinning its source revision and auditing LGPL and upstream-specific dependencies. Do not map it as #132. |

### Batch 16 conclusions and status

- **#136 Toolbot:** exact 1.21.11 release, MIT metadata, and a source JAR are confirmed, but the source archive could not be retrieved and inspected. Keep it as a pending candidate, not an approved source import. Its use must remain limited to allowed block-mining contexts and respect server rules.
- **#132:** RamLeakFIX has MIT metadata and a 1.21.11 Fabric client release, but no public source was verified and it is a cleanup/fix tool rather than a watchdog. The 1.21.1 unofficial MemoryLeakFix port and PAPI likewise do not provide leak monitoring.
- **#132 remains unresolved.** Fern remains the best previously source-verified metrics/profiling foundation; VYRO-native leak trend analysis and conservative alerting are still needed.
- No source was imported, modified, built, or tested on Android/MojoLauncher. No feature is claimed implemented or integration-ready.


## Upstream mod research — feature mappings, batch 17 (2026-12-25)

**Scope:** investigate public-source alternatives and adjacent architectural references for #116 texture-memory management and #122 hit confirmation. Do not equate a Modrinth license badge with source-version verification.

| VYRO feature | Candidate project | License / exact source evidence | Fit, gaps, and decision |
|---|---|---|---|
| #116 Smart Texture Memory Manager; adjacent references for #81/#85/#131 | OptiCores — https://github.com/Potatochip-p/Opticores | Public repository directly inspected. Root LICENSE is MIT (copyright ColorfulSunshine, 2026). Source `gradle.properties` pins Minecraft 1.21.1, Yarn 1.21.1+build.3, Fabric Loader 0.16.5, Fabric API 0.102.1+1.21.1, Java 21. The source `fabric.mod.json` declares Minecraft `~1.21.1`, client environment, Fabric API, Cloth Config and Mod Menu dependencies. Modrinth's current metadata advertises Fabric support across 1.21.1–1.21.11, but the inspected repository source itself is pinned to 1.21.1. | **Public MIT source verified, but not a 1.21.11 source match and not a texture-residency manager.** It is an adjacent rendering/visibility/scheduling reference: bounded asynchronous visibility worker, conservative occlusion, render/chunk scheduling, frame-time feedback and adaptive quality. It could inform VYRO-native #85/#131/#84 designs only after porting and version/API audit; do not treat the current source as a drop-in 1.21.11 dependency. It does not establish Optis-like VRAM budget or texture residency management. MIT notices must be retained. |
| #116 Smart Texture Memory Manager | Optis — https://modrinth.com/project/optis | Official project and exact 1.21.11 version pages list MIT, Fabric client, Minecraft 1.21.11, and describe texture-use tracking, VRAM budgets, texture residency and asynchronous restoration. No canonical public source repository or source archive was found in this research pass. | **Not approved for source reuse.** The functional description is a close match, but public source availability is still unverified. Do not copy binaries or infer implementation details. Keep as a behavior reference only until the creator publishes a source repository/archive with a matching 1.21.11 revision. |
| #122 Hit Confirmation | HitParticles — https://modrinth.com/mod/hit_particles | Modrinth lists MIT and a Fabric client release 1.4-SNAPSHOT for Minecraft 1.21.10–1.21.11. The description says it displays particles when hitting an entity. A canonical source repository could not be located/verified in this pass. | **Partial visual-feedback candidate only; not a complete hit-confirmation implementation.** It documents hit particles, not VYRO's crosshair marker plus configurable confirmation sound. Source reuse remains unapproved until the source repository and exact release are verified. No combat advantage, hidden server data, or anti-cheat bypass behavior is to be added. |
| #122 Hit Confirmation | Hit Marker — https://modrinth.com/project/hit-marker | Modrinth describes crosshair markers and configurable sounds for projectiles, and supports Fabric 1.21.11, but lists ARR. | **Not eligible for source reuse.** Functional reference only; ARR does not grant permission to copy or modify source. |
| #122 Hit Confirmation | Hit Indicator (Vanilla Style) — https://www.curseforge.com/minecraft/mc-mods/hit-indicator-vanilla-style | CurseForge page lists MIT and a Fabric 1.21.11 file, but the same page's project metadata is inconsistent across versions/loaders and no public source repository/source archive was verified. | **Pending, not approved.** The described behavior is a crosshair indication on entity hit and the author profile mentions Russian language, but do not infer that the exact Fabric 1.21.11 build has matching public source or Russian localization. Require exact source and release verification before reuse. |

### Batch 17 conclusions and status

- **#116:** OptiCores adds a newly verified public MIT source reference for adjacent rendering/scheduling concepts, but the inspected source is Minecraft 1.21.1 and does not implement texture residency. Optis itself remains without verified public source. No source reuse approved for #116.
- **#122:** HitParticles is a partial visual-feedback candidate with MIT metadata and 1.21.10–1.21.11 Fabric metadata, but its source repository remains unverified and it is not a full marker+sound solution. Hit Marker remains ARR. Hit Indicator (Vanilla Style) has conflicting metadata and unverified source, so it remains pending.
- No source was imported, modified, built, or tested on Android/MojoLauncher. No feature is claimed implemented or integration-ready.


## Decision 149 — Server & World Statistics

| # | Feature | Decision / status | Category | Required notes |
|---:|---|---|---|---|
| 149 | Server & World Statistics | Accepted; add a dedicated **Statistics** button to the VYRO menu | Other / QoL | Open a statistics screen for the currently active server or singleplayer world. Keep an independent record for every server and every world; never merge their totals. Show the current target's total playtime in hours and minutes, kills, deaths, and the player's current Minecraft nickname. Also show useful context when available: server address/name or world name, Minecraft version, game mode, dimension, current-session time, and last-played time. Identify records by stable server/world identity rather than display name alone; use player UUID where available so nickname changes do not merge or lose a player's own record. Persist locally across game/client restarts. Track only while actually connected to a world/server; save safely on disconnect, world exit, and shutdown. Count only events reliably observable by the client; do not fabricate server-side kills or deaths when a server does not expose enough information. Do not send statistics to external services. UI and labels must be Russian and match VYRO's black/purple/orange visual style. |

### Decision 149 — source research and implementation direction

- **Playtime reference: PlayClock — https://github.com/Etoryx/PlayClock.** Public source repository inspected; root LICENSE is GNU GPL-3.0, gradle.properties explicitly sets Minecraft 1.21.11, Yarn 1.21.11+build.5, Fabric API 0.141.4+1.21.11, and Java 21. The 1.21.11 module includes the shared core source in its sources JAR. Its documented behavior tracks each multiplayer server and singleplayer world independently, stores data locally in JSON, and supports Russian. Strong source-verified reference for per-target playtime tracking and persistence. Before copying any code, pin the exact upstream commit/release, inspect the tracking/storage implementation and dependencies, preserve notices, mark modifications, and comply with GPL-3.0 obligations for a combined/derived distribution. Do not import its entire UI/HUD/card features; VYRO needs its own single Statistics screen.
- **Kills/deaths reference: Server-Statistics — https://modrinth.com/mod/server-statistics and https://www.curseforge.com/minecraft/mc-mods/server-stat1stics.** Its feature description matches per-server kill/death records and Minecraft 1.21.11 Fabric client support, but its license is All Rights Reserved. No source reuse is permitted on the evidence found; use only as a behavior reference, or implement VYRO's own event tracking.
- **Recommended architecture:** one local JSON record per stable server identity and one per stable singleplayer-world identity; session timer plus persisted accumulated duration; counters keyed to the local player's UUID where available; safe periodic/transition saves; explicit handling for unavailable or ambiguous multiplayer kill events. Do not combine server records with local-world records or with a global total in the per-target view.
- No source has been imported, modified, built, or tested for Decision 149. The feature is accepted/planned, not implemented or verified in-game.


### Decision 149 — playtime clock hardening

- Replaced wall-clock elapsed-time measurement with `System.nanoTime()` for playtime deltas. Calendar time remains in use only for the human-readable last-activity timestamp.
- Added a small pure helper that converts monotonic deltas to milliseconds and retains the existing five-second cap per tick interval, preventing system clock changes from producing negative or inflated playtime.
- Added unit tests for normal elapsed intervals, long-pause capping, and non-positive intervals.
- The close-session path does not assume the monotonic clock's arbitrary origin is positive. The displayed current-session duration also uses the monotonic clock, so wall-clock adjustments cannot make it jump backward or forward.
- Build and tests for this change are pending.

### Decision 149 — identity isolation audit

- Fixed a mismatch between the accepted identity requirement and the first implementation: statistics record keys now combine the normalized singleplayer world-save identity or multiplayer server address with the current player's Minecraft UUID. This prevents different player profiles on the same server/world from sharing one record, while keeping nickname changes from splitting records when the UUID is stable.
- This remains local-only storage. For offline-mode profiles, Minecraft may derive UUID from the nickname, so a changed offline nickname can still produce a different identity; no unsupported account-linking inference is attempted.
- Build/runtime validation for this identity-key adjustment is pending.

### Decision 149 — research continuation: Tickwatch

- **Tickwatch / Fiw Clock — https://github.com/Fi3w0/Fiw-Clock.** Additional source candidate discovered. Public GitHub source inspected at commit `2ee09551da4ff7941f425fd53251a732780ee0c9`; root `LICENSE` is MIT. `fabric-1.21.11/build.gradle.kts` targets a distinct Fabric 1.21.11 module and includes the shared Minecraft-free `core` module; project metadata declares Fabric API and Fabric Language Kotlin. README describes server-side tracking of per-player playtime, AFK time, sessions, player/mob kills, deaths and join history, stored in a JSON file per world; writes are asynchronous and crash-safe. **Important limitation:** this is a server-side mod, not a client-only drop-in. A multiplayer server must install it for authoritative kill/death/playtime events; it cannot be assumed to provide these stats when installed only inside VYRO on a third-party server. Use as an MIT-licensed architecture/reference for event aggregation and robust persistence, and only integrate with servers where its installation is explicitly supported. For VYRO client-only operation, continue implementing local session tracking and use only trustworthy client-visible/vanilla statistics; mark unavailable counters as unavailable rather than inventing values. MIT copyright/license notices must be retained for any copied code.
- **Server-Statistics — https://modrinth.com/mod/server-statistics.** Confirmed as a client-side Fabric mod for 1.21.8–1.21.11 with per-server kills/deaths and saved records, but Modrinth and CurseForge list All Rights Reserved. No source reuse; behavior reference only.
- **Death Counter — https://modrinth.com/mod/death-counter.** Public listing claims MIT, Fabric support through 1.21.11, and reading the game's death statistic. However, the canonical GitHub source/revision and exact 1.21.11 build were not independently inspected in this pass. Not approved for source copying yet; candidate for a future source/license audit only.
- **Implementation constraint clarified:** a client-only mod cannot promise authoritative player/mob kill counts on every multiplayer server. Separate data provenance in the UI: `Локально отслежено`, `Получено от сервера`, or `Недоступно`. Per-server records must remain distinct even if two servers share the same displayed name; use normalized address/connection identity, and keep singleplayer worlds in a separate namespace. The active nickname should be read live from the current session, while historical counters should remain tied to player UUID when available.
- No code imported, modified, built, or tested. Decision 149 remains accepted/planned, not implemented.


### Decision 149 — research continuation: PlayClock source audit

- **Repository and pinned revision:** https://github.com/Etoryx/PlayClock, inspected at commit `8c74fccfab320f879c455265e4423ee03c9181d5` (tree `8c74fccfab320f879c455265e4423ee03c9181d5`, release commit message `Release PlayClock 1.2.0`). The 1.21.11 module is explicitly configured for Minecraft `1.21.11`, Yarn `1.21.11+build.5`, Fabric API `0.141.4+1.21.11`, Java 21; module build includes `:playclock-core` in the JAR and sources JAR. Root LICENSE is GPL-3.0-or-later.
- **Source files inspected:** `ServerIdentityNormalizer.java`, `WorldIdentityResolver.java`, `PlayClockRuntimeService.java`, `SessionTracker.java`, `PlaytimeStats.java`, `JsonPlayClockStore.java`, `PlayClock12111SessionBridge.java`, `PlayClock12111Client.java`, and `ru_ru.json`. This is a source-level audit, not an integration or build.
- **Identity findings:** multiplayer keys use a normalized host/address with default port handling and a `multiplayer:` namespace. Singleplayer keys use a separate `singleplayer:` namespace, based primarily on the normalized save-folder identity; legacy aliases are migrated. Unicode letters/digits are retained in world names. This is a strong starting pattern for keeping targets separate, though VYRO should review edge cases such as DNS aliases, server address changes, and duplicate worlds before adopting an identity policy.
- **Session/persistence findings:** the Fabric client bridge detects the active target on client ticks; multiplayer and singleplayer sessions are handled separately. It accounts elapsed time incrementally, avoids crediting long process-suspension/clock-jump gaps, pauses singleplayer accounting when the game is paused, and optionally excludes prolonged AFK periods on multiplayer. The runtime throttles ordinary saves and uses more frequent durable saves for singleplayer; shutdown/disconnect paths flush state. JSON storage uses a temporary sibling file, atomic replacement, optional file force, and schema migration. This is a mature reference for time tracking and crash resilience.
- **Data limitation:** PlayClock's inspected core records playtime and daily/session timing; it does not supply VYRO's required kills/deaths/nickname statistics as a complete feature. VYRO must implement its own statistics model and only populate counters from reliable game/client/server sources. Do not treat playtime tracking as proof that multiplayer kill/death counters are available.
- **Localization:** the 1.21.11 module contains `assets/playclock/lang/ru_ru.json`; Russian strings are available as a reference, but VYRO's screen should use VYRO's own Russian wording and interface.
- **License decision:** GPL-3.0-or-later permits reuse subject to its conditions, but incorporating/copying covered source into a combined distributed VYRO mod can impose GPL obligations on the combined work. Do not copy PlayClock source until the project's intended licensing/distribution is confirmed and the required notices, license text, modification notices, and corresponding source obligations can be met. Prefer a clean-room implementation using the inspected behavior/architecture if VYRO's license strategy is incompatible; do not copy source verbatim in that case.
- **Status:** PlayClock is approved as a verified technical reference for the 1.21.11 client-side playtime subsystem, not yet approved for code import. No source was copied, modified, built, or tested in VYRO. Decision 149 remains accepted/planned, not implemented.


### Decision 149 — research continuation: vanilla statistics synchronization (Minecraft 1.21.11)

- **Confirmed vanilla client/server path:** Minecraft 1.21.11 has `StatisticsS2CPacket` (`net.minecraft.network.packet.s2c.play.StatisticsS2CPacket`), carrying an `Object2IntMap<Stat<?>>`, and the client network handler exposes `onStatistics(StatisticsS2CPacket)`. The packet is a server-to-client statistics update; it is not a client-side guess based on entity animations or kill messages. References: Yarn 1.21.11+build.5 `StatisticsS2CPacket` API and the corresponding `ClientPlayNetworkHandler`/listener API.
- **Relevant vanilla counters confirmed in `net.minecraft.stat.Stats`:** `DEATHS`, `MOB_KILLS`, and `PLAYER_KILLS`. `StatHandler` exposes typed `getStat` accessors; `ServerStatHandler` is the server-side persistent handler and has `sendStats(ServerPlayerEntity)`. The server therefore owns the authoritative values and synchronizes statistic updates to the client during normal vanilla play.
- **Important packet-handling detail:** treat received statistics as updates to a snapshot, not as a complete replacement snapshot. Merge only the stat entries present in each received packet. Store a per-target snapshot and compare subsequent values; do not sum the same cumulative value repeatedly. If a counter decreases (server reset, profile/stat reset, plugin behavior, or changed identity), detect and record a reset/re-baseline rather than adding a negative delta or silently corrupting history.
- **Implication for VYRO:** kills/deaths are not inherently unavailable on every multiplayer server. In a normal vanilla-compatible server that sends standard statistics, VYRO can read the server-synchronized values for the local player. This can support separate server records without installing a server-side companion mod. Singleplayer also has an integrated logical server, so the same synchronized statistics path can be used, while the VYRO storage identity remains that of the individual save world.
- **Reliability boundary:** a custom server, plugin, proxy, mod, or modified protocol may omit, suppress, reset, or alter statistics. VYRO must only mark these values as server-provided when it has actually received and processed the relevant standard statistic updates. If no usable value is received, display `Недоступно`; do not infer kills/deaths from entity disappearance, combat text, scoreboard text, or hidden server state. No attempt should be made to bypass server restrictions or inspect data not sent to the client.
- **Suggested data model:** maintain per-server/per-world `lastKnownStats` for `DEATHS`, `MOB_KILLS`, and `PLAYER_KILLS`, plus a source/availability flag and last-update time. Preserve server/world namespaces separately. Read the current nickname live from the authenticated/local session profile; do not use nickname as the server/world identity. Keep VYRO's own accumulated playtime separate from server-synchronized Minecraft stat counters.
- **References:** Yarn 1.21.11+build.5 `StatisticsS2CPacket` API; Yarn 1.21.11+build.5 `Stats` API; Yarn `StatHandler` and `ServerStatHandler` APIs; Fabric 1.21.11 networking guide explaining the client/server packet model. These references establish the public API/data path, but do not replace runtime testing against vanilla, singleplayer, and representative custom servers.
- **Status:** source/API research only. No VYRO code was imported or changed; no build or runtime test was performed. Decision 149 remains accepted/planned, not implemented.

### Decision 149 — implementation research: exact statistic API and capture strategy

- **API path verified against Yarn 1.21.11 documentation:** StatisticsS2CPacket is a record containing Object2IntMap<Stat<?>> stats; the packet listener contract is ClientPlayPacketListener.onStatistics(StatisticsS2CPacket), implemented by ClientPlayNetworkHandler.onStatistics. The packet type is server-to-client (S2C) and is the normal vanilla synchronization path.
- **Counter identifiers verified:** Stats.DEATHS, Stats.MOB_KILLS, and Stats.PLAYER_KILLS are custom-stat identifiers. The corresponding typed stat values are resolved through Stats.CUSTOM.getOrCreateStat(identifier); StatHandler.getStat(Stat<?>) is the accessor. Do not treat the Identifier itself as the integer counter.
- **Recommended capture point:** observe vanilla onStatistics processing without replacing Minecraft's stat handler. A small mixin/injection at the tail of the handler (or a supported Fabric event if one exists for this exact version) can read the updated StatHandler values and hand a compact snapshot to VYRO's statistics service. Confirm the exact client accessor and method signature against the project's pinned Yarn build before coding. Do not overwrite or cancel vanilla packet handling.
- **Update semantics:** each packet carries a map of stat entries; only keys present in that packet should be considered updated. Read current values from the vanilla StatHandler after packet processing. Persist a snapshot per target and compare values only when the target identity is unchanged. On first observation, initialize a baseline; on decrease, record a reset/re-baseline and never add a negative delta. Do not repeatedly add cumulative values.
- **Target separation:** use the active connection identity for multiplayer and save-folder identity for singleplayer. Keep these in disjoint namespaces. Nickname is presentation metadata, not an identity key. If a server alias or address changes, do not silently merge records; require a deliberate identity migration rule.
- **Minimum test matrix before declaring completion:** (1) fresh singleplayer world, (2) reopen the same world and verify persistence, (3) second singleplayer world remains separate, (4) connect to server A then server B and verify separation, (5) reconnect to A and verify continuity, (6) packet containing only a subset of counters does not zero untouched counters, (7) stat reset/decrease is handled without negative totals, (8) disconnect/client shutdown flushes local playtime and snapshots, (9) server that does not provide usable statistics displays unavailable rather than fabricated values.
- **Repository inspection:** searched the current VYRO branch for StatisticsS2CPacket and StatHandler; no existing implementation was found in the indexed source results. This supports that the feature is still unimplemented, but a full local build/source audit is still required before coding.
- **Documentation references:** Yarn 1.21.11 StatisticsS2CPacket, ClientPlayNetworkHandler.onStatistics, Stats, StatType.getOrCreateStat, and StatHandler.getStat API documentation. The precise build used by VYRO must be checked before implementation; documentation builds queried during this research include Yarn 1.21.11+build.1 through build.4.
- **Status:** API/design research only. No VYRO source code changed, no mixin added, and no build/runtime tests performed.

### Decision 149 — VYRO integration preflight (current branch configuration)

- **Pinned project toolchain verified from gradle.properties:** Minecraft 1.21.11; Yarn 1.21.11+build.6; Fabric Loader 0.20.1; Fabric API 0.141.7+1.21.11; Java 21. This is newer than some API documentation builds consulted earlier, so implementation must compile against the pinned build. Yarn build.6 API pages confirm the same Stats constants and StatType API.
- **Existing mixin infrastructure verified:** build.gradle configures the Mixin annotation processor and refmap; fabric.mod.json loads vyro.mixins.json; the mixin config package is studio.minereal.vyro.mixin and currently lists AutoFishPacketMixin. That mixin demonstrates the project's established ClientPlayNetworkHandler injection pattern. A future statistics hook should be registered in this existing config, not create a second mixin system.
- **Current client entrypoints:** VyroFpsEngine and VyroClickGui are both registered as client entrypoints. VyroFpsEngine already registers client lifecycle/world events and performs shutdown handling; this is a natural home for a statistics service lifecycle, while the separate Statistics screen should be opened from the GUI navigation.
- **Integration constraint:** preserve the existing mixin configuration and refmap. Add only a narrowly scoped statistics hook, keep packet processing vanilla-owned, and ensure the callback is safe if a target/world is not yet resolved. Do not initialize persistent storage from the network thread; marshal snapshot handling to the client thread if the injection context requires it.
- **Status:** configuration/source inspection only. No project code or build files changed; no build or runtime test performed.
### Decision 149 — final API verification for implementation (Yarn 1.21.11+build.6)

- **Exact packet contract:** `StatisticsS2CPacket` is a record whose `stats()` accessor returns `Object2IntMap<Stat<?>>`. Yarn 1.21.11+build.6 documents `ClientPlayNetworkHandler.onStatistics(StatisticsS2CPacket)` as the client packet listener implementation. This matches the project's exact configured mappings.
- **Exact local stat access:** `ClientPlayerEntity.getStatHandler()` is public in Yarn 1.21.11+build.6 and returns `StatHandler`; `StatHandler.getStat(Stat<?>)` returns the current integer value. `ClientPlayerEntity` stores the stat handler privately, so use the public getter rather than an accessor mixin.
- **Exact custom stat resolution:** `Stats.DEATHS`, `Stats.MOB_KILLS`, and `Stats.PLAYER_KILLS` are `Identifier` constants; `Stats.CUSTOM` is the `StatType<Identifier>` registry. Resolve each typed stat with `Stats.CUSTOM.getOrCreateStat(Stats.DEATHS)` (and the corresponding other identifiers), then read it via `client.player.getStatHandler().getStat(stat)`.
- **Safer hook behavior:** use `@Inject(method = "onStatistics", at = @At("TAIL"))`; after vanilla has applied the packet, read the player's `StatHandler` through the public getter. Check that the player and current target exist before capturing. This avoids depending on packet internals for aggregation and avoids replacing vanilla state. The injection should remain on the client packet-processing thread; if any persistence work is moved off-thread, pass an immutable snapshot only.
- **UI integration finding:** the existing `ClickScreen` renders a category-filtered feature list and routes action features from its `mouseClicked` handler. A separate `statistics` action feature can be added to the existing `Интерфейс` category and routed to a dedicated `StatisticsScreen`; this avoids adding a new sidebar category or crowding the compact mobile layout.
- **Persistence design note:** the earlier approved requirement calls for local JSON records. Use Gson (already available transitively with Minecraft) with an explicit schema version, write to a sibling temporary file and replace the previous file atomically where supported. Do not silently fall back to mixing records if a save fails; surface a log warning and preserve the last valid file.
- **Sources:** Yarn 1.21.11+build.6 API pages for `StatisticsS2CPacket`, `ClientPlayNetworkHandler`, `Stats`, `StatType`, `StatHandler`, and `ClientPlayerEntity.getStatHandler`.
- **Status:** exact API and UI integration points verified; no VYRO code changed, no build or runtime test performed. Implementation remains pending.

### Decision 149 — Statistics implementation package 1

- Added a dedicated Статистика action in the existing Интерфейс category and a separate screen with the current target's playtime, session duration, session count, nickname/UUID, game version, mode, dimension, last activity, kills and deaths.
- Added local JSON persistence. Multiplayer records use normalized connection addresses; singleplayer records use the integrated world's save path. These namespaces remain distinct and are never aggregated.
- Added client-tick session accounting and shutdown flushing. Singleplayer reads the local vanilla stat handler; multiplayer values are accepted only after vanilla processes a statistics packet. The mixin injects at TAIL and does not replace or cancel vanilla handling.
- Writes use a sibling temporary file and atomic replacement where supported. If an existing statistics file cannot be parsed, writes are disabled to preserve it.
- Validation status: source changes committed; compilation and runtime behavior are not yet verified. Follow-up tests must cover separate worlds/servers, reconnect persistence, server stat availability and shutdown flushing.

- Post-implementation review: the overview uses the already accumulated playtime counter directly (the live session timer is displayed separately), preventing the current session from being double-counted. The activity timestamp is labelled as last activity, not last login.

- Build feedback from run 51878120171 identified one compile error: the configured Yarn 1.21.11 `GameVersion` type does not expose `getName()` in this mapping set. Replaced that call with the public `MinecraftClient.getGameVersion()` accessor; rebuild queued on the follow-up commit.


#### Statistics follow-up — session boundary accounting
- Fixed the final partial tick being omitted from accumulated playtime when leaving a server/world, switching targets, or shutting down.
- If a world/server identity cannot be resolved during a client tick, close and persist the previous session instead of leaving it active and potentially counting a disconnected gap.
- Rebuild and runtime verification required; no device test is implied by source changes.


#### Statistics build verification — session-boundary fix
- GitHub Actions run 51878792383 completed successfully for commit e4d6287c564cc6ea0d2dbfb9515971c55bf9fdc5; all build and JAR-upload steps passed.
- Downloaded artifact archive and inspected its contents: contains vyro-fps-engine-0.2.0.jar and the sources JAR; the binary includes StatisticsService, StatisticsScreen, StatisticsPacketMixin, and vyro-fps-engine-refmap.json.
- Confirmed the statistics action is registered in the existing Interface category, opens StatisticsScreen, and StatisticsService is initialized, tick-registered, and shut down through client lifecycle callbacks.
- This verifies packaging and source wiring only; Minecraft runtime behavior and POCO X8 testing remain unverified.


#### Statistics UI responsiveness review
- Reworked the dedicated Statistics screen to fit short Android/launcher GUI viewports: the list is now clipped and scrollable with mouse wheel and keyboard navigation (arrows, Page Up/Down, Home/End).
- Removed the raw player UUID from visible UI; UUID remains stored internally as metadata, while the screen displays the requested current nickname.
- Build and runtime verification required for this UI change.


#### Statistics UI build verification — responsive screen
- Commit: `251aab5e4e5033b87939fa760bcf979af1ddfa08`.
- GitHub Actions run `51879111852` completed successfully; all steps passed, including `Build mod` and `Upload mod JAR`: https://github.com/neverlol0571-ux/VYRO-FPS-Engine/actions/runs/51879111852.
- Artifact `vyro-fps-engine` (ID `17885465590`, 380,408 bytes) downloaded and inspected. JAR: `vyro-fps-engine-0.2.0.jar`; SHA-256: `ddd57ec7c6f6410c9387f0d91a61ab02bd1e73e01a60fada4ba12b34bfce59fd`.
- Confirmed JAR contains StatisticsScreen, StatisticsService, StatisticsPacketMixin, mixin refmap and Fabric metadata. Bytecode inspection confirms the screen overrides the mouse-scroll and key handlers. Sources JAR contains corresponding Java sources (Loom remaps source names to intermediary mappings).
- Target metadata remains Minecraft 1.21.11, Java 21+, client-only Fabric mod, GPL-3.0-only.
- Build/artifact verification passed. In-game behavior and POCO X8/MojoLauncher runtime compatibility remain unverified; requires manual launch test.


#### Statistics scroll-boundary consistency
- Unified the visible-row calculation used by rendering, mouse-wheel scrolling, and keyboard navigation. This prevents the scroll limit from disagreeing with the actual clipped list area on compact screens.
- Build verification required for this follow-up.


#### Statistics keyboard-scroll consistency follow-up
- Static audit found that mouse-wheel and render paths used the shared `visibleRows()` calculation, while keyboard navigation still used a separate height formula. On compact viewports this could produce a different maximum scroll position.
- Updated keyboard navigation to use the same `visibleRows()` helper as rendering and mouse-wheel scrolling. This keeps Up/Down, Page Up/Down, Home/End, wheel scrolling, and the clipped visible list on one consistent row count.
- Yarn 1.21.11+build.6 confirms the Screen/Element `keyPressed(KeyInput)` and `mouseScrolled(double,double,double,double)` callback signatures; this source review does not substitute for an Android/Minecraft runtime test.
- Also audited StatisticsService target namespaces and persistence: singleplayer save roots and multiplayer addresses use distinct prefixed keys; disconnect/target-change/shutdown close and save the active session; JSON writes use a temporary sibling and atomic replacement where supported. Runtime behavior remains unverified.


#### Statistics keyboard-scroll fix — build verification and counter audit
- Code commit: `749e4e8d4305bd642a12a2fe21baa05145e74a79`; GitHub Actions run `51879889578` completed successfully for this exact head commit. Build artifact `vyro-fps-engine` (ID `17885382377`) was published; archive digest: `sha256:1590ed93d10ef7223bb5a5bb0be49a9bbd61fa31ff58d62146a2ec48475d7953`.
- Re-fetched the branch source and confirmed keyboard navigation now uses the same `visibleRows()` helper as rendering and mouse-wheel scrolling.
- Counter audit: singleplayer reads the local player's vanilla StatHandler during client ticks; multiplayer reads the updated StatHandler after vanilla handles `StatisticsS2CPacket`. Deaths, mob kills and player kills are read as current values rather than incremented from packet deltas, so a server/world stat reset is reflected instead of producing negative or duplicated deltas. If no multiplayer statistics packet arrives, the UI keeps the values marked unavailable rather than inventing them.
- Yarn 1.21.11+build.6 documentation confirms `StatType.getOrCreateStat` and `StatHandler.getStat(Stat<?> )` are available. References: https://maven.fabricmc.net/docs/yarn-1.21.11+build.6/net/minecraft/stat/StatType.html and https://maven.fabricmc.net/docs/yarn-1.21.11+build.6/net/minecraft/stat/ServerStatHandler.html.
- This is source/API/build verification only. No live multiplayer server, singleplayer runtime, persistence-across-relaunch, or POCO X8/MojoLauncher test has been performed.


#### Statistics persistence hardening — defensive JSON recovery
- Static audit found that syntactically valid JSON can still contain a null record value or nullable/malformed fields. A null record could otherwise reach the tick/packet path and cause a NullPointerException; null display strings could also leak as literal "null".
- Updated StatisticsService initialization to recover null values for valid record keys as empty records, normalize nullable strings, and clamp negative persisted playtime, timestamps, session counts, and counters to zero.
- If a persisted map contains a null or blank record key, VYRO disables writes and preserves the original file rather than silently discarding that entry. A malformed/unreadable JSON document continues to disable writes as before.
- Code commit: `a7b31081db82a06675fea4cae4b8a8f3f17afb2b`.
- Build verification is pending. This is defensive source hardening; it does not replace tests with malformed JSON fixtures or Minecraft runtime persistence tests.


#### Statistics persistence follow-up — null-root JSON protection
- Extended the persistence guard to handle a file whose entire JSON value is `null`. Gson treats that as a valid null result rather than a parse exception; without an explicit guard, the next save could replace the original file with an empty map.
- Initialization now disables writes and preserves the existing file when the root JSON value is null. The defensive recovery changes and this follow-up are source-level safeguards; malformed-file fixture tests and in-game persistence tests remain outstanding.
- Follow-up code commit: `0cd8753dab511e6d8afb8ee7c4801c5351e8959d`.


#### Statistics target resolution — active multiplayer connection fallback
- Static API audit found a robustness improvement for multiplayer target identification: the active connection exposes its own `getServerInfo()`, in addition to the client's current server-list entry.
- `StatisticsService.resolve` now falls back to `MinecraftClient.getNetworkHandler().getServerInfo()` only when `getCurrentServerEntry()` is null. The server address remains the stable multiplayer record key; singleplayer save-root keys remain separate.
- Removed an unnecessary scope block from the persistence loader while making the change.
- Yarn 1.21.11+build.6 documents both `MinecraftClient.getNetworkHandler()` and `ClientPlayNetworkHandler.getServerInfo()` as public nullable accessors: https://maven.fabricmc.net/docs/yarn-1.21.11+build.6/net/minecraft/client/MinecraftClient.html and https://maven.fabricmc.net/docs/yarn-1.21.11+build.6/net/minecraft/client/network/ClientPlayNetworkHandler.html.
- Code commit: `af43201970381ff9e5efe6c50f0beaeb5d76f474`. The current branch tree, including this change, compiled successfully in GitHub Actions run `51880606825` (Build #530); live connection behavior remains untested.


#### Statistics reconnect freshness — multiplayer counters await a new packet
- Static review found that the persisted `available` flag could survive disconnect/reconnect. On a server that had not yet sent a new statistics packet, the screen could present old saved counters as current.
- When a new multiplayer session starts, its record is now marked unavailable with source `ожидание статистики сервера`. The existing post-vanilla `onStatistics` hook restores availability only after a fresh server statistics packet is processed. Singleplayer continues to read local StatHandler values each tick.
- Code commit: `348628e71e2fdef8cedb6b9733b10be4e57ff233`. The current branch tree, including this change, compiled successfully in GitHub Actions run `51880606825` (Build #530); reconnect behavior still requires live server testing.



#### Statistics reconnect freshness — build verification
- The reconnect-freshness implementation from code commit `348628e71e2fdef8cedb6b9733b10be4e57ff233` is included in the branch tree built by GitHub Actions run `51880606825` (Build #530), which completed successfully for head `788cfe27dbb6c9379f1f3367bba2cf8c873d939f`.
- All workflow job steps completed successfully, including **Build mod** and **Upload mod JAR**. Artifact `vyro-fps-engine` was published (ID `17885502644`, 381,876 bytes; archive digest `sha256:a91363637aa24b19acb4d1959abe11a5858a6001a5b09effafa33297d9f0d468`).
- Lifecycle wiring was rechecked: StatisticsService initializes during client initialization, ticks at END_CLIENT_TICK, and saves during CLIENT_STOPPING. The separate Statistics screen is connected from the VYRO interface.
- This verifies compilation and artifact publication for the current branch tree, not in-game behavior. Singleplayer/server switching, live multiplayer stat packets, persistence after relaunch, compact-screen behavior, and POCO X8/MojoLauncher compatibility still require runtime testing.



#### CI test race — asynchronous model memory release
- Build #531 reached compilation, JAR remapping, and the test task; it failed because one existing VNAE runtime test asserted the memory budget was zero immediately after a latch signalled from inside the model's `close()` callback.
- The runtime intentionally releases the reserved memory immediately after that callback returns on its worker thread. The test therefore raced the callback latch against the following accounting operation; this was a test synchronization issue, not a reported production-code failure.
- Updated `VnaeAiRuntimeTest.idleCloseDisposesModelOffCallerThreadAndReleasesBudget` to wait (with a bounded two-second deadline) for the asynchronous budget release before asserting zero. Model disposal must still occur off the caller/client thread.
- Test-only commit: `c01fefb078513b919361929ecf9a16fefc9941bf`. The follow-up CI run must confirm the fix; no successful rerun is claimed yet.

#### Statistics packet subset handling — per-counter availability
- Static audit found that the multiplayer callback marked deaths, mob kills, and player kills available after any statistics packet, even when that packet contained only an unrelated or partial set of statistic keys. This could expose a stale or default value as if the server had just supplied it.
- The post-vanilla callback now passes the actual `StatisticsS2CPacket` to `StatisticsService`. Each tracked counter is updated and marked available only when its exact `Stat<?> ` key is present in that packet; absent counters retain their previous persisted value but remain unavailable until their own key is received in the current connection.
- Singleplayer continues to read the complete local StatHandler snapshot. On multiplayer reconnect, all three per-counter availability flags are reset. The combined kill total is shown only after both mob-kill and player-kill values have been received.
- Existing records from older versions intentionally do not inherit the old single `available` flag: their multiplayer counter availability starts false until the corresponding statistic is freshly synchronized. This avoids treating historical values as freshly confirmed after upgrade.
- Code commits: `18d29a359b2ec1da2ef213e24c1510e91305b9c2` and `3db77a6ebbf046eae77dd04e921ae0cf72f171bd`.
- Validation pending: run the pinned Minecraft 1.21.11/Fabric build and tests, then inspect the produced artifact. Runtime testing against packets containing partial stat sets and servers that omit statistics is still required.


#### Statistics current-session consistency
- Follow-up review found that the live session display used the full monotonic interval since session start, while accumulated playtime caps each tick gap at five seconds to avoid counting long application/device suspensions. Those values could diverge after a long pause.
- Changed the live session display to derive from the same capped per-tick deltas as total playtime. The current partial tick is included with the same five-second cap; session accumulation resets on target changes and closes with the final capped delta.
- Added a unit test confirming current-session and total-time accounting use identical pause handling. Build verification is pending; runtime persistence and Android suspend/resume behavior still require in-game testing.



#### Statistics legacy-record migration — UUID-verified
- The original pre-UUID record-key format was verified from the actual source diff for commit `c5c7240506591b2bf8c13f26521c89aeaffdd142`: singleplayer used `sp:` + SHA-256 of `world:<normalized-save-root>`; multiplayer used `mp:` + SHA-256 of `server:<normalized-address>`.
- New keys add the player's UUID. To avoid silently abandoning older records, the service now computes the exact legacy key alongside each new key and migrates a legacy record only when its stored UUID exactly matches the currently connected profile.
- Migration is skipped if a new-format record already exists, if the legacy record is absent, or if the stored UUID is blank/different. Ambiguous records are preserved under their original key rather than assigned to the wrong profile. A successful in-memory migration is immediately saved using the existing temp-file/replace path.
- Code commit: `6b3b7d5401e2c4c04f9bb16336801c543c2311`. Build verification pending. This change does not guarantee migration of records created by versions that never stored a UUID; those remain preserved but are not automatically attributed.

## Reference research PDFs — shader modes and menu redesign

The following research PDFs are the canonical design/reference inputs for the next VYRO version. Review them before implementing the related features; carry their accepted requirements into the implementation and verification checklist.

- `docs/references/6режимов.шейдоров.pdf` — six shader quality modes, their intended visual/performance tiers, emergency disable behavior, and related shader requirements. Treat performance targets as goals to validate, not guaranteed FPS.
- `docs/references/меню.PDF` — full VYRO menu/HUD redesign research, including the requested visual direction, usability, code/menu audit, and fixes for confirmed bugs.

Implementation and reuse rules:
- These PDFs are reference specifications, not blanket authorization to copy third-party code or assets. Before reusing any mod/library/shader/resource-pack implementation, verify its exact source, revision, license, attribution requirements, dependencies, Minecraft/Fabric version, and Android/MojoLauncher compatibility. Preserve required notices and comply with the applicable license.
- In the next-version implementation pass, explicitly review both PDFs and update the relevant function decisions/checklist with what is implemented, deferred, or blocked. Do not silently omit requirements.


## Decision 150 — Full VYRO interface redesign (accepted, 2026-12-27)

| 150 | Full UI and HUD redesign | Accepted; implementation pending | UI / HUD | Redesign all VYRO menu screens, settings, statistics, secondary screens and in-game VYRO HUD/overlays using a black/purple base, orange/light-green accents, restrained iridescent gradients, glass-inspired panels and subtle optional sparkles. Preserve usability, touch/keyboard/mouse input, responsive layouts and high contrast. Provide reduced-effects/opaque fallbacks. Audit every screen and HUD renderer for layout, navigation, lifecycle, null-safety, leaks and performance issues. The crosshair may receive only a subtle purple glow and restrained movement feedback; no separate crosshair editor. Do not promise 30+ FPS without measurements. Follow the detailed specification in `docs/UI_REDESIGN_SPEC.md`; verify Minecraft 1.21.11 Yarn APIs rather than relying on outdated API names. |

