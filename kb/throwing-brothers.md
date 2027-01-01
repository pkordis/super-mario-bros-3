# Throwing brothers - Knowledge Base (SMB3-113)

The level enemies who walk a short patrol, keep facing the player and throw things: the Boomerang Brother and the
Hammer Brother (SMB3-142) now; the Fire and Sledge Brothers later. How a Hammer Bro battle ends is in
`kb/hammer-bro-battle.md`. The world map brothers are a different thing (`kb/world-map-runtime.md`,
section 9).

Velocities are in 16ths of a pixel per tick, as everywhere else.

## The family

`game/object/level/enemy/brother/base/ThrowingBrotherFamilyEnemy` (extends `GroundWalkingEnemy`,
`ClosestPlayerAware`) holds what the brothers share:

- **Body and figure.** The tracked position is the top of a 16 x 16 body, the lower half of a 16 x 32 figure, so the
  ground and wall probes of `GroundWalkingEnemy` work unchanged. `figureTopLeft()` is 16 px above it. The hit box is
  12 x 24 at (2, 2) from the figure's top-left; a stomp is measured from the figure's top (`getStompReferenceTop`).
- **Facing.** `faceClosestPlayer()`: right when the closest player's X is at or right of his. Facing does not follow
  the walk direction: a brother walks backwards half the time.
- **Arm and hand.** `throwProjectile()` raises the arm for 15 ticks, then puts `newProjectile()` in the hand if a slot
  is free and every sprite of the figure is on the screen (the arm goes up either way). The hand is 8 px behind his
  back (X + 8 facing left, X - 8 facing right) and 3 px below the figure's top.
- **Off screen.** `isHorizontallyOffScreen()`: either 8 px column outside the screen. `isAnySpriteOffScreen()` adds
  the two 16 px sprite rows, drawn 8 and 24 px below the figure's top.
- **Hits.** Touching him from the side or below hurts. A stomp knocks him off his feet where he stands
  (`new EnemyKnockMotion(STILL)`), with the kick sound and `nextHighKillChainReward()`: the chain rung four above the
  usual stomp (1000 points on a first stomp), the chain itself advancing by one. Tail, kicked shell, star, slide and a
  block bumped under him kill him as a Goomba is killed (`EnemyKnockMotion`, 100 points or the chain).
- **Drawing.** The art faces left and is mirrored for the right. A beaten brother shows the first raised-arm frame
  upside down; the flipped figure is lowered by a tile so the art stays over the body (the art's bottom 8 rows are
  empty).

Each brother supplies `patrol(levelTicks)` (walking, hopping, deciding to throw) and `newProjectile()`. A throw is
refused while `isTooFarOffScreenToThrow()`: any sprite off the screen by default (`isAnySpriteOffScreen`), only a
column off it for the Hammer Brother.

## The Boomerang Brother

`enemy/brother/boomerang/BoomerangBrother`, with `BoomerangBrotherAnimator` and `BoomerangBrotherMotionManager`.
`EnemyType.BOOMERANG_BROTHER_GREEN` / `_BLUE` (level scene), `LevelObjectTypeMultiTiled.BOOMERANG_BROTHER`, mode
`ThrowingBrotherMode` (`data.mode`, `GREEN` when absent; the look only). `EnemyType.BOOMERANG_BRO` stays the world map
NPC. In the editor his stamp is 1 x 2 cells with the rendering starter on the lower cell.

One tick, in this order:

1. The arm timer and the patrol timer count down.
2. He moves by the speed set on the previous tick, then gravity. Walls stop him but do not turn him; ceilings do not
   stop a hop. Landing as any ground enemy.
