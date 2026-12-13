<!-- Strategy: dynamic / self-driven entities (items, enemies, projectiles) -->
## Second consumer landed: `SuperMushroom` — a world-colliding item (added 2026-09)

`SuperMushroom` (`game/object/level/reward/SuperMushroom.java` + `SuperMushroomMotionManager`)
is the predicted "genuinely different" second `ActiveLevelObject`: an item that **walks on
tiles**, validating the interface against the leaf's "ignores tiles" behaviour. Built by
mirroring the leaf's structure (entity + manager + `ActiveObjectGrid` broadphase + score popup
co-render + dispensing switch case) but with the mushroom's own dasm motion.

### dasm blueprint (prg001 `ObjInit_PUpMush` / `ObjNorm_PUpMush`; prg000 `Object_Move`)
Two phases inside the single `tick()` (not `PopAnimation` — same reasoning as the leaf):

1. **Rise = `PowerUp_DoRaise`.** `Objects_Timer` starts `$3d` (61f). While `>= $2d` it holds
   still (the bumped block still hides it, ~16f). Below `$2d` it creeps up **1 px every 3
   frames** (`Objects_Var1` cycles 2→0, `Objects_Y--` on underflow) — emerges ~one tile.
   Un-collectable until `Objects_Timer2 = $10` elapses (`PowerUp_DoHitTest`).
   > **CORRECTED 2026-10 (SMB3-15).** The block spawns the mushroom at **block Y − 1**
   > (prg001.asm:2282-2289), so the 15 px creep ends exactly on the block top. During the hold
   > `PowerUp_DoRaise` branches out before drawing **and** before `PowerUp_DoHitTest`. `Timer2` runs
   > out on the last hold frame, so the **first rise frame is already collectable**. No "far enough
   > out" gate exists: the real limit is the `OAT_BOUNDBOX01` box (`1, 13, 2, 8`), shared by every
   > block power-up via `RewardLevelObject.powerUpBoundsAt`. A player standing on the block meets it
   > with exactly 4 px showing (k = 3, tick 23). From below it is never reachable. The ROM's
   > `ObjectObject_Intersect` is inclusive while `AxisAlignedBoundingBox.intersects` is half-open and
   > the player box keeps the ROM's literal extents, so the power-up box absorbs both missing pixels:
   > X `[x, x+15)`, Y `[y+1, y+11)`. `PowerUpBoundsTest` pins it against a transcription of the ROM
   > test at every whole-pixel offset. The creep also used to land one frame late (timer read before
   > its decrement); it now moves on the same frame the hit test first runs. The 16-frame protection is
   > one shared `PowerUpCollectProtection`. See `bug-fixes/the-mushroom-was-collected-inside-the-block.md`.
2. **Move = `ObjNorm_PUpMush` + `Object_InteractWithWorld`.** Gravity `OBJECT_FALLRATE = $03`/f
   capped at `OBJECT_MAXFALL = $40` (4 px/f). Once grounded with `XVel == 0`,
   `PowerUp_BounceXVel` kicks a constant `$10` (1 px/f) **away from the player** (direction from
   `Mushroom_SetFall`: object left-of-player → rolls left, else right). Rests on solid floors;
   `Object_AboutFace` reverses `XVel` at walls. All velocities 4.4 FP (`/16` = px/f).

### World collision: reuse `StaticEnvironmentCollisionGrid`, don't reinvent
The item resolves tiles against the SAME grid the player uses. The player-facing probe methods
(`collidesAtOffset`, `handleCollision`) are **player-relative** (`fromPlayerOffset`) — do NOT use
those for objects. Instead use the ABSOLUTE-coordinate accessor:
`grid.getLevelObjectAt(Coordinates.of(col, row)).isCollidable()`. Fetch the grid lazily from any live
`LevelScenePlayer` (`gameEngine.getPlayers()` → instanceof → `getCollisionGrid()`); all players
index identical tiles. Treat out-of-columns / below-world as solid, above-world as open.
> **CORRECTED 2026-10 (SMB3-1).** Out-of-columns is **open**, not solid, for objects: the ROM's
> `Object_DetectTile` reads tile `$00` for any X off the level. Only the player's probes
> (`collidesAtOffset`) keep the sides solid. See `bug-fixes/enemies-bounced-off-the-level-edge.md`.
Ground probe: solid tile under feet-center (`floor((y+16)/16)` at center column) → snap
`pixelY = feetRow*16 - 16`, `yVel = 0`, `grounded = true`. Wall probe: solid tile at the
leading edge (right edge `floor((x+15)/16)` when moving right, else `floor(x/16)`) at vertical
mid-row → reverse `xVel`, don't advance into the wall this frame. This confirms the KB's
prediction: **world collision is composed into the specific entity, NOT baked into a shared
base** — `SuperLeaf` still ignores it. If/when a 3rd walker arrives, extract a `WorldCollision`
mixin/helper (the ground+wall probe pair above) rather than a monolithic base class.

### Manager difference vs. leaf
Identical to `SuperLeafMotionManager` except the broadphase insert is gated on
`mushroom.isCollectable()` (the `Objects_Timer2` window), so an emerging mushroom cannot be
picked up. Sprite is symmetric 16×16 (`sprites/reward/mushroom/mushroom_normal.png`), so
`positionSprite()` needs NO mirroring (dropped the leaf's negative-X-scale flip). Reward is
`SCORE_1000` (`PUp_GeneralCollect` → `Score_PopUp #$09`), same as the leaf. Grow/Super-suit
grant from `ObjHit_PUpMush` is still deferred (mirrors the leaf's deferred Raccoon grant).

### Build/test note
Maven wrapper on Windows/PowerShell must be invoked as `.\mvnw.cmd` (bare `mvnw.cmd` is not on
PATH). `.\mvnw.cmd test` → 29 tests green after this change.

---
