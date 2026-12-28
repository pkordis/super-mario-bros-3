# Fire Mario

Fire Mario (`PlayerMode.FIRE`, SMB3-124) on the world map and in levels: the suit, the Fire Flower that gives it, and
the fireballs it throws.

## Decisions (SMB3-124)

| | Question | Answer |
|---|---|---|
| D1 | The fire key | **Z**, the run key, as the original's B: held it still runs and carries, a fresh press throws. |
| D2 | One-way platforms with and without slopes | **Per tile.** A one-way platform always bounces a fireball only in its top 5 px; ramps always use the slope rule. There is no per-scene "has slopes" flag. |
| D3 | Ground fill in hilly levels | **No exception.** Hill fill stays `SOLID` and absorbs a fireball as any wall does. A `SOLID_GROUND` tile type was built and then dropped: in this project it changed nothing worth having. See "The hill fill exception (not ported)". |
| D4 | Wooden platforms | Fireballs **pass through** them, as in the original (they are weapon-immune and not tiles). |
| D5 | The Enter build key | Cycles small, Super, **Fire**, Raccoon (`kb/engine-mode.md`). |
| D6 | The Fire Flower in levels | **In scope**: the flower comes out of blocks, has its sprite, and turns the player Fire with the palette flash. |

## The suit

- `PlayerMode.FIRE` is large and advanced and has no tail, so it moves exactly as Super Mario (the original's
  `GndMov_FireHammer` is `GndMov_Big` plus the throw pose). `PlayerMode.throwsFireballs()` is true only for it.
- Drawing: `FireAnimator`, which shares Super Mario's whole state machine through `LargeTaillessAnimator` (the
  base `NormalAnimator` uses too) and adds the throw pose (`renderSuitPose`). Assets: `FireAnimatorAssets`,
  `sprites/player/mario/level/fire/assets.json`.
- Colours: `$27 $36 $16` (orange, peach, red) for Mario and Luigi alike, against Super's `$16 $36 $0F`. Sprites: see
  `kb/sprites_extraction.md`, section 17.
- Star colours: `StarSpritePalette.applyTo(node, palette, mode)` matches Fire's sprites against `FIRE_COLOURS` (orange,
  peach, red in the places red, peach and black take in the other suits), so the star's palettes 1-3 replace them the
  same way.
- **Hurt:** an advanced suit, so `getHurtBy` takes it back to Super with the suit-loss poof and `TANOOKI`, as for the
  Raccoon (`Player_GetHurt`, prg000: a suit at or above Fire gets `Player_SuitLost`).
