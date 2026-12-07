# World map runtime

How a world map runs in the tester (SMB3-107, epic SMB3-96): the player walks the map's paths from its Start tile,
enters Levels and comes back. How a run starts from the editor is in `kb/world-map-editor.md`, section 16. This is a
first cut; what it leaves out is at the end.

---

## 1. The pieces

Package `game.map.run`, plus the map player and the session:

| Class | Role |
|---|---|
| `WorldMapRun` | One run: the map, its Levels and NPCs, the brothers' patrol, the walk, the Levels cleared so far and the player's power-up between levels. It is the `WorldMapGround` the walk asks and the `WorldMapPatrolGround` the patrol asks. Never stored. |
| `WorldMapWalk` | The walk rules, tick by tick, with no jME types (section 2). |
| `WorldMapPad` | The D-pad on one tick: the directions held, and whether one was pressed on it. |
| `WorldMapDirection` | Right, left, down, up. |
| `WorldMapNpc` | An NPC placement with its stamp. |
| `WorldMapPatrol`, `WorldMapBrother`, `BrotherLanding` | The Hammer Bros. and their patrol, tick by tick, with no jME types (section 9). |
| `WorldMapBrotherSprites` | One sprite per brother, moved and animated from the patrol (section 9). |
| `WorldMapPicture` | Draws a layer, or the NPCs, as one `BufferedImage` (section 4). |
| `WorldMapScene` | The `WorldMap` node: one map-sized quad per layer, one for the NPCs that never move, and the brothers' sprites. |
| `game.player.map.WorldMapPlayer` | The player on the map: reads the keys, ticks the walk (not while the brothers march), plays its sounds, draws the sprite and asks to enter a Level, on A or on meeting a brother. |
| `game.map.object.WorldMapObjectLoader`, `WorldMapObjectAnimator` | The map objects and their animation (section 8). |
| `ui.editor.map.tester.WorldMapTesterSession` | A `LevelSceneTesterSession` that starts on the map and swaps between the map and the levels (section 3). |

`GameEngine` holds the run (`setWorldMapRun`). With a run set, `simpleInitApp` calls `buildWorldMap()` instead of
`buildLevel()`. `buildWorldMap` sets the context to `WORLD_MAP`, clears the level's leftovers (the motion managers,
the P-switch window, the level completion, muted effects), attaches the map node, sets the camera bounds to the map,
spawns a `WorldMapPlayer` (`PlayerFactory` builds one for `WORLD_MAP`) in the run's power-up, replaces the HUD, clears the
timer and plays the map's music (none stops the music). It also loads the map objects into their animators (section 8).
`buildLevel` sets the context back to `LEVEL_SCENE`. In `WORLD_MAP` the engine's tick runs the fade, the players, the map
object animators, the brothers' patrol (`tickTheBrothers`, not while a blocking fade halts the map) and their sprites,
and the HUD only.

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
  (`WorldMapRun.findLevelAt`): an NPC's Level first, then the level tile's. A brother's Level is not entered with A:
  meeting him enters it (section 9). A Level counts only while its level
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
- **NPCs**: the stamp tiles of the NPCs that never move drawn at their placements into one more texture, half a layer
  step above Active Map Objects. The brothers are not in it; each has a sprite of its own at the same height (section 9).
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
| `HAMMER_BRO_MOVEMENT` | Every 16 ticks while the brothers march (section 9). |
| The map's music | `buildWorldMap`, each time the map is shown; a map without music is silent. |

## 6. Not built yet

The other NPCs' animation and movement (airships, the Coin Ship, canoes, the HELP bubble, the World 7 plant, the music box
sleep; section 9), the original's skid back after any death, cleared panels
drawn as such, locks opening, rocks, canoes, draw bridges, the hand traps, pipes between maps, the inventory (B), the
world intro box with `WORLD_START`, lives, game over, the 2P mode, and the entry border effect. Cleared Levels are
kept for the run only.

## 7. Tests

`WorldMapWalkTest` (a step and its timing, the bump, two directions, the hold pause and repeat, a new press, the way
back off a blocking cell, the map edge, standing, back to the step start), `WorldMapRunTest` (what can be walked, which
Level is entered, clearing and dying, where a brother lands, meeting, beating and losing to a brother, what costs the
turn), `WorldMapPatrolTest` (section 9), `WorldMapPictureTest` (a layer with the Level number, the NPCs), `WorldMapTesterSessionTest` (the
round trip: entering with the sound and the power-up, finishing, dying, a missing scene, R and level ends on the map,
the tab title), `WorldMapTestRunTargetTest` (the label, the Start tile check, what the run gets). Nothing tests the
jME side (`WorldMapScene`, `WorldMapBrotherSprites`, `WorldMapPlayer`, `GameEngine.buildWorldMap`); try it in the editor.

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

## 9. Hammer Bros. on the map

SMB3-109. The Hammer Bro., Boomerang Bro., Fire Bro. and Sledge Bro. NPCs (`EnemyType.isMapBrother`) patrol the map.
Their bounds are not data: they are the same rules on every map, built into `WorldMapPatrol` and
`WorldMapRun.brotherLandingOn`, so the editor has nothing to set. A brother is a 1 x 1 NPC placed on Active Map Objects
as before; a Level anchored on his cell (`LevelAnchor.NPC`) becomes his and follows him.

