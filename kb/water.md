# Water (SMB3-133)

Water in level scenes, scoped to what W01-L05-S01 (`Under/1-5`) needs: swimming for every level suit, the splash,
the bubbles, and the objects of 1-5 in water. Units: speeds in px per tick, raw values in 1/16 px per tick.

## What is water

- **Tiles.** One type, `TileType.WATER` (label Water), on the Land Decorations layer. The collision grid is built
  from every layer's topmost tile, so a water tile there still becomes a `WaterLevelObject` (not collidable,
  `LevelObjectTypeSingleTiled.WATER`), unless a Static Environment or higher tile covers the cell.
- **One type for surface and body.** In the original the surface tile and the body tile are equally water (tileset
  14: tiles `$C2`-`$E1`, `Level_MinTileUWByQuad` prg000.asm:123-139, floor-solid from `$E2`, `Tile_Attributes_TS14`
  prg013.asm:94-95). What makes the surface feel different is where the player's probes are (below), not the tile,
  so the two types it started with (Water - Surface, Water - Body) were merged into one.
- **The slopes and floor of the pools are not water.** 1-5's underwater 45° slopes (`$E2`, `$E4`), floor (`$E3`) and
  walls (`$F5`-`$F8`) are drawn in the water palette but are ramps and solids: type them with the ramp and solid
  types.
- **`StaticEnvironmentCollisionGrid.probeWater(x, y)`** answers `SOLID` (ground solid enough to stand on: solids,
  ramps, jump-through platforms) before `WATER`, else `OPEN`; outside the level is open.
- **1-5's water areas** (column, row): pool A cols 23-31 rows 24-26 (an underwater rising slope on its right), pool B
  cols 60-68 rows 23-26 (V-shaped), two one-tile wells at cols 73 and 77 (surface row 22, body row 23, floor row 24),
  pool C cols 82-84 rows 23-26 (a ? block with a flower just above).
- **Stored data.** Tiles typed with the retired `WATER_SURFACE` or `WATER_BODY` are retyped `WATER`, and their cells
  moved from the Static Environment layer to the Land Decorations layer, by `dev-toolbox/db/merge_water_types.py`.
  Water still to be typed in W01-L05-S01: copy the sky's blue tile as Water (`kb/editor/07-editing-tiles.md`,
  "Copy as New Type") and re-import, or paint the pools.

## Going in and out (`LevelScenePlayerSwimCapable.updateWaterState`)

Run each tick after the low-clearance check and before the player moves (`Player_Control`, prg008.asm:1436-1645).

- **Probes.** The head at X+8, Y+10 (Y+20 small or ducking, `determineHeightOffset`); the feet at X+8, Y+32.
- **In** when the head is in water.
- **Out:** on the pool floor, once the head is neither water nor solid (walking up a slope out of a pool); swimming
  and not rising, once neither the head nor the feet are in water or solid; at the surface with Up and the jump key
  both held, which leaps out at -3.25 px per tick. A swimmer with the head in solid ground stays in.
- **The surface** (head out, feet in, swimming): the rise is held to -0.75 px per tick, a sixteenth more is added on
  one tick in eight, and the jump press is dropped, so the player only bobs. (The original also drops Up there; the
  port does not, as nothing at a 1-5 surface reads Up.)
- **The splash** (`Player_WaterSplash`, prg008.asm:151): on every way in and out. Nothing at all when the player is
  184 px or more down the screen. While `PlayerRuntimeState.splashDisabledCountdown` runs (16 ticks after a block
  bump, `bounceOffBumpedBlock`; 8 after a pipe exit, `startExitingPipe`) the splash is not shown, the rest still
  happens. Unless rising: the fall stops (Y speed 0), an airborne player stops sideways too, and up to three bubbles
  start in the free player slots 2, 1, 0 at X+11/+4/+0, Y+19/+22/+16. The splash sits 2 px into the 16 px band of
  the player's Y (+10 small or ducking): `SplashMotionManager.splashPlayerInWater`.

## Swimming

- **Sideways** (`handleUnderwaterHorizontalMovement`, `Player_UnderwaterHControl` prg008.asm:2508). The run key does
  nothing, and friction applies whenever no direction is held, swimming too. Swimming: top 1.5, accelerate 3/256,
  skid 8/256, friction 2/256. On the pool floor: top 0.5, accelerate 16/256, skid 16/256, friction 13/256. (The
  original's fractions are carries from a counter that visits all 16 values every 16 ticks, so these averages are
  exact.)
- **Up and down** (`handleSwimVerticalMovement`, `Player_SwimV` prg008.asm:2758). Each jump press is a stroke, with the
  `ENEMY_STOMP` sound (the original's swim sound is the stomp's squish): from the floor the Y speed is -2 and the
  player swims (`PlayerMovement.SWIMMING`, which counts as in the air); swimming, 2 is taken off it. Then, swimming,
  a sixteenth is added on every tick while rising and on two ticks of four (level tick bit 1 clear) while sinking,
  and the speed stays within ±2. Up and Down do nothing. Holding the key does nothing either.
- **What water takes away.** Jumping (the key strokes), running and the P-meter (the run flag needs to be out of
  water, so the meter drains), flight and the tail flutter (the normal vertical movement does not run), starting a
  tail attack (one already running ends on its own count), sliding, ducking while swimming (the pool floor allows
  it), the low-clearance slide, the skid (state and sound; the skid acceleration still applies), the star's
  somersault, and the kill chain, reset every tick (`applyWaterRestrictions`).
- **What stays.** Fireballs, thrown as anywhere and flying as anywhere (they ignore water); carrying, with the hold
  frames; kicking.
