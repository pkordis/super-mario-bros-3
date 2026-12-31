# Wooden platform (SMB3-118)

A wooden platform is a solid plank three tiles wide (48 x 16 px) the player stands on, which can move by itself. It is
the first multi-tiled level object that is not an enemy. How it is built and placed in the editor is in
`kb/editor.md`, section 11. Every platform looks the same; how it moves is a behaviour given to each placed platform.

Values are px/tick unless they say sixteenths; positive Y is down.

---

## 1. What the original does

- **World 1-4's platforms** are all `OBJ_WOODENPLATFORM` ($36), 13 of them in `PRG/levels/HighUp/1-4.asm`.
  `ObjInit_WoodenPlatform` (`prg002.asm` :2148) gives it X velocity -$08: half a pixel left a tick.
- **`ObjNorm_WoodenPlatform`** (`prg002.asm` :2432), each tick: delete if off screen and draw 48 x 16
  (`DeleteIfOffAndDrawWide`), apply Y then X velocity, then `PlayerPlatform_Collide`. If the Y velocity is not 0 it
  goes up by 1. If it is 0 and the player collided (stood on it), the X velocity becomes 0 and the Y velocity goes up
  by 1. So the platform still drifts on the tick it is landed on, stops at once after, and falls ever faster from the
  next tick, whether the player stays or not. There is no delay timer: the slow start (1/16, 2/16, 3/16 px...) is
  what reads as "shortly after".
- **Terminal speed.** `Object_ApplyYVel` (`prg000.asm` :6335) caps the Y velocity at `OBJECT_MAXFALL` ($40, 4 px)
  before applying it.
- **`PlayerPlatform_Collide`** (`prg002.asm` :5229), on an `Object_HitTest` overlap:
  - player sprite Y + 24 above the platform's top, and not rising: `Player_StandOnPlatform`, player Y = platform Y -
    31, not in the air, and the platform's X step (`Object_VelCarry`) added to the player's X;
  - else player sprite Y - 8 (+8 when small or ducking) at or below the platform's top: a rising player's Y velocity
    becomes $10 (1 px down);
  - else the side: a moving platform sets the player's X velocity to its own when the player is ahead of it, to 0
    otherwise; a still one sets it to 0, or to +/-$04 when the player presses away from it.
- **Others, not ported:** `OBJ_WOODENPLATFORMFLOAT` ($3E) floats on water; `OBJ_WOODENPLATUNSTABLE` ($44).
  `OBJ_WOODENPLATFORMFALL` ($3C) is ported as the cable-bound platform, section 5, and the four oscillating logs as
  behaviours, section 6.

## 2. The port

- **`WoodenPlatformBehaviour`** (game enum): `DRIFT_LEFT_FALL_ONCE_STOOD_ON` with `horizontalVelocity` -8
  (sixteenths) and `fallsOnceStoodOn` true, and the four `OSCILLATE_*` modes of section 6 (`oscillationAxis`,
  `fullSpeedTicks`). A platform with no behaviour stays where it was placed and is solid.
- **`WoodenPlatform`** (`game.object.level.platform`, `MovingSolidLevelObject`): built like an enemy from
  `LevelObjectTypeMultiTiled.WOODEN_PLATFORM.instanceType` with the game engine and its top-left cell, then `dress`ed
  with its stamp's tiles and its placement's behaviour. Its sprite is the three parts' pixels in one 48 x 16 texture;
  the quad's bottom-left sits on the platform's bottom edge, without the one-pixel drop enemies are drawn with, so
  the player's feet meet its top as they meet a tile's. Depth `Z_DEPTH_PLATFORM`, behind the items and enemies.
- **`motionUpdate`**: cap the Y velocity at 64 sixteenths, step, then the fall rule of section 1, then carry and push
  the players (below).
- **`WoodenPlatformMotionManager`**: the first tick only brings a platform into the scene; one that has fallen below
  the level or gone past the deletion edges (`isPastTheDeletionEdge`) is removed and its placement released.