3. A block bumped under him knocks him off.
4. On every 16th level tick (`LevelFrameCounter`) he faces the closest player.
5. The patrol: stages 0 to 3, stop, walk right, stop, walk left. A stop sets X to 0; when its timer is out the next
   stage starts with 64 ticks. A walk sets X to +8 or -8, advances the walk counter by 2 (the legs change every 8
   walking ticks), may hop, and when its timer is out the next stage starts with 16 ticks. So a walk lasts 64 ticks
   (32 px), a stop 16, the cycle 160 ticks inside a 32 px span. A new brother starts on a random stage with its timer
   out.
6. Hop: on a walking tick that is a multiple of 256 level ticks, with a 50% chance, Y speed -48.
7. Throw: every walking tick advances a counter (0-255) and throws when the value before the step, masked with 191,
   is 31: at 31 and 95. Two boomerangs 64 walking ticks apart, then 192 walking ticks of quiet; from a stop at the
   start, the throws fall on ticks 33, 113 and then 353.

## The boomerang

`game/object/level/projectile/Boomerang` (16 x 16) with `BoomerangAnimator`. `throwFrom(thrower, towardsTheRight)`:
X speed +-32 towards the player, Y speed -22, a 64-tick timer, 15 ticks in the hand.

Each tick (`advance`), the timer counts down first, then:

- **In the hand** (15 ticks): it sits at the hand. If the thrower now faces the other way, its X speed is negated
  and its swing count bumped, so it always leaves the way he faces. A beaten thrower, or one with a column off the
  screen, drops it for good.
- **In flight**: the spin counter advances and the boomerang sound is asked for; then the X swing; then, on even
  ticks of its manager, the Y swing; then it moves.
  - X swing: once the timer is out, the X speed moves by 1 a tick towards the far side's limit (-32 for one thrown
    right). On reaching it the timer is set to 48 and the swing count bumped; if the Y swing has finished its first
    phase by then, the boomerang is returning for good and its X speed never changes again.
  - Y swing: +1 every other tick up to 18 (phase 1), then -1 every other tick down to 0, where it stays.

The tick-exact path, thrown right, from the hand (pinned by `BoomerangFlightTest`): it leaves on the 16th tick at
2 px a tick, climbs to 28.875 px above the hand at tick 57, is 96 px out at tick 63 where the swing starts, turns
127 px out at ticks 94-95, is sent back at tick 127 (94 px out, 11.5 px low), flies level 11.625 px below the hand
from tick 130, and is caught at tick 167, 14 px past the hand.

- **Catch** (`isCaughtBack`): only while returning, on ticks where slot + manager counter is even, when its thrower is
  neither beaten nor gone: `0 <= boomerang Y - figure top < 16` and `0 <= boomerang X + 8 - thrower X < 16`. A
  boomerang whose thrower is gone flies on and keeps hurting until it leaves the screen.
- **Frames**: `(spin & 12) >> 2`, four frames of 4 ticks. Frames 0 and 1 are the two pictures turned half round
  (both flips), 2 and 3 the pictures as they are; moving right (X speed 0 or more) mirrors the whole sprite. Held, it
  shows frame 0.
- Nothing but its manager sees it: the tail, shells and enemies do not touch it.

## The Hammer Brother (SMB3-142)

`enemy/brother/hammer/HammerBrother`, with `HammerBrotherAnimator` and `HammerBrotherMotionManager`.
`EnemyType.HAMMER_BROTHER` (level scene), `LevelObjectTypeMultiTiled.HAMMER_BROTHER`, mode `HammerBrotherMode.NORMAL`
(one look). `EnemyType.HAMMER_BRO` stays the world map NPC. In the editor his stamp is 1 x 2 cells with the rendering
starter on the lower cell. The figure, hit box, kills, arm and hand are the family's.

One tick, in this order:

1. The arm timer, the jump wait and the pass-through timer count down.
2. He faces the closest player (every tick, not every 16th).
3. The walk: a walk counter goes up by 1; X speed +6 while its bit 64 is set, else -6. So he walks left 63 ticks, then
   right 64, left 64, ... (24 px each way), with no stop, in the air too.