- **Stomping.** Nothing can be stomped in water: coming down on an object is touching it (`ActiveObjectGrid`,
  prg000.asm:3854-3870).
- **Bumping blocks** (SMB3-136). A swimmer whose head rises into a block strikes it from below exactly as a jumping
  player does: the head hit has no water check (`Player_DetectSolids`, prg008.asm:4553-4580; swimming counts as in the
  air, prg008.asm:2771). The collision pass strikes the head's tile only while the vertical orientation is up, which
  `trackVerticalOrientation` (`LevelScenePlayerRuntimeStateAware`) sets from the vertical speed at the end of both
  the land and the swim vertical movement (up rising, down sinking, sustained on the pool floor). The bounce off the
  block (`bounceOffBumpedBlock`) leaves the player swimming and starts the 16 ticks without a splash.

## Animation (`BaseLevelScenePlayerAnimator.renderSwimPose`)

`Player_SwimAnim` (prg008.asm:2836), after the pipe, kick, carry, somersault and Fire Mario's throw poses, before the
movement frames; for the Raccoon also before the tail swing (the original never draws a swing in water).

- Only while `SWIMMING`. On the pool floor the player is drawn walking, still or ducking as anywhere.
- A counter steps at the walk's pace for the speed (`WALK_ANIM_TICK_MAX`, 7 ticks at rest down to 4 at 1.5 px per
  tick). A stroke resets it and shows `swimStroke` 0, 1, 2, 0, 1, 2, then frame 2 once more; a press during a stroke
  queues one more, which starts over from frame 0 (at most one). Otherwise the idle paddle: `swimIdle` by the level
  ticks (`& $30 >> 4`, every 16 ticks) when still, at the walk's pace when moving.
- Frames (`assets.json` of each suit): Super, Fire, Raccoon `swimStroke` = `swimming_1..3` (frames `$34`, `$35`,
  `$36`), `swimIdle` = `swimming_idle_1`, `swimming_idle_2`, `swimming_1`, `swimming_idle_2` (`$3C`, `$3D`, `$34`,
  `$3D`); small `swimStroke` = `swimming_1..3` (`$46`-`$48`), `swimIdle` = `swimming_1` x2, `swimming_idle` x2. Fire
  Mario's in-air throw frames are the stroke frames.

## Bubbles (`WaterBubble`, `WaterBubbleMotionManager`)

prg007.asm:1534-1939.

- **Breathing** (`breatheOut`, after the collision pass): in water, one bubble when the level ticks `& 127` are 0, or
  `& 63` while the jump key, Left or Right is held, in the first free of player slots 2, 1, 0, at the player's
  X (+11 facing right), Y+4 (+8 more small).
- **Rising.** The counter starts random with bit 4 set (`| $10`); each tick of play it goes up by one with bit 7 kept
  set, and the bubble rises a pixel unless bits 4-5 are clear: 48 ticks of 64 rising. Drawn 8x16
  (`sprites/effect/bubble/bubble.png`, pattern `$17` of CHR bank 0, sprite palette 1), wobbling 0, +1, 0, -1 px for
  four ticks each, and skipped on one tick in four per slot (`(ticks & 3) + slot == 3`).
- **Depth.** `GameConstants.Z_DEPTH_WATER_BUBBLE` (0.108): over the player (0.1 in the foreground) and over
  anything they hold out in front (+0.006), so a bubble is never hidden behind the player.
- **Popping**, every tick, while gameplay is halted too: when the tile 10 px below its top is not water, or it is 200
  px or more down the screen or 248 px or more across.
- **The object bubble**, slot 3: started by an object's splash while it comes down, at its X+4, Y+6, counter `$80`
  (it waits 15 ticks before rising), unless the previous one is still there. The dasm comment calling it one-shot is
  wrong: it pops like the others and frees the slot.

## Objects in water (`WaterDetectingObject`, `WaterContact`)

`Object_GetAttrAndMoveTiles` (prg000.asm:1240), `Object_WaterSplash` (:1672), `Object_Move` (:3371).

- **Who.** The shell-bearing enemies (Koopa Troopa, Koopa Paratroopa, Buzzy Beetle) in every state, through
  `ShellBearingEnemyBody.applyGravity` and the held shell's tick, and the Super Mushroom (`SuperMushroom.tickMoving`).
  Piranhas and Venus Fire Traps never touch water. Other objects (Goomba family, other power-ups) are not in 1-5 and
  are not wired yet; they would implement the same interface.
- **Probe** at X+8, Y+4 once the object has moved. Solid ground there changes nothing; a change from water to open or
  back splashes, unless the previous probe was solid.
- **The splash:** a falling object stops falling (Y speed 0); unless any part of it is off the screen, a splash 2 px
  into the band of its Y-4 (`splashObjectInWater`) and, coming down, the object bubble. Objects splash going in and
  out; the original's two object splash slots are not reproduced (any number of splashes show).
- **Physics in water:** gravity 1 instead of the object's own (3), at most 16 down, at most 24 up (the rise is cut
  first); and any step that is not a walk moves half the horizontal speed (`stepThroughWater`, the shift keeps the
  sign): sitting and kicked shells, killed enemies. Walking troopas and Buzzies keep their walking speed. The stored
  velocity is not halved.
- **Not ported:** `ObjSplash_DisTimer`, which only hides the splash of a power-up rising out of a block.

## Tests

`PlayerSwimmingTest`, `SwimAnimationTest`, `WaterContactTest`, `WaterDetectingObjectTest`, `WaterBubbleTest`,
`WaterSplashPlacementTest`, `WaterProbeTest`, `ActiveObjectGridTest.noStompInWater`, `CollisionGridSwimBumpTest`.
