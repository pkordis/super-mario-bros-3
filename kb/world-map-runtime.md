# World map runtime

How a world map runs in the tester (SMB3-107, epic SMB3-96): the player walks the map's paths from its Start tile,
enters Levels and comes back. How a run starts from the editor is in `kb/world-map-editor.md`, section 16. This is a
first cut; what it leaves out is at the end.

---

## 1. The pieces

Package `game.map.run`, plus the map player and the session:

| Class | Role |
|---|---|
| `WorldMapRun` | One run: the map, its Levels and NPCs, the walk, the Levels cleared so far and the player's power-up between levels. It is the `WorldMapGround` the walk asks. Never stored. |
| `WorldMapWalk` | The walk rules, tick by tick, with no jME types (section 2). |
| `WorldMapPad` | The D-pad on one tick: the directions held, and whether one was pressed on it. |
| `WorldMapDirection` | Right, left, down, up. |
| `WorldMapNpc` | An NPC placement with its stamp. |
| `WorldMapPicture` | Draws a layer, or the NPCs, as one `BufferedImage` (section 4). |
| `WorldMapScene` | The `WorldMap` node: one map-sized quad per layer and one for the NPCs. |
| `game.player.map.MapPlayer` | The player on the map: reads the keys, ticks the walk, plays its sounds, draws the sprite and asks to enter a Level. |
| `game.map.object.WorldMapObjectLoader`, `WorldMapObjectAnimator` | The map objects and their animation (section 8). |
| `ui.editor.map.tester.WorldMapTesterSession` | A `LevelSceneTesterSession` that starts on the map and swaps between the map and the levels (section 3). |

`GameEngine` holds the run (`setWorldMapRun`). With a run set, `simpleInitApp` calls `buildWorldMap()` instead of
`buildLevel()`. `buildWorldMap` sets the context to `WORLD_MAP`, clears the level's leftovers (the motion managers,
the P-switch window, the level completion, muted effects), attaches the map node, sets the camera bounds to the map,
spawns a `WorldMapPlayer` (`PlayerFactory` builds one for `WORLD_MAP`) in the run's power-up, replaces the HUD, clears the
timer and plays the map's music (none stops the music). It also loads the map objects into their animators (section 8).
`buildLevel` sets the context back to `LEVEL_SCENE`. In `WORLD_MAP` the engine's tick runs the fade, the players, the map
object animators and the HUD only.

## 2. Walking the paths

The original's map movement (dasm `prg010.asm`: `MO_NormalMoveEnter`, `Map_CheckDoMove`, `MapTile_Get_By_Offset`,
the `Map_MoveRepeat` count in `Map_DoMap` around `PRG010_C3F2`) ported to `WorldMapWalk`:

- **A step is two cells.** Holding exactly one direction, the step is taken when the cell next to the player in that
  direction can be walked (section 2, "What can be walked"). The player then moves 32 pixels at 2 pixels a tick
  (16 ticks) and lands two cells on. Only the crossed cell is checked, as in the original (`Map_CheckDoMove` looks
  at the adjacent tile only); the landing cell must only be on the map. Two directions held at once move nowhere.
- **The start of a step plays `MOVE_CURSOR`** (the original's `SND_MAPPATHMOVE`). A direction **pressed** where no
  step can be taken plays `BLOCK` (`SND_PLAYERBUMP`); holding it on does not repeat the bump.
- **Holding a direction**: while the player stands, a hold count goes up by one each tick up to 24
  (`HOLD_REPEAT_TICKS`), and goes to "released" (-1) when no direction is held. A step may start only at 0 (the tick
  of a new press) or at 24. So a held direction takes the first step at once, waits 23 ticks after it ends, then
  steps again with no pause for as long as it is held. The count does not move during a step.
- **A Level not cleared yet holds the player.** On a cell that blocks passage (`WorldMapRun.blocksPassage`: a Level
  there with a scene, not yet cleared in this run), a held direction other than the way back (the reverse of the last
  step) moves nothing; a press there still bumps. This is the original's rule for an uncleared panel (the
  `Map_PrevMoveDir` / `Map_RevDir` check), minus the Judgem's cloud, which is not ported. At the start there is no
  last step, so a Start tile with a Level on it would hold the player in every direction; a Start tile is not a level
  tile, so it does not happen.
- **After a level** `stand()` forgets the hold (the original sets `Map_MoveRepeat` to `$FF` when the map comes back).
- The player is drawn on the cell (the original draws map sprites one line lower, a hardware detail not copied).

### What can be walked

`WorldMapRun.isWalkable(cell)`: on the map, a `MAP_PATH` or `MAP_BRIDGE` tile on Paths and Levels, and no
`MAP_LOCK_GATE` on Active Map Objects. The original has horizontal and vertical path tiles
(`Map_Object_Valid_Left` .. `_Up`: only horizontal ones for left and right, vertical ones for up and down); this
project has one Path type, so a path cell can be crossed in any direction. Two paths side by side would therefore
connect; keep a cell between parallel paths. Locks block until opening them is built.