- **`ObjectSpawner`** (`GameEngine.setupLevel`, then every tick next to the enemies' spawn): streams the NPC layer's
  object placements by column exactly as `EnemySpawner` does, the column being the platform's left cell. A released
  placement spawns again when the look-ahead reaches it. Placements of other neutral types do nothing in the game.

## 3. Standing on a moving solid

Player collision with active objects is overlap only, and the terrain is static, so the platform brings its own:

- **Landing and standing.** In `StaticEnvironmentCollisionGrid.handleCollision`, when the player is not rising and no
  terrain is under the feet, `standsOnAMovingSolid` asks every `MovingSolidMotionManager` for a solid whose top the
  feet come down on or rest on (`MovingSolidLevelObject.supportsFeetOf`): a foot (X + 4 to X + 11) over its top, the
  feet (Y + 32) not below the top at the start of the tick (`prevY`) and not above it now. "The top" for the start
  of the tick is the higher of its current top and its top before it last moved (`previousTop`, a placed platform's
  `drawnFrom`): the player is checked before the platform moves, so a platform rising a pixel a tick can rise into feet
  that were just above it. Without that the player missed the landing, sank into the plank and was pushed out to the
  nearer edge, often off it. The player's feet are put on
  the top, the player stops (as on ground) with DY 0, and is handed to the solid (`carry`). Doing this in the terrain
  pass, not after the objects move, means the player is on the ground when the animation picks its frame and when the
  next tick's jump is read, so there is no falling frame on a platform.
- **Carrying.** The player moves first each tick, then the platform (`WoodenPlatform.motionUpdate`), which moves each
  rider by its own X step and puts their feet back on its top (`moveThePlayers`). The next tick's snapshot is the
  carried position, so the rider's feet rest exactly on the top again and the landing test holds. A rider rides a
  falling platform down, into a pit with it. The players handed over this tick are what "stood on" means for the fall
  rule.
- **Not standing (`pushBack`)**, for each other player whose object box overlaps the platform and whose Y is not more
  than 24 px above its top: a rising player whose Y is at least 8 px below the top (small or ducking: at most 8 px
  above it) gets DY 1.0; otherwise the player is pushed out sideways to the nearer edge, and their DX is kept from
  pointing into the platform, or set to the platform's speed when it moves into them. This is positional where the
  original only set the X velocity, so the player never sinks into a platform's side.
- **The original's 1 px.** It stands the player at platform Y - 31, a pixel into the platform; the port uses Y - 32,
  as for a tile, since its sprites have no NES Y offset.

## 4. Tests

`WoodenPlatformTest` (drift, stop and fall, terminal speed, carrying, head bump, side push, landing through
`handleCollision`, no landing from below or beside), `WoodenPlatformOscillationTest` (travel, top-speed hold, easing,
riders), `LevelSceneEditorTabWoodenPlatformTest`, `ObjectStampTest`,
`ObjectPlacementStorageTest`. Cable-bound: `CableRouteTracerTest`, `CableBoundWoodenPlatformTest`,
`LevelSceneCableNetworkTest`, `LevelSceneEditorTabCableBoundPlatformTest`.

## 5. Cable-bound platforms (SMB3-137)

`LevelObjectTypeMultiTiled.WOODEN_PLATFORM_CABLE_BOUND`, a 2 x 4 stamp (64 x 32) with the 48 x 16 plank 8 px in from
its left and top. It takes no `WoodenPlatformBehaviour`: how it moves comes from the cable it is placed on.

### What the original does [research]

`OBJ_WOODENPLATFORMFALL` ($3C, 1-6 and 3-2), `OBJ_FALLINGPLATFORM` ($3A) and `OBJ_WOODENPLATUNSTABLE` ($44) all run
`ObjNorm_PathFollowPlat` (`prg002.asm` :2518).

- **Init** (`ObjInit_FallingPlatform` :2458) centers the platform: X |= 8, Y |= 6. `ObjInit_WoodenFallingPlat`
  (:2455, $3C only) also sets `Objects_Var4` = 1 first.
- **`Objects_Var4`** is the state. 0: still, the velocities are applied (both 0) and a player standing on it
  (`PlayerPlatform_Collide`) ORs in 1, so it starts on the next tick. 1: following the path. 2 or more: falling,
  `INC Objects_YVel` every tick (capped at `OBJECT_MAXFALL` by `Object_ApplyYVel`). So $3A and $44 wait for a landing
  and $3C starts at once.
- **How the levels use them (SMB3-140, World 6-4):** the two $3C ride closed loops with no cog (columns $46 and $4D)
  and move as soon as they spawn. The $44 (column $2E) rides an open path with a cog at its top end and a free end,
  and waits for the player.
- **Cog-to-cog paths go either way (SMB3-141).** Nothing in the path, its tiles or the cogs decides the start; only
  the object does, and the levels pick it case by case. 1-6: the $3C at column $21 rides a cog-to-cog path and starts
  at once, the $44 at $78 rides a cog-to-cog path too and waits, and the $44 at $4D (one cog, a free end) waits. 3-2:
  the $3C at $0B and $0F ride cog-to-cog paths and start at once; the $44 at $1B and $52 ride paths with free ends
  and wait.
- **Planning**, only when centered on the grid (Y low nibble 6 while moving vertically, else X low nibble 8): the four
  tiles of detection group 9 (`prg000.asm` :236, Y/X offsets 4/20, 4/28, 12/20, 12/28, the 2 x 2 cells around the
  48-px platform's center) are read, and the 13 `WoodenPlat_ScanIndices` (:2473) are tried around the travel direction
  (`Objects_Var5`) for a path tile matching `WoodenPlat_PathTiles` / `_PathTilesAlt`. The match sets the velocities
  from `WoodenPlat_XVel` / `_YVel` (:2502-2515): $10 (1 px) on a horizontal, vertical or 45-degree tile; $08 / $10 on
  the steep ones. So the platform's center moves one pixel a tick on its dominant axis.
- **Ends.** `TILE4_PLATFORMPULLER` ($D0, the cog) in the travel direction flips it (`EOR #$08`, :2626): it turns
  back. Any other tile: `INC Objects_Var4`, so 1 becomes 2 and the platform falls straight down from a standstill
  (the stop velocities, index 16, are 0, 0). The ticket's "the platform stops with Var4 = 1" was a misreading: running
  off a path is the fall.
- **The cog** is a background tile ($D0 of tileset 4), animated like every animated background tile by the CHR bank
  cycle: 4 frames, 8 ticks each (`kb/sprites_extraction/08-animated-background-tiles-the-shimmer-cycle.md`).

### The port

- **Cable.** `TileType.CABLE` (Land Decorations layer, not colliding). The cable is the tiles' non-transparent pixels,
  read through `CableNetwork` (`LevelSceneCableNetwork` in the game: the land decorations layer, and the terrain for
  the cogs). No tile set is needed to tell the directions apart, as the original's path tiles do. A cable tile is one
  piece of line.
- **Cog.** `LevelObjectTypeSingleTiled.CABLE_COG` (`CableCogLevelObject`, not collidable), a single-tiled level object:
  its tile is typed `OBJECT_INTERACTIVE_SINGLE`, and a level object record of type Cable Cog with the tile's id names
  it. Without that record the tile is an unconfigured interactive tile, which the terrain makes solid
  (`StaticEnvironmentCollisionGridCapabilities.toLevelObjects`), and the cable does not see a cog there.
  `CableCogAnimator` turns it, 4 frames at 8 ticks, in the layer its tile is on (`getSourceLayerAt`)
  (`sprites/object/cable/cog/0/`, written by `dev-toolbox/level/export_cable_cog.py`).
- **The route** (`CableRouteTracer`) is found tile by tile, so that cable art which does not quite meet at a tile's
  edge still joins (SMB3-137 review: in W01-L06-S01 two steep tiles meet at a peak two pixels thick, where a
  pixel-by-pixel walk ran into a dead end and saw a free end).
  - Each cable tile is one piece of line: its pixels in order, from one of the two farthest apart, by distance from
    it.
  - The start tile holds the cable pixel nearest the stamp's center (within 16 px on each axis).
  - From each end of a tile's piece, the walk joins the unvisited cable tile with an end within 3 px, the nearest
    one. A tile under a cog is never joined: the cog ends the cable there. Coming back to the start tile's other end
    closes a loop.
  - An end with no join has a cog when a cog's cell is within 3 px of it, and is free otherwise.
  - The pieces are put end to end, a gap between two joined ends filled with a straight line of pixels, and corners
    are cut so a staircase is crossed diagonally. `CableRoute` holds the pixels in order, an open cable from its left
    end.
- **Riding** (`CableBoundWoodenPlatform`, state `CableRideState`): the plank's center (24, 8 from its top-left) is put on
  the start pixel, then moves one route pixel a tick, which gives the original's 1 px a tick on straight and 45-degree
  cable and half a pixel sideways on steep cable.
  - Loop, or a cog at either end whose level object record has `data.auto = true` (`CableCogLevelObject.autoStart`,
    read through `CableNetwork.isAutoStartCogAt`; SMB3-141): `RIDING` from the start.
  - Otherwise (two cogs neither set, one cog, or none): `WAITING` until a player stands on it, `RIDING` from the
    next tick.
  - Reaching a cog: turns back on the same tick. Reaching a free end: stops on that tick (`FALLING`), then falls as
    the free fall platform does: 1/16 px more each tick, at most 4 px.
  - No cable near the center: `STILL`, a solid plank where it was placed.
- **Direction: right first.** `CableRoute.firstDirection` walks each way from the start pixel to the first point not
  straight above or below it (or to the end, or halfway round a loop) and takes the way whose point is further right;
  when both are as far right, the lower one (so a vertical cable goes down). On an open cable's end it is the only
  way there is. On a loop this is clockwise from the top side and counterclockwise from the bottom side. It replaced
  a clockwise rule (shoelace sum of the route), which sent a platform on a hook-shaped cog-cog cable left into a cog
  first. On a one-cog cable going right may first lead to the cog; it turns back there and then runs to the free end.
- **Drawing between ticks.** The players are drawn between their position at the start of the last tick and their
  current one (`PlayerPosition.interpolateBetweenPreviousAndCurrent`), while a platform drawn at its current
  position jumps a pixel a tick: on 45-degree cable that showed as shaking against the camera and a 0-1 px gap under
  the rider's feet. So each `PlacedPlatform` keeps `drawnFrom` (its position at the start of its last tick; reset by
  `holdStill` while gameplay is halted) and `placeSprite(alpha)` draws it the same fraction of the way as the players,
  through `MotionManager.interpolateVisualPositions`, which `GameEngine` calls right after the players interpolate.
  The free fall platform is drawn the same way.
- **Spawning and removal.** `ObjectSpawner` streams the placements as for the free fall platform;
  `CableBoundWoodenPlatformMotionManager` and `WoodenPlatformMotionManager` share `PlacedPlatformMotionManager` (spawn
  on the first tick, removal and release past the deletion edges or below the level). A respawned platform starts
  over from its placement, as the original's object does.
- **Editor.** See `kb/editor/11-object-placements.md`, "Cable-bound platforms".

### Differences from the original

- One stamp stands for both wooden path platforms. A loop starts at once, as $3C does on 6-4's loops. An open cable
  starts at once when a cog at one of its ends has `auto = true`, as a $3C does (1-6 column $21, 3-2), and waits for
  a landing otherwise, as a $44 does (1-6 column $78, 6-4's one-cog path). The original picks this by the object;
  the port by a flag on a cog, so a cog tile with `auto` needs its own level object record.
- The cable is followed pixel by pixel along tiles joined end to end, not re-planned on tile centers from a fixed set
  of path tiles, so any one-line cable drawing works. Junctions are not supported (the nearest join wins).
- A cable cog is a level object with its own animator, not a background tile.

## 6. Oscillating platforms (SMB3-138)

Four `WoodenPlatformBehaviour` modes on the free fall platform's stamp: `OSCILLATE_HORIZONTALLY_LONG`, `_SHORT`,
`OSCILLATE_VERTICALLY_LONG`, `_SHORT`. They never fall.

### What the original does [research]

`OBJ_OSCILLATING_H` ($27), `_HS` ($37), `_V` ($28), `_VS` ($38), all 48 x 16 with no hit action.

- **Init.** $27 and $28: `ObjInit_WoodenPlat` (`prg002.asm` :2131), only Y - 1. The X velocity, `Objects_Var5`
  (direction) and `Objects_Timer` start at 0. $37 and $38: `ObjInit_OscillatingShort` (:2152) also sets
  `Objects_Var4` = 1, the short timer.
- **`Platform_Oscillate`** (:2282): nothing while `Objects_Timer` is not 0, nor on odd `Level_NoStopCnt`. Otherwise
  the X velocity gets `OscXVel[Var5]` (-1, +1; carry clear). Reaching `OscXVelLimit[Var5]` (-$10, +$10) flips `Var5`
  and sets the timer to `OscTimerSets[Var4]`: $41 (65) long, $23 (35) short.
- **`ObjNorm_OscillatingH`** (:2271): oscillate, `Object_ApplyXVel`, `PlayerPlatform_Collide`.
  **`ObjNorm_OscillatingV`** (:2315) runs the same code on the Y velocity (copied in and out of the X velocity),
  applies Y, and clears `Object_VelCarry`: no sideways carry.
- **Timer.** `Objects_Timer` counts down in the object loop (`prg000.asm` :1855) before the object runs, not while
  halted. With the every-other-tick step, 65 and 35 give 66 and 36 ticks at full speed, the flip tick included.
- **Placed in** 1-6, 5-9, 6-3, 6-4 and a few sub-levels; the short vertical one only in 5-9.

### The port

`WoodenPlatformOscillation`, made in `WoodenPlatform.dress` for a behaviour with an `oscillationAxis` (`Axis.X` or
`Y`), gives `motionUpdate` the velocity before the platform steps:

- From rest, the speed changes by 1 sixteenth every other tick toward 16 (1 px) in the current direction, which
  starts negative: left or up first, the placement being the right or bottom end.
- On reaching 16 the direction flips and the speed is held for `fullSpeedTicks` ticks (66 long, 36 short), the
  tick it was reached included. Then the every-other-tick steps go the other way, through 0 at the far end.
- So speeding up (-1, -1, -2, -2, ... -16) and slowing down to the end mirror each other. Long: 96 px end to end, a
  sweep of 128 ticks; short: 66 px, 98 ticks. A new distance is a new JSON entry.
- The step is every other tick of the platform's own updates, not of a level counter: the first step is on its
  first tick. The ranges are the same for either parity.
- Riders and push back are those of section 3: a horizontal platform carries its rider by its X step; a vertical
  one moves its rider's feet with its top only, and rising into the feet is the `previousTop` case.
- The original's 1 px raise on spawn is not ported, as for the drifting platform.

## 7. Off-screen removal (SMB3-139)

### What the original does [research]

- `Object_DeleteOffScreen` (`prg000.asm` :4191) deletes an object whose X is past `Horz_Scroll` + $120 or
  `Horz_Scroll` - $30, and `Object_SetDeadAndNotSpawned` clears its `Level_ObjectsSpawned` bit.
- `Level_ObjectsSpawnByScroll` (`prg005.asm`) spawns a not-spawned object only when `Horz_Scroll` +
  `LOSBS_LookAhead[Scroll_LastDir]` (16 or -32), rounded down to the column, is its column. It starts afresh.
- No exception for platforms: a moving platform carried past a deletion edge by its own motion, while its placement
  column is inside the look-ahead window, is gone until the camera scrolls far enough away and back.

### The port

`PlacedPlatformMotionManager` removes a platform that is past the deletion edges (`isPastTheDeletionEdge`, 48 px left,
32 px right). With the game setting `keepPlatformsNearTheirPlacement` on (`kb/settings.md`, 2.3), it also needs the
placement's X (`PlacedPlatform.getOffset`, the stamp's top-left cell) to be past them: until then the platform keeps
moving off-screen. Once the placement is past an edge, the look-ahead is sure to reach its column on the way back, so
the platform respawns fresh. This covers every behaviour and the cable-bound platforms. Off by default.
