<!-- Strategy: dynamic / self-driven entities (items, enemies, projectiles) / The first enemy landed: `Goomba` — a *placed* entity, not a dispensed one (added 2026-09) -->
### `EnemyAnimator`: singleton, unlike the player's per-suit animators
`EnemyAnimator<A, E>` (shared) owns the per-mode asset cache, the quad build and the texture swap;
a concrete animator (`GoombaAnimator`, `@Singleton`) supplies only three things: its folder name, its
assets record type, and `frameTexture(enemy)` — "which sprite is this enemy showing right now". That
is deliberately the ROM's split: `Objects_Frame` and the `Var5/Var7` accumulator are **per-object
slots** (so they stay in the entity, with the ported cadence), while the draw routine
`GroundTroop_Draw` is **shared code** serving every ground-troop mode.

It can be a singleton precisely because it holds no per-entity state — the player's animators are
prototypes only because each holds that player's animation clock. Two consequences:
- The asset cache is keyed by mode and must be **cleared per level** (textures belong to the scene's
  asset manager): `GoombaMotionManager.reset()` calls `animator.reset()` on top of the interface
  default.
- The entity calls `applyCurrentFrame` only on the tick the frame actually flips, so the animator
  needs none of the player's `lastRendered*` bookkeeping.

Frame-cycle length comes from the descriptor (`animator.walkFrameCount(goomba)`), not a constant, so a
mode with three frames animates without touching the cadence. The ROM hardcodes the 2-frame case as
`(Objects_Var5 >> 2) & 1`.