4. If his last move touched a floor (a floor under his feet less than 4 px deep, found only while not rising):
   once the pass-through timer is out he settles on it (Y aligned, Y speed 0), his legs counter goes up by 1, and with
   the jump wait out he jumps. In the air the legs counter is 0. So the legs change every 16 ticks on the ground.
5. **The jump:** the wait is reset to 192 + 2 x (0..31) ticks. With the figure's top measured as in a level 27 rows
   tall (Y + (27 - rows) x 16), taken modulo 256: 128 or more, a high jump; under 48, a small jump; else either, at
   random. High: Y speed -96, 32 ticks of pass-through: he rises 99 px and lands on the first floor below his apex,
   the platform above. Small: Y speed -48, 40 ticks of pass-through: he rises 25.5 px and is 26.25 px below where he
   jumped from when it ends, under the platform he stood on, so he falls to the floor below. While the pass-through
   runs no floor stops him: he goes through floors and ceilings both ways.
6. He moves (walls stop him, as the Boomerang Brother), then gravity (+3, at most 64). A block bumped under him knocks
   him off.
7. **The throw:** a counter (0-255) goes up on every level tick but every 8th (`levelTicks & 7 != 0`). On the ground
   (his move touched a floor) he throws when `counter & 31 == 31`, in the air when `counter & 63 == 31`, and only
   while the arm is down: from 0, on ticks 35 and 71 on the ground (then every 36 or 37), on 35 and 108 in the air. In
   a `HAMMER_BRO` scene the counter starts at a random count, elsewhere at 0.

Tests: `HammerBrotherMotionTest` (the pacing, the facing, the legs, the jump choice, the high jump onto the platform
above and the small one through the platform), `HammerBrotherThrowTest`.

## The hammer (SMB3-142)