- **Map:** `WorldMapPlayer` loads `map/fire/` (the folder follows the mode's name). `WorldMapIntroCard.iconOf` gives
  `icon/fire.png`. The inventory's Fire Flower (`ItemType.FIRE_FLOWER`, `powerUp` `FIRE` in the game enum JSON) makes
  the player Fire with `POWER_UP` (`InvItem_PerPowerUp_Disp` sets suit 2).

## The Fire Flower in a level

`game/object/level/reward/FireFlower` with `FireFlowerMotionManager`; `LevelObjectTypeSingleTiled.FIRE_FLOWER`;
dispensed by `RewardDispensingLevelObject.onFireFlowerDispensed` when a block's reward is `ItemType.FIRE_FLOWER` and the
player is large (a small player gets a mushroom, as for every power-up), with `POWER_UP_BLOCK`.

- **Motion** (`ObjInit_FireFlower` / `ObjNorm_FireFlower`, prg001): the mushroom's rise out of the block
  (`PowerUp_DoRaise`: 61-tick timer, 16 hidden ticks, then 1 px every 3 ticks, 16-tick collect protection), then it
  stands still under gravity and lands on whatever is below. Knocked out of the bottom of a block it falls
  (Y velocity 16) and stays where it lands. It never moves sideways.
- **Collecting** (`ObjHit_FireFlower`): 1000 points and `POWER_UP` in every case. A small player grows into Super
  (the mushroom's path); Super or Raccoon turns Fire; Fire keeps the points only.
- **The flash** (`Player_StarOff = $1F` and `Player_QueueSuit = 3`): `turnToFire` queues `FIRE` and sets
  `fireFlashCounter` to `FIRE_TRANSITION_TICKS` = 31. It is a transition (`isTransitioning`), so gameplay halts and the
  player is frozen. On its first tick the suit changes (`tickModeTransition`); for the rest the Fire suit is drawn in
  the star's slow colour cycle (`((frame counter & 15) >> 2) & 3`, the same as the star wearing off).
- Not ported: the colour-cycling flower of the big question block, and a block bump under a resting flower.
- The flower is fire-immune: a fireball touching it poofs (`OAT_FIREIMMUNITY` on every power-up).

## Throwing

`LevelScenePlayer.updateFrame` takes a fresh press of Z from Fire Mario on a tick that reaches the tail-attack spot
(after the collision pass), sets `fireballThrowRequested` and hands the player to
`PlayerFireballMotionManager.requestThrow`. The manager decides in `postCollision`, after its fireballs have moved, as
the original runs `PlayerProj_ThrowWeapon` after the projectiles in `Gameplay_UpdateAndDrawMisc` (prg007):

- `LevelScenePlayerActionCapable.canThrowFireball`: Fire Mario, the press of this tick, not ducking, kicking or in a
  pipe. Halted ticks drop the request (`updateWhileHalted`), and so does emexit, which consumes the run press first.
- **Two slots** (`PlayerProj_ID` 0 and 1, filled from slot 1). A poof keeps its slot, so a third press while two
  fireballs or poofs are alive does nothing at all: no sound, no pose.
- A throw (`throwFireball`): `FIREBALL` and the pose countdown `FIREBALL_THROW_POSE_TICKS` = 11
  (`Player_FireCount = $0B`), counted down after each drawn frame next to the kick pose.
- The fireball starts at X = player X + 4, Y = player Y, X velocity 3 or -3 by facing (the player's speed is not
  added), Y velocity 3, counter 0. It does not move on the tick it is thrown.
- **Pose** (`Player_ShootAnim`): frame `2 - (count >> 2)` of `throwOnGround` (`$10`, `$11`, `$0E`) or `throwInAir`
  (`$36`, `$35`, `$34`): counts 11-8, 7-4, 3-1. It overrides the movement frames but not the pipe, kick, carry or
  somersault poses (they are set after it in the original's frame selection).

## Flight

`game/object/level/projectile/PlayerFireball` (whole-pixel state and rules) run by `PlayerFireballMotionManager`
(`PlayerProj_UpdateAndDraw`, prg007):

1. Y += Y velocity, X += X velocity, counter + 1; when `counter & 3 == 0` and the Y velocity is not 4, it goes up by
   one. So the fall is capped at 4 px a tick.
2. Removed when its screen X is below 8 or above 244, or its screen Y is 192 or more (or above the view).
3. Drawn: one 8 x 16 sprite, `$65`, `$67`, `$65` turned, `$67` turned, a new one every 4 non-halted ticks (the
   manager's `animationTicks`, the original's `Level_NoStopCnt`), H-flipped when it moves left.
4. The world, then the objects, at the **test point** (X + 4, Y + 14).

During a halt nothing moves, poofs included. Not ported: going behind the background with the player, the diagonal
auto-scroll wrap, and the vertical-level and bottom-row cases of the tile lookup.

## Bounce or absorb

`PlayerFireball.isAbsorbedByTheWorld` (`Fireball_DetectWorld`, prg007), by the cell under the test point:

- **Not ground-solid** (air, decoration, outside the level, a hidden block, a passable object): nothing, and the hit
  count goes back to 0.
- **A ramp** (`findSlopeProfile`): above the surface (`surfaceDepthAt`) and less than 12 px deep, nothing. Otherwise a
  bounce at -5 going uphill (`isUphillFor`), -2 going downhill. The count is not touched. The original's flat slope
  shape (bounce at -3) has no ramp type here.
- **A ceiling ramp** (`findCeilingSlopeProfile`): absorbed at once, anywhere in the tile, the original's `$80` shapes.
  See kb/slopes.md, "Ceiling ramps".
- **A one-way platform**: a bounce at -3 in its top 5 px; below, nothing (it passes through). D2.
- **Anything else solid** (walls, blocks, pipes): the count goes up. At 1 the fireball is lifted 2 px and bounces at
  -3; at 2 it is **absorbed**: `BLOCK` and the poof.

A bounce sets the Y velocity and the counter to 3, so gravity steps on the very next tick. A fireball falling onto a
floor is at most 4 px in; the 2 px lift and the -3 take it out, so the count goes back to 0 and it bounces on. One
flying into a wall is still inside on the next tick and is absorbed.

### The hill fill exception (not ported)

What the original does: in a level with slopes (`Level_SlopeEn`, Hills and Underground tilesets only,
`LevelInit_EnableSlopes` prg008), a fully solid tile that is one of the hill fill tiles (`TILE14_ABOVE_MIDGROUND`,
`TILE3_MIDGROUND`, `TILE3_WMIDGROUND`) skips the count: `PRG007_A566` jumps straight to the bounce at
`PRG007_A594`, -3 with no 2 px lift and no `Fireball_HitChkPass` increment. A fireball inside that fill is never
absorbed. In a level without slopes the same kind of ground is an ordinary wall. Its two visible effects:

- A fireball thrown at a vertical face made of fill climbs up through it instead of poofing.
- On a fill floor the bounce is 2 px lower, having no lift.

The likely reason, an inference the code does not state, is to stop a fireball bouncing up a hill from dying in the
fill under the next ramp step.

Why it was dropped (SMB3-124): this project has no per-level slope flag (D2), so it would need its own tile type,
`SOLID_GROUND`, tagged by hand on the fill. Neither effect is wanted here: hill sides use their own edge tiles, which
must absorb, and the 2 px is not noticeable. And the problem it probably solved does not occur: `bounceOffASlope`
bounces a fireball out of a ramp cell once it is 12 px deep, so it never sits in the fill below for two ticks.
`PlayerFireballTest.aHillNeverAbsorbsIt` throws from every start in the air up a steep hill over plain `SOLID` fill
and none is absorbed; a wider one-off sweep (both directions, steep and gentle, flat floors) found the same.

To bring it back: a `SOLID_GROUND` constant in the Solid group of `TileType` (and its game-enum JSON entry, category
`COLLIDING`), a `ground` flag on `SolidLevelObject` set by `StaticEnvironmentCollisionGridCapabilities` when it
builds the tile, `LevelObject.isGround()`, and in `PlayerFireball.isAbsorbedByTheWorld`, before the count, a bounce
at -3 with no lift when the tile is ground.
## Objects

`PlayerFireball.strikeObjects`, with the candidates from the broad phase around the test point
(`PlayerProj_HitEnemies` / `PlayerProj_HitObject`):

- Only objects wholly on screen (their 16 x 16 cell from their position).
- An enemy must be `isHittable()` and not `isWeaponImmune()` (the fireball passes through). It is reached when the
  test point minus the enemy's position lies in `getFireballHitBox()`: 16 x 24 by default (Goombas, Koopas), 16 x 40
  for the brothers and green plants, 16 x 32 for red plants (`Projectile_BBoxX/Y`, boxes 01, 02 and 10).
- **A hit always poofs the fireball**, and the loop goes on, so two overlapping enemies can die to one fireball.
- `isFireImmune()` (no current enemy) and every power-up: the bump sound only.
- A coin (`RewardLevelObject.isWeaponImmune`) lets it through: coins are tiles in the original, which the fireball
  only tests as world (not solid, so nothing).
- Otherwise `KOOPA_SHELL` and `EnemyLevelObject.onStruckByFireball(±12)`: X velocity +12 when the fireball flies
  right, -12 when it flies left; `knockOutByFireball` and 100 points as a pending score. The death is the shell kill
  with a launch of -52 (`FIREBALL_KILL_LAUNCH_Y_VELOCITY_FIXED_POINT`) for Goombas, Koopas and the brothers; the plants
  go up in their poof. A ParaGoomba or Paratroopa hands the strike to its ground replacement. There is no kill chain.
- Every killed object is drawn vertically flipped (`ObjState_Killed` -> `Object_DoKilledAction` ORs `SPR_VFLIP`,
  `prg000.asm`), so a Koopa killed by a fireball, a kicked shell or a wall crush falls as an upside-down shell:
  `KoopaTroopaShellCapabilities` sets `upsideDown` whenever it enters `KILLED`.
- Not ported: the hit count of bosses (none yet).

## The poof

The fireball turns into its poof in place (`poofCounter` = 3, the original's `PlayerProj_ID`). Each non-halted tick
it goes up by one; at 16 it is over, and below screen Y 208 it is removed early. Frame `counter >> 2` of `poof/`
(`$45`, `$41`, `$43`, `$47`), 16 x 16, drawn 5 px left of the fireball's X (the original's `SBC #$04` runs with the
carry clear). The tick it poofs it is still drawn as a fireball, so the first frame seen is `$41`.

## Tests

`PlayerFireballTest` (flight, off-screen, floor, wall, hill, platform, ramps, objects, coins, poof),
`PlayerFireballMotionManagerTest` (throws, the two-slot cap, the blockers, halts), `FireAnimatorTest`,
`FireAnimatorAssetsTest`, `EnemyFireballStrikeTest`, `PlayerRewardSoundTest` (the Fire Flower), `StarSpritePaletteTest`
(Fire's colours), `WorldMapIntroCardTest`, `ItemTypeTest`,
`WorldMapPlayerInventoryItemsTest`.
