<!-- Strategy: dynamic / self-driven entities (items, enemies, projectiles) / Para-Goomba — `OBJ_PARAGOOMBA = $73` (SMB3-4, 2026-10) -->
### Two stomps to kill — the slot is rewritten, not replaced

The first stomp does **not** kill it. `PRG000_D2B4` (`prg000.asm:3940`, the normal stomp path) tests the
collide-table entry's upper byte **with no attribute gate**, and for `$73` the entry is `$0872`, so it:
bounces the player `-$40`, awards `Score_Get100PlusPts`, overwrites `Level_ObjectID,X` with
`OBJ_GOOMBA`, **increments `Objects_HitCount` back**, zeroes `YVel` and returns. From the next frame the
object genuinely *is* a Goomba. The second stomp then finds `$72` with `OA3_SQUASH` and runs the
flattened 16-frame death already ported in `Goomba`.

> The `smb3.asm:3139` comment that `OCSPECIAL_KILLCHANGETO` "requires `OA3_DIESHELLED`" is **misleading**:
> that gate applies only to bump-from-underneath (`prg000.asm:3628`) and `Enemy_Kill`
> (`prg000.asm:6010`), not to the normal stomp — which is the path that governs de-winging.

Port shape:

- `ParaGoomba.onCollisionFromAbove` awards `SCORE_100`, bounces the player, hands the slot over and sets
  `expired`. It implements **none** of the aftermath — no fall, no grounding, no walk.
- `ParaGoomba.handSlotOverToAGoomba(hitCooldownTicks)` is the shared half of **both** defeat responses
  (see the tail-attack section): it builds the `Goomba` from the *live* pixel position, hands it the slot
  and registers it, returning it so the caller can act on it.
- `Goomba.adoptSlotOf(pixelX, pixelY, facingRight, hitCooldownTicks)` is the port of the in-place ID
  rewrite. It carries the **live sub-tile position** (the constructor's `Offset` is whole tiles and would
  snap a mid-air de-winging), carries `facingRight`, and starts `YVel` at rest per `PRG000_D31E`. It also
  sets an `adoptedSlot` flag that makes `spawnIntoScene` skip `faceClosestPlayer` (the direction is
  already settled) and `eraseFromBakedTexture` (the Para-Goomba already erased that cell).
- **`Objects_Timer2 = 8` is not optional.** The replacement appears inside the player who just stomped
  it, so without a brief hit-cooldown one stomp chains straight into squashing it and the enemy dies in
  one hit. `Goomba.hitCooldownTicks` ticks down in `motionUpdate` and folds into `isHittable()`, which is
  what keeps it out of the broadphase — structurally the same thing the ROM does by gating
  `Player_HitEnemy` on the timer (`prg000.asm:3685`).
- **Single-instance spawn.** `EnemySpawner.spawn()` is the level-setup pass and *resets* every enemy
  manager and animator first, which is wrong mid-level. New: `EnemySpawner.spawnOne(EnemyLevelObject)`,
  reached through `ActiveObjectGrid.spawnEnemy`, which registers one enemy and disturbs nothing else.
  The manager's per-tick pass then builds its sprite and starts inserting it into the broadphase.
