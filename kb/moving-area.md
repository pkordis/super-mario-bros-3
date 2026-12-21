# Moving area - Knowledge Base

A scene may have one **moving area**: a rectangle of its tiles that goes down and back up again and again, as the
spiked ceiling of World 1's fortress, scene 2, does (SMB3-129). The model may be null.

---

## What the original does [research]

- dasm prg009.asm `AutoScroll_SpikeCeiling` (auto-scroll type 3, "Falling spiked ceilings (e.g. World 1 and 2 Mini
  Fortresses)"), started by an `OBJ_AUTOSCROLL` at row `$30` in the object list. 1-F's scene 2 is `W10F_AltL`
  (`python level/export_level.py --level 1-FA`).
- The whole screen scrolls vertically; the floor is a fixed 32 px strip at the bottom (`UPDATERASTER_32PIXPART`), so
  the ceiling seems to come down. `Player_PartDetEn` lets the player meet the bottom two rows while the rest is
  offset by the scroll (`Level_ScrollDiffV`, prg008), to the pixel.
- Velocity is in sixteenths of a pixel per frame. Every 8 frames (`Counter_1 & 7`) it changes by one, up to 8 (half a
  pixel a frame) down or -8 up (`AScroll_SpikeCeilVVelLimit`, `ASFloat_VelAccel`).
- Limits (`AScroll_SpikeCeilVLimits`): set 0 goes from `$EF` to `$7C`, **115 px**; set 1 from `$EF` to `$CF`, 32 px.
  At a limit the velocity is zeroed, the direction flips and `Level_AScrlTimer = $20`: a **32-frame pause**. While the
  timer runs, bit 0 of the scroll is toggled on its odd values: a one-pixel shake of the moving part only, which ends
  where it began.
- `SND_LEVELBABOOM` ("Cannon fire", `SoundEffect.CANNONBALL`) plays when it reaches the **lowest** point only.
- While it runs, the tile at the player's feet is tested for the muncher and the spikes (`PRG009_BDC9`), so the
  ceiling's spikes hurt (`Player_GetHurt`).

## Model and storage

- `model.game.MovingArea`: `upperLeft`, `lowerRight` (cells, both included), `travelPixels` (115), `topSpeed` (8),
  `acceleration` (1), `accelerationFrames` (8), `pauseFrames` (32), `playLimitSound` (true),
  `limitSound` (`CANNONBALL`),
  `soundAtHighest` (false), `soundAtLowest` (true), `shake` (true). The defaults are the original's.
- Stored as `movingArea` on `LevelSceneRecord` and `LevelScene` (converter, normalizer, `LevelSceneEditorTabFactory`
  both ways; `newScene`, `clearScene` and an import drop it). A resize moves it with the rows and drops it when any of
  it falls outside the scene (`LevelSceneEditorTab.shiftedMovingArea`).
- **Mongo** needs `MovingArea` registered with the `PojoCodecProvider` in `MongoDBConfig`; without it a save fails
  with `Can't find a codec for ... MovingArea`. Nitrite maps it through Jackson as is. A missing field decodes to the
  field's default, so a stored `null` sound would come back as `CANNONBALL`: whether the sound plays is its own
  flag, `playLimitSound`.
- Tests: `MovingAreaStorageTest`, `MongoMovingAreaCodecTest`, `NitriteLevelSceneRepositoryTest.storesTheMovingArea`.

## Editor

- **Level > Scene > Configure Moving Area...** (`ConfigureMovingAreaMenuItem`) opens `MovingAreaWindow`. It is
  **modeless**, so the grid can be clicked while it is open: it sets the tab's `cellPicker`, and
  `LevelSceneEditorGrid` hands a left click's cell to it instead of editing (drags do nothing).
- Four toggle buttons (one `ButtonGroup`), Upper Left, Upper Right, Lower Left, Lower Right, show their cell. A click
  sets the selected corner and selects the next one without a cell. The cells picked are filled orange on the grid
  (`pickedCorners`); a stored area is outlined dashed orange while the window is closed.
- **Set** is enabled once all four corners have cells. `MovingAreaRules.validate` checks that they make a rectangle
  inside the scene (same rows, same columns, left not right of right, upper not below lower; one cell wide or high is
  fine) and names the first rule broken in a warning; valid, the area goes on the tab and the window closes. Ticking
  the sound with neither point ticked is refused too.
- **Remove** (enabled only while the tab has an area) sets it to null. An area already set opens populated.
- Settings: travel (px), top speed and speed-up (1/16 px per frame), speed-up interval and pause (frames); "Play sound
  when limit reached" enables the sound drop-down (every `SoundEffect`, by label) and the "At the highest point" /
  "At the lowest point" boxes; "Shake at the highest and lowest points".