## 3. Entering a level and coming back

- **A** (the jump key, X) while the player stands asks to enter the Level on the cell
  (`WorldMapRun.findLevelAt`): an NPC's Level first, then the level tile's. A Level counts only while its level
  tile or NPC is still on its cell and it has a level scene. No Level there: nothing happens. `WorldMapPlayer` publishes
  `WorldMapLevelEntryRequested`; the session handles it.
- **Entering** (`WorldMapTesterSession.onLevelEntryRequested`): the scene is read with `LevelSceneService.findById`.
  A scene no longer stored does nothing. Otherwise the map music stops, `LEVEL_START` plays (`SND_MAPENTERLEVEL`),
  the screen fades out (`STANDARD`), the map node is taken down, and the scene runs from its start in the run's
  power-up with a fresh timer (`LevelRunStart(mode, true)`, `runLevelScene`). Then it fades in.
- **In the level** everything is as in Run Level: pipes, R to restart the level (from its own start, small).
- **Coming back**: `LevelCompleted` (the card taken and the exit played) or `PlayerDied` (the death music over) fades
  out, takes the level down (`leaveLevelScene`), returns the run from the level and builds the map again
  (`buildWorldMap`), then fades in. The player stands on the Level's cell, which never changed. A completed Level is
  cleared for the rest of the run, so it lets the player pass, and the player keeps the power-up the level ended with;
  a death brings the player back small and the Level still holds them. `TestSessionEventListener` sends both events to
  `onLevelCompleted` / `onPlayerDied`, which restart the level by default, so Run Level is unchanged.
- **R on the map** does nothing; so does a level end that arrives while the map shows or a swap is under way.
- The original's entry effect (`Map_EnterLevel_Effect`, the closing border) is not ported; a fade stands in for it.

## 4. Drawing

- **Layers**: every layer, bottom to top, shown or hidden in the editor, each baked once into a map-sized texture at
  its layer's z. Paths and Levels has the Level numbers drawn over its numbered level tiles with
  `LevelNumberOverlay`, as the editor grid does (`kb/world-map-editor.md`, "The level number").
- **NPCs**: their stamp tiles drawn at their placements into one more texture, half a layer step above Active Map
  Objects. They do not move yet.
- **The camera** follows a target at the centre of the player's cell on both axes (no scroll window, `kb/camera.md`),
  clamped to the map. A map 9 rows high is shorter than the 12 visible rows, so it is centred and does not scroll
  vertically. `WorldMapPlayer.updateInCameraState` clears the level's scroll models, which a level leaves set.
- **The player sprite** (`WorldMapPlayer`): `sprites/player/mario/map/<shrunk,normal,raccoon,tanooki>/frame_0..1.png`,
  picked by the power-up. Small is 16 x 16; the others are 16 x 32 and stand on the cell with their upper half on the
  cell above. The frame flips every 8 ticks (the original uses `Counter_1 & 8`).

### The sprites' source