`game/object/level/projectile/Hammer` (16 x 16) with `HammerAnimator`, in the brothers' six slots.
`throwFrom(thrower, towardsTheRight)`: X speed +-18 towards the closest player, Y speed -48, 15 ticks in the hand
(the family's hand, turning with him; dropped when he is beaten or a column of him is off the screen).

- **Flight:** each tick the spin counter goes up by 1, it moves, then its Y speed goes up by 2 while under 110. No
  tile stops it; nothing catches it; it hurts or puffs on a player as the boomerang and goes when off the screen.
- **Frames:** `spin / 4 % 8`, eight pictures of 4 ticks, frame 0 in the hand. The pictures show it thrown to the
  right; thrown to the left the whole sprite is mirrored.
- Tests: `HammerFlightTest` (the hold, the tick-by-tick arc for 60 ticks, the frames, the mirror).

## Projectile slots

`ThrownProjectile` is what a projectile sent at the players shares: the hit test (with `LevelScenePlayer.isCompact`
for a small or ducking player), the off-screen rule, the placement and flips of a sprite in a 16 px tall cell, the
depth (`spriteDepth`), the spawn into the scene, the puff (`puff`) and the `isPuffedBy` hook. `PiranhaFireball`,
`Boomerang` and `MiniGoomba` implement it and keep only their motion, frames and, for the mini-goomba, its 8 x 8 hit
box and the depth it takes while clinging. The mini-goomba stays in its own manager (`kb/mini-goomba.md`).

`ProjectileSlots` holds a manager's projectiles in a fixed number of slots, filled from the top, and runs their tick;
the slot belongs to the slots (`slotOf`), not to the projectile. `BrotherThrownProjectileMotionManager` gives the brothers
six; `PiranhaFireballMotionManager` gives the plants four. Both tick in `postCollision`, after the enemies, so a held
projectile follows the hand of the same tick:

1. Removed when off the screen (X past 248 px or left of the screen, or not on the same screen vertically).
2. `advance`; removed if that dropped it.
3. Not while held, on ticks where slot + counter is odd: the hit box against each foreground player
   (`ThrownProjectile.overlaps`). A player who puffs it (`isPuffedBy`: a star-invincible one, except for the piranha
   fireball for now) turns it into a puff (`puff`: `PoofMotionManager.spawnStruckProjectilePuff`, the one-shot puff
   started at 31) with the kick sound and no score; any other player is hurt (`getHurtBy`, which ignores a flashing
   or star-invincible one) and it flies on.
4. On the other ticks, a returning boomerang caught by its thrower is removed (`isCaughtBack`, `false` for anything
   else).

During a halt nothing moves or hurts; the off-screen removal still runs. The card touch empties both managers' slots
(`LevelCompletion`).

## Decisions

- The patrol never turns at walls or ledges, as the original; unlike the original, a wall stops him instead of being
  walked through.
- He faces the closest player as he appears, not only on the next 16th tick.
- The Y swing follows the projectile manager's tick counter rather than the global one.
- Sound: every boomerang in flight asks for `SoundEffect.BOOMERANG` on every tick (not while held). It plays through on
  Level 2, so it is heard back to back while any boomerang flies (`kb/sound.md`, `PLAYS_THROUGH`).

## Sprites

`sprites/enemy/brother/hammer/normal/0/`: `hammer_brother_walk_1..2.png`, `hammer_brother_throw_1..2.png`, the
Boomerang Brother's layouts in sprite palette 3 (`$0F $36 $27`). `sprites/projectile/hammer/0/`: `hammer_1..8.png`.
See `kb/sprites_extraction.md`, section 24.

`sprites/enemy/brother/boomerang/<green|blue>/`: `boomerang_brother_walk_1..2.png` and
`boomerang_brother_throw_1..2.png`, 16 x 32, facing left, the figure in rows 8-31. `sprites/projectile/boomerang/`:
`boomerang_1..2.png`, 16 x 16. See `kb/sprites_extraction.md`, section 13.

## Research

- The brother: `ObjInit_BoomerangBro`, `ObjNorm_BoomerangBro`, `BoomerangBro_ThrowBoomerang`,
  `EnemyBro_DrawAndHandleBump` (prg004); attributes in prg004 tables and `Object_BoundBox` entry 2 (prg000);
  `SpecialObj_FindEmptyAbort`, `Object_AnySprOffscreen`, `Object_Draw16x32Sprite` (prg000).
- The boomerang: `SObj_Boomerang`, the hold branch of `SObj_Hammer` (`Hammer_XOff`, `Hammer_YOff`),
  `SObj_PlayerCollide` and the star branch, `Boomerang_*` tables (prg007); timers count down before each special
  object runs (prg007, around the `SpecialObj_Timer` decrement).
- Shared and differing behaviour of the Hammer, Fire and Sledge Brothers: SMB3-113's description, "Family".
- The Hammer Brother (SMB3-142): `ObjInit_HammerBro`, `ObjNorm_HammerBro` (prg004:866-1125; `HammerBro_JumpYVel`
  -$30, $00, -$60, `HammerBro_TimerReload` $28, $00, $20; the jump wait `$C0 + (RandomN & $3E)`; the jump choice by
  `Objects_Y` against `BMI` and $30), `HammerBro_ThrowHammer` (prg004:1175, `Hammer_XVel` $12 / -$12, Y -$30,
  `Objects_SprHVis`), attributes `OA1_PAL3`, `OAT_BOUNDBOX02`, `OCSPECIAL_HIGHSCORE`, `KILLACT_JUSTDRAW16X32`
  (prg004 tables, `ObjP81` = `ObjP82`). The floor depth limit: `Object_WorldDetect4` (prg000, `PRG000_C649`).
- The hammer: `SObj_Hammer` (prg007:4548), `SObj_ApplyXYVelsWithGravity` (prg007:3903, +2 below $6E),
  `Hammer_Draw`, `Hammer_Patterns`, `Hammer_Attributes` (prg007:4846), `SObj_Draw16x16`.