Ported from dasm `prg011.asm`: `Map_Object_Do_All`, `Map_Object_March`, `Map_Object_March_NonNormal`,
`Map_MarchValidateTravel`, `Map_Object_March_PickTravel`, `Map_Object_Forbid_LandingTiles`, `Map_MarchXtraForbidTiles`,
`MapObjects_UpdateDrawEnter`, `MapObj_DrawAndEnter` (frames, mirroring, entry), `MapObject_Pat1/2`, `MapObject_Attr1/2`;
`prg010.asm`: `MO_HammerBroMarch` (the snap to the grid), `MO_Wait8Proceed`, `Map_Object_Valid_Left .. _Up`, the
`Map_Operation` table; `prg011.asm` `Map_NoLoseTurnTiles` and `MO_DoLevelClear` (which Levels keep the turn).

### The sway

While the player walks, every brother walks back and forth about his cell. One counter, shared by all, moves on every
4 ticks through 32 positions; position `p` puts the brother `p - 8` pixels right of his cell for `p` 0 to 15, then
`24 - p` for 16 to 31, so he goes from 8 left to 8 right and back in 128 ticks. He faces the way he walks. Every other
brother (in placement order, the 2nd, 4th, ...) is the mirror: half a cycle on, walking the other way. Only `x` moves.

### The march

After a turn the player loses (`WorldMapRun.returnFromLevel` calls `WorldMapPatrol.marchAfterTheTurn`), the brothers
march on the next tick the map runs (after the fade in). A turn is lost on every death, and on every clear except of a
Toad House, a spade panel or a pipe tile, or of an N-Spade or White Toad House NPC's Level.

- **A leg is two cells**, 1 pixel a tick, 32 ticks. The cell crossed must be walkable as for the player (a path or a
  bridge, no lock); the cell landed on must not be avoided.
- **Picking the way**: three random picks among the three ways other than back (back is the reverse of the way he
  last went: the way he swayed at the start, then the way of the last leg), then back, then he stays. A brother on the
  player's cell does not march.
- **Landing** (`BrotherLanding`): `FORBIDDEN` for the Start tile, pipes, spade panels, a Level cleared in this run and
  off the map; `MARCH_OVER` for the other level tiles (Levels not cleared, fortresses, castles, Toad Houses): he takes
  another leg from there, not back; `STOP` anywhere else. With no leg to take he stays on the level tile.
- **On the player**: a brother landing on the player's cell stops there; the fight follows once the march is over.
- **On another**: landing on a brother who stands still sends both on another leg; landing on an NPC that never moves
  sends him on another.
- **The end**: when no brother marches, all stand exactly on their cells, the sway restarts at position 8 (offset 0,
  so there is no jump) and the player waits 8 more ticks. `holdsThePlayer` is true from the lost turn to then: the
  player can neither walk nor enter.
- **Sound**: `HAMMER_BRO_MOVEMENT` on every 16th tick of the patrol's counter while they march.

The original starts the march from the swayed position, so with the brother left of his cell it checks the tiles of the
cell to the left. This project checks from the cell.

### Meeting a brother

The player meets a brother when the walk's pixel position is exactly his cell's, which also happens halfway through a
step crossing his cell, and not while the patrol holds the player (`WorldMapPatrol.findMetBy`,
`WorldMapRun.findBrotherLevelMet`). With a Level that has a scene, `WorldMapPlayer` asks to enter it at once (once per
meeting, so a missing scene does not ask every tick), and entering stops the walk where it is (`WorldMapRun.enter`).

- **Beaten** (the Level cleared): the brother leaves the map for the rest of the run. The player stays on his cell.
- **Lost** (the player died): the player goes back to the cell the last step set off from
  (`WorldMapWalk.returnToStepStart`), so he is not met again at once. The brothers then march. Other Levels still bring
  the player back on their cell.
- A brother without a Level is never fought; the player walks through him.

### Drawing

`WorldMapBrotherSprites`, built by `WorldMapScene`, ticked by `GameEngine`: one 16 x 16 quad per brother still on the
map, at the brother's pixel, half a layer step above Active Map Objects. Two frames,
`sprites/map/brother/frame_0..1.png` (`kb/sprites_extraction.md`, section 11), the same for the four kinds; the frame
changes every 8 ticks, every 4 while that brother marches. The frames face left; facing right the quad is mirrored by a
negative `x` scale (face culling off). A brother faces right only swaying or marching right.

### Not built

The music box (brothers asleep), the other moving NPCs (the airship's flight after a death, the Coin Ship, the canoe),
the brothers' item reward, and 2P turns.

### Tests

`WorldMapPatrolTest`: the sway (start, a pixel per 4 ticks, the turn halfway, the full cycle, the mirrored brother), a
leg's 32 ticks, the 8-tick wait, the way back as last resort, no way to go, an avoided landing, marching over a level
tile, a brother on or marching onto the player, landing on an NPC or on another brother, the sound, the frames, meeting
and a beaten brother. `WorldMapRunTest` covers the landing rules on real tiles and the round trip with a brother.