`Map_DrawPlayer` (prg010) builds the sprite from `Map_Power_Pats_F1` / `_F2` and `Map_Power_Attrib_F1` / `_F2`, four
8x16 sprites (upper left, upper right, lower left, lower right). Pattern `$27` hides the upper pair, so small Mario
is only the lower 16 x 16. While the map shows, the sprite banks are `$20` to `$23` (prg030, "Load world map
graphics"), so patterns `$00-$3F` are in `CHR/chr032`, `$80-$BF` in `chr034` and `$C0-$FF` in `chr035`. An 8x16
sprite of pattern P is tile `P & $FE` over tile `P | 1`.

| Power-up | Frame 1 (UL, UR, LL, LR) | Frame 2 | Colour 1 |
|---|---|---|---|
| Small | `$27 $27 $2D $2F` | `$27 $27 $2F $2D`, lower pair flipped | `$16` |
| Super | `$B1 $B1 $B3 $B7` | `$B1 $B1 $B7 $B3`, lower pair flipped | `$16` |
| Raccoon | `$B9 $B9 $B3 $B7` | `$B9 $B9 $B7 $B3`, lower pair flipped | `$16` |
| Tanooki | `$AD $AD $C1 $C1` | `$BD $BD $C3 $C3` | `$17` |

The upper right is always the upper left flipped. Colours: sprite palette 0 of the map (`PalSet_Maps`, prg027:
`$16 $36 $0F`), with colour 1 patched per power-up (`Map_PostJC_PUpPP1`, prg010). The RGB values are those of the
level Mario sprites: `$16` (181, 49, 32), `$36` (255, 204, 197), `$0F` black; `$17` (153, 78, 0).

## 5. Sounds and music

| Sound | When |
|---|---|
| `MOVE_CURSOR` | A step starts. |
| `BLOCK` | A direction is pressed where no step can be taken. |
| `LEVEL_START` | A Level is entered, with the map music stopped. |
| The map's music | `buildWorldMap`, each time the map is shown; a map without music is silent. |

## 6. Not built yet

NPC animation, movement and battles (SMB3-109) (the original enters a Hammer Bros. fight when the player walks into them), cleared panels
drawn as such, locks opening, rocks, canoes, draw bridges, the hand traps, pipes between maps, the inventory (B), the
world intro box with `WORLD_START`, lives, game over, the 2P mode, and the entry border effect. Cleared Levels are
kept for the run only.

## 7. Tests

`WorldMapWalkTest` (a step and its timing, the bump, two directions, the hold pause and repeat, a new press, the way
back off a blocking cell, the map edge, standing), `WorldMapRunTest` (what can be walked, which Level is entered,
clearing and dying), `WorldMapPictureTest` (a layer with the Level number, the NPCs), `WorldMapTesterSessionTest` (the
round trip: entering with the sound and the power-up, finishing, dying, a missing scene, R and level ends on the map,
the tab title), `WorldMapTestRunTargetTest` (the label, the Start tile check, what the run gets). Nothing tests the
jME side (`WorldMapScene`, `WorldMapPlayer`, `GameEngine.buildWorldMap`); try it in the editor.

## 8. Map objects (SMB3-108)

What a map object is and how one is made is in `kb/world-map-editor.md`, section 17.

- **Loading.** `buildWorldMap` builds the `WorldMapScene` node, attaches it and calls `WorldMapObjectLoader.load`: it
  resets the `WorldMapObjectAnimator` family, finds every cell of Decorations, Paths and Levels and Active Map Objects
  whose tile has a map object record of a known type (`WorldMapObjectService.findAllByTiles`; an unknown type is
  logged and skipped), adds a `WorldMapObject` (cell, type, the layer it was found on) to the animator of its type
  (`Animator.Registry.findSuitableWorldMapObjectAnimator`), and registers every map animator with the layer
  geometries of the node (found by the layer names, Background left out) and the map's dimensions, which paints frame 0.
  Background is never read. Coming back from a level builds the map again, so the animation restarts.
- **Ticking.** `GameEngine.simpleUpdate` calls `update()` on every `WorldMapObjectAnimator` on each `WORLD_MAP` tick. The
  map animators are not `MotionManager`s, so the level scene never ticks or resets them, and the map build never
  touches the level animators.
- **The animators.** `game.object.SingleTiledObjectAnimator` holds what the level scene and the map share: the
  population, painting a 16 x 16 frame into the cell of a baked layer texture (row 0 is the bottom of the layer), frame
  cycling at the animator's own ticks per frame, pause and resume per cell, freeze and reset. On top of it,
  `game.object.level.LevelSceneObjectAnimatorSingleTiled` paints into the interactive objects layer, and
  `game.object.map.WorldMapObjectAnimator` paints each object into the layer it sits on. Each concrete map animator is a
  singleton naming its types, frames and ticks per frame, like the level ones.
- **Dancing Bush** (`DANCING_BUSH`, stored as `MAP_BUSH_TREE` on Decorations): `DancingBushAnimator`, 4 frames
  (`sprites/map/bush/dancing/frame_0..3.png`) at 18 ticks a frame.

### The original's map animation

`Map_DoAnimations` (prg011, called from prg030 while the map runs): every animated map background tile shares one
4-frame cycle, made by switching the background pattern page `PatTable_BankSel` through `Map_AnimCHRROM` =
`$14, $70, $72, $74`. `World_Map_AnimT` counts down from `Map_AnimSpeeds[world * 4 + frame]` and the frame moves on
when it goes below 0, so a frame shows for the value + 1 ticks: W1 18, W2 32, W3 24, W4 24, W6 12, W7 30, W8 16,
W9 21. World 5 does not animate (frame 0 always), nor does World 8's last screen (Bowser's castle), and World 3 runs
2 of the 4 frames, picked by `World3_Bridge` (the draw bridges are part of its animation). This project gives each
map object animator its own speed instead; the Dancing Bush uses World 1's. Per-world speeds and the World 3 and 5
cases are not built.

Animated map tiles in `smb3.asm`: `TILE_DANCINGBUSH = $B4`, `TILE_DANCINGPALM = $BB` (World 2),
`TILE_DANCINGFLOWER = $BD`. The palm and the flower are later tickets, one animator each.

### Tests

`WorldMapObjectAnimatorTest` (the Dancing Bush's frames and speed, frame 0 on registering in the object's cell and
layer only, the cycle and its loop, a paused cell, a freeze, a reset, a type not played), `WorldMapObjectLoaderTest`
(the objects of every layer but Background, unknown records and empty cells skipped, the reset, the hand-over and the
registration with the layer geometries). The level side of the shared animator stays covered by
`PowerSwitchSubstitutionWhileHaltedTest`, `NoteBlockAnimatorTest` and the block bounce tests.