- Tests: `MovingAreaRulesTest`, `MovingAreaWindowTest` (skipped headless).

## Runtime

- **Movement** (`MovingAreaMotion`): the original's, with the settings. Position and velocity in sixteenths; the
  offset is whole pixels (`floorDiv`). It starts at rest at the top, going down, when the scene starts. The speed-up
  count restarts at each end, so the way up mirrors the way down. With `shake` the pause moves the area one pixel back
  towards its travel on every other frame and ends in place. `limitReached` tells the tick it stopped.
- **Drawing** (`GameEngineRenderer.renderLevelTiles`, `MovingAreaMeshes`): the land decorations, the static
  environment and the interactive objects are each split into the level with a hole (the layer's own geometry, so
  animators find it by name) and `Layer-X-Moving`, the rectangle alone. The air, the air decorations and the NPC
  layer never move. Both use the **same material and texture**, so a block's animation drawn into the layer shows in
  the moving part. `MovingAreaRuntime.tick` translates the moving parts by `-offset / 16`. The moving parts are
  drawn **behind the static part** of every layer (`MovingAreaMeshes.depthOf`: between the air decorations and the
  land decorations, keeping their own order), so the area slides underneath whatever is painted around the hole,
  such as the floor below it. In the original the moving ceiling likewise passes behind the scene's bottom 2 rows.
  `LevelScenePlayerRenderer.updateForegroundLayerBuckets` and `TesterSession.detachLevelRun` handle the moving parts
  too.
- **Collision** (`MovingAreaRuntime`, owned by the `LevelScene` as `movingAreaRuntime`: started by
  `LevelScene.startTheMovingArea` from `GameEngine.setupLevel` when the area fits the scene, and ticked first thing in
  `levelScene.tick()`, after the object pass): the area's cells are taken out of the collision grid (objects and
  underlay) and kept by the runtime, which `StaticEnvironmentCollisionGrid.handleCollision` asks, to the pixel at the
  current offset, with the terrain's probes:
  - `holdBackAtTheSides` after the walls (in-front probes, the player pushed out of the cell, DX stopped);
  - `standOnTop` when no terrain or moving solid holds the feet (a foot inside a collidable cell, the feet not more
    than half a tile below its top at the start of the tick): the player rides it; the tick moves riders by as much
    as the area moved;
  - `strikeTheHead` when rising with no ceiling (head probe `X+8`): ceiling flag, the head put under the cell, DY
    `GRAVITY_SLOW / 16`.
  - When the area comes down onto a player's head (feet columns, head height), the player is pushed down with it. If
    that would put the player's box into solid ground, the room is smaller than the box: **instant death**, the
    throe (`die()`).
  - **Spike grace:** when a `WALL_SPIKE` is among the tiles pressing the player and the player is flashing after a
    hit (`isHurtInvincible`, usually from that very spike), the player is not killed and not pushed: they stay inside
    the area. `LevelScenePlayerRuntimeStateAware.isLowClearance` also asks the area (`MovingAreaRuntime.isSolidAt`,
    head probe `X+8`, `Y+20` small or ducking, `Y+10` large), so the emexit (`AGENTS.md`) takes over where it
    applies: the 1 px slide to the right under the area, no other action. `holdBackAtTheSides` does nothing while the
    head is inside the area, so its sides do not throw the player out. Once the flashing ends, a player still pressed
    into the floor is crushed.
  - The cells met get `onCollisionFromBelow` / `onCollisionFromAbove` / `onCollisionFromTheSide`, so a `WALL_SPIKE`
    in the area hurts (it decides, as the user asked: the objects determine what happens).
- **Sound**: with `playLimitSound`, `limitSound` at `LOWEST` with `soundAtLowest`, at `HIGHEST` with `soundAtHighest`.
- Tests: `MovingAreaMotionTest`, `MovingAreaRuntimeTest`.

## Limits (SMB3-130 lifts them)

- Only the players meet the area. Enemies move as if the whole scene were static, as in the original (the Cheep
  Cheeps of 3-3 and 3-9, the Boos of 6-F3's alternate scene); dying when squeezed by its solid tiles is SMB3-130.
  Items, shells, fireballs and the tail go through it too, as the grid no
  longer holds its cells.
- Blocks in the area move and are solid, but get no hit calls: a bumped block rewrites the terrain at its own cell,
  which no longer holds it.
- The area freezes while gameplay is halted, as the rest of the scene does.
- The Tanooki statue does not exist yet, so it gives no protection from the spikes.
