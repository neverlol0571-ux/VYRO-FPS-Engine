# VNAE reversible settings transactions

## Purpose

This module provides the safety boundary for a future Minecraft 1.21.11 settings adapter. It is intentionally independent of Minecraft classes so policy and rollback behavior can be unit-tested without a game runtime.

## Contract

- Only the explicit allowlist is represented: cloud quality, particle density, and render distance.
- One setting changes by one step at a time.
- No second change is allowed until a comparable frame-p95 measurement window verifies the first.
- If the measured p95 is invalid or regresses beyond the larger of 5% or 1 ms, the pending change is rolled back.
- Original user values are captured once and restored by `restoreAll()`.
- No resolution, simulation distance, controls, resource packs, shader packs, third-party options, world state, or network state are modified.
- Adapter exceptions are contained; they do not escape into the render or tick loop.

## Integration requirements

The Minecraft-specific adapter must be verified against the exact Yarn 1.21.11 mappings and must run on the client thread when reading/writing game options. Measurement must happen over a stable scene/window; do not compare unrelated camera angles or world transitions. The adapter must call `restoreAll()` on VNAE disable, disconnect, world change, and shutdown.

This commit does not yet wire a Minecraft options adapter. Until that adapter is implemented and tested on the target launcher, VNAE remains recommendation-only and no game setting is automatically changed.
