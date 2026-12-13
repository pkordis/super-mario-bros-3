# World map runtime

How a world map runs in the tester (SMB3-107, epic SMB3-96): the player walks the map's paths from its Start tile,
enters Levels and comes back. How a run starts from the editor is in `kb/world-map-editor.md`, section 16. This is a
first cut; what it leaves out is at the end.

---

## 1. The pieces

Package `game.map.run`, plus the map player and the session:

| Class | Role |
|---|---|
| `WorldMapRun` | One run: the map, its Levels and NPCs, the world intro, the brothers' patrol, the walk, the Levels cleared so far and who cleared each, the sequence after a level, and the player's power-up between levels. It is the `WorldMapGround` the walk asks and the `WorldMapPatrolGround` the patrol asks; `tick` runs the intro, then the sequence after a level, then the patrol. Never stored. |
| `WorldMapWalk` | The walk rules, tick by tick, with no jME types (section 2). |
| `WorldMapPad` | The D-pad on one tick: the directions held, and whether one was pressed on it. |
| `WorldMapDirection` | Right, left, down, up. |
| `WorldMapNpc` | An NPC placement with its stamp. |
| `WorldMapPatrol`, `WorldMapBrother`, `BrotherLanding` | The Hammer Bros. and their patrol, tick by tick, with no jME types (section 9). |
| `WorldMapBrotherSprites` | One sprite per brother, moved and animated from the patrol (section 9). |
| `WorldMapIntro`, `WorldMapStars`, `WorldMapIntroCard` | The world intro, tick by tick and as pixels, with no jME types (section 11). |
| `WorldMapClearEffect`: `WorldMapPanelFlip`, `WorldMapPoof`; `ClearedPanel`, `ClearedPanelColour`; `WorldMapClearEffectSprite`: `WorldMapPanelFlipSprite`, `WorldMapPoofSprite` | A cleared Level tile flipping over, poofing or crumbling to its picture (sections 12 and 15). |
| `WorldMapReturn`, `WorldMapReturnStage`, `WorldMapBadge` | The sequence after a level, tick by tick, and the badge shown in the player's place after a clear (section 14). |
| `WorldMapScreen` | What is fixed to the screen over the map: the frame, the intro's card and stars (sections 10 and 11). |
| `WorldMapPicture` | Draws a layer, or the NPCs, as one `BufferedImage` (section 4). |
| `WorldMapScene` | The `WorldMap` node: one map-sized quad per layer, one for the NPCs that never move, the brothers' sprites and a flipping panel. `GameEngine` attaches the `WorldMapScreen` node to it, so both come down together when a Level is entered. |
| `game.player.map.WorldMapPlayer` | The player on the map: reads the keys, ticks the walk (not while `WorldMapRun.holdsThePlayer`: the intro, the sequence after a level), plays its sounds, draws the sprite (not during the intro; the badge instead during the sequence after a level) and asks to enter a Level, on A or on meeting a brother. |
| `game.map.object.WorldMapObjectLoader`, `WorldMapObjectAnimator` | The map objects and their animation (section 8). |
| `ui.editor.map.tester.WorldMapTesterSession` | A `TesterSession` (`ui.editor.tester`, shared with `LevelSceneTesterSession`) that starts on the map and swaps between the map and the levels (section 3). |

`GameEngine` holds the run (`setWorldMapRun`). With a run set, `simpleInitApp` calls `buildWorldMap()` instead of
`buildLevel()`. `buildWorldMap` sets the context to `WORLD_MAP`, clears the level's leftovers (the motion managers,
the P-switch window, the level completion, muted effects), attaches the map node, sets the camera's framed bounds
(section 10), spawns a `WorldMapPlayer` (`PlayerFactory` builds one for `WORLD_MAP`) in the run's power-up, empties the
P-meter (publishing `PlayerPowerLost` if it was full, section 13), builds the `WorldMapScreen`, replaces the HUD,
clears the timer and plays the map's music (none stops the music; after a clear the music is held back until the
sequence after the level ends, section 14). It also loads the map objects into their animators
(section 8). `buildLevel` sets the context back to `LEVEL_SCENE`. In `WORLD_MAP` the engine's tick runs the fade, the
players, the map object animators, the run's own sequence (`tickTheMap` calls `WorldMapRun.tick`: the intro, the
sequence after a level, the brothers' patrol; not while a blocking fade halts the map) and the sprites, and the HUD
only. After the ticks,
each render frame moves the screen node onto the camera (`WorldMapScreen.follow`).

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
  the border closes in (`FadingEngine.closeTheBorder`, 49 ticks, `kb/screen-fades.md`, "The closing border"), the map
  node is taken down, and the scene runs from its start in the run's power-up with a fresh timer
  (`LevelRunStart(mode, true)`, `runLevelScene`). Then it fades in (`STANDARD`).
- **In the level** everything is as in Run Level: pipes, R to restart the level (from its own start, small).
- **Coming back**: `LevelCompleted` (the card taken and the exit played) or `PlayerDied` (the death music over) fades
  out, takes the level down (`leaveLevelScene`), returns the run from the level and builds the map again
  (`buildWorldMap`), then fades in. The player stands on the Level's cell, which never changed. A completed Level is
  cleared for the rest of the run, so it lets the player pass, and the player keeps the power-up the level ended with;
  a death brings the player back small and the Level still holds them. `TestSessionEventListener` sends both events to
  `onLevelCompleted(LevelCompleted)` / `onPlayerDied`, which restart the level by default, so Run Level is unchanged.
- **Who cleared it**: `LevelCompleted.collector` is the identity of the player who took the card
  (`LevelCompletion.tickExiting` reads the collecting player's `PlayerData`). The session hands it to
  `WorldMapRun.returnFromLevel(cleared, mode, clearer)`, which keeps it per Level (`levelClearers`; `null` when it is
  not known). A cleared numbered panel then flips over to that player's initial (section 12).
- **R on the map** does nothing; so does a level end that arrives while the map shows or a swap is under way.

## 4. Drawing

- **Layers**: every layer, bottom to top, shown or hidden in the editor, each baked once into a map-sized texture at
  its layer's z. Paths and Levels has the Level numbers drawn over its numbered level tiles with
  `LevelNumberOverlay`, as the editor grid does (`kb/world-map-editor.md`, "The level number"); a cleared numbered
  panel that has flipped gets its `ClearedPanel` picture instead (section 12).
- **NPCs**: the stamp tiles of the NPCs that never move drawn at their placements into one more texture, half a layer
  step above Active Map Objects. The brothers are not in it; each has a sprite of its own at the same height (section 9).
- **The camera** follows a target at the centre of the player's cell on both axes (no scroll window, `kb/camera.md`),
  clamped to the map widened by the frame's margins (section 10). `WorldMapPlayer.updateInCameraState` clears the
  level's scroll models, which a level leaves set.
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
| `WORLD_START` | The intro's stars come out (`SND_MAPENTERWORLD`, section 11). |
| `INVENTORY_FLIP` | A cleared panel starts flipping over (section 12). Since SMB3-111; `LEVEL_CLEAR` stood in before. |
| `TANOOKI` | A cleared Toad House or spade panel starts its poof (section 15): the original's poof sound, the one a leaf or a Tanooki suit makes. |
| `BREAKING_BLOCK` | A cleared fortress turns to rubble (section 15): the original's crumble. |
| The map's music | `buildWorldMap`, each time the map is shown; a map without music is silent. After a clear it is stopped on the build and starts on the first tick after the sequence after the level (section 14). |

## 6. Not built yet

The other NPCs' animation and movement (airships, the Coin Ship, canoes, the HELP bubble, the World 7 plant, the music box
sleep; section 9), the original's skid back after any death, locks opening, rocks, canoes, draw bridges, the hand traps,
pipes between maps, the inventory (B), game over and the 2P mode (an intro per player). Cleared Levels are kept for the
run only. The world number, the poof and the rubble, and the status bar at the end of the closing border came with
SMB3-111.

## 7. Tests

`WorldMapWalkTest` (a step and its timing, the bump, two directions, the hold pause and repeat, a new press, the way
back off a blocking cell, the map edge, standing, back to the step start), `WorldMapRunTest` (what can be walked, which
Level is entered, clearing and dying, a cleared panel's flip and its clearer, the sequence after a clear, a clear
without a flip and a death, the badge's player (after a death too), the brothers on their cells, the intro holding the
player, where a brother lands, meeting, beating and losing to a brother, what costs the turn, the world number, no
effect after a death, a castle or a pipe, a Toad House's poof and colour, a fortress's rubble), `WorldMapReturnTest`
(each stage's ticks, the flip's sound, a poof's stage, no effect, a march and its sound, the brothers animating in
place, a death), `WorldMapPoofTest` (the frames, the poof and crumble sounds, the pictures), `ClearedPanelColourTest`
(counting a tile's colours), `WorldMapPatrolTest` (section 9), `WorldMapIntroTest` (the card's 128 ticks, the wipe, the
stars' start, widest circle, twinkle and landing, the end on tick 175), `WorldMapIntroCardTest` (the text, the lives,
the icon, the wiped strips, an unknown character), `WorldMapPanelFlipTest` (the frames, the sound, the initial's
picture), `WorldMapPictureTest` (a layer with the Level number, a cleared panel, a fortress's rubble, the NPCs),
`WorldMapTesterSessionTest` (the round trip: entering with the sound and the power-up, finishing, the card's taker as
clearer, dying, a missing scene, R and level ends on the map, the tab title), `WorldMapTestRunTargetTest` (the label,
the Start tile check, what the run gets), `HeadsUpDisplayTimerRenderingTest` (000 on the map). Nothing tests the jME
side (`WorldMapScene`, `WorldMapScreen`, `WorldMapBrotherSprites`, `WorldMapPanelFlipSprite`, `WorldMapPoofSprite`,
`WorldMapPlayer`, `CameraState.setFramedBounds`, `GameEngine.buildWorldMap`); try it in the editor.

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

After a turn the player loses, the brothers march in the march stage of the sequence after the level (section 14):
`WorldMapReturn` calls `WorldMapPatrol.marchAfterTheTurn` on that stage's first tick. A turn is lost on every death,
and on every clear except of a Toad House, a spade panel or a pipe tile, or of an N-Spade or White Toad House NPC's
Level.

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
- **The end**: when no brother marches, all stand exactly on their cells and the sway will restart at position 8
  (offset 0, so there is no jump). The 8-tick wait after it belongs to the sequence after the level (section 14),
  which also runs it when the turn is kept. The player can neither walk nor enter until then.
- **Sound**: `HAMMER_BRO_MOVEMENT` on every 16th tick of the patrol's counter while they march.

The original starts the march from the swayed position, so with the brother left of his cell it checks the tiles of the
cell to the left. This project checks from the cell.

### Meeting a brother

The player meets a brother when the walk's pixel position is exactly his cell's, which also happens halfway through a
step crossing his cell, and not while the brothers march (`WorldMapPatrol.findMetBy`,
`WorldMapRun.findBrotherLevelMet`; the player does not look while the map holds them). With a Level that has a scene,
`WorldMapPlayer` asks to enter it at once (once per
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

## 10. The frame and the half bottom row (SMB3-110)

The same on every map, so nothing is set in the editor.

- **What the original shows.** The map screen is 256 x 192 above the status bar (the split is at line 192). The map's
  rows sit at y = 32 + 16r; the row of the tile memory above them is the top border (`$4E`: black over a frame line),
  the one under them is the bottom border, `Map_Bottom_Tiles` (prg012: `TILE_BORDER1` = `$4F` on most worlds,
  `TILE_BORDER2` on World 5, `TILE_BORDER3` on World 8). `$4F` is plain land in its upper half (pattern `$FE`, colour
  3 of the land palette) and the frame line in its lower half (`$CE`), so the land seems to end in a half row 8 pixels
  high. The map's own columns 0 and 15 are black (`$02`), and `Scroll_Map_SpriteBorder` / `Map_BorderSprites`
  (prg010) draw the frame's sides and rounded corners as sprites (patterns `$01`, `$03`, `$05`, `$07`, `$09`, `$0B`,
  sprite palette 1). So the map shows through a window from x 16 to 239 and y 32 to 183.
- **This project.** The half row is the map's own last row: a map is drawn 10 rows for the 9 of the original, and the
  frame's bottom edge covers the lower half of row 10. `sprites/map/border/frame.png` (256 x 192, section 12 of
  `kb/sprites_extraction.md`) is black with the window transparent and a 2 pixel line (255, 204, 197) 3 pixels out of
  it, at x 11-12 and 243-244 and y 27-28 and 187-188, rounded at the corners. `WorldMapScreen` holds it at its z of
  0.4, over everything on the map but the player: the player's sprite (`WorldMapPlayer.PLAYER_Z`) sits a layer step above
  the frame, so a large player on the window's top row, whose upper half reaches into the frame, is not cut. The
  original's sprite border covers the player there; this project shows the whole sprite on purpose.
- **The camera.** `CameraState.setFramedBounds(columns, rows, margins)` with `GameEngine.WORLD_MAP_MARGINS` (left and
  right one cell, top two, from `WorldMapScreen.WINDOW_*`): the camera may look that far past the map's left, right
  and top, and no further than its bottom. A 14 x 10 map fills the window exactly and does not scroll; a larger one
  scrolls inside it; a smaller one is held at the window's top left corner rather than centred.
- **Fixed to the screen.** `WorldMapScreen`'s node is a child of the map node, moved every render frame to the
  camera's snapped position (`CameraState.getPosition`, the camera's centre, less half the view), so its children are
  placed in screen pixels (`place`, y down). `toScreen` turns a point of the map into screen pixels the same way.

## 11. The world intro (SMB3-110)

The first time the map shows in a run, a card names the world, the player and their lives; then stars come out and
land on the player. Coming back from a level skips it (`returnFromLevel` calls `WorldMapIntro.skip`).

Ported from dasm prg010: `MO_WorldXIntro`, `WorldIntro_BoxTimer` (`Map_Intro_Tick` = `$80`),
`Map_WorldIntro_DrawPlayer` (`Map_WorldIntro_PSpr`, `Map_WorldIntro_PSPat`), `WorldIntro_EraseAndStars`,
`Map_Intro_Erase1Strip`, `WorldIntro_CompleteStars`, `Video_DoWXMario00` / `Video_DoWXLuigi00` (the card's tiles,
queued from prg030) and `Map_ConfigWorldIntro` (the world digit and the lives); prg011 `MapStarsIntro_DoStarFX`,
`MapStarsIntro_Init`, `MapStarsIntro_Do`, `MSI_DefaultRadii`, `MSI_RadSize`, `MSI_CalcStarsXY`, `MSI_CalcXOffset`,
`MSI_CalcDeltaAndSteps`, `MSI_DrawStar`, `MapStarsIntro_Patterns`; prg026 `StatusBar_UpdateValues` (a blank tens
digit for fewer than 10 lives).

### The timeline (`WorldMapIntro`)

| Tick | What happens |
|---|---|
| 1-128 | The card shows. The player is not drawn, the brothers are hidden and nothing moves; the map's music and its animated tiles run. |
| 129 | The first 16 pixel strip of the card is wiped; the stars start and `WORLD_START` plays (the original's init frame draws no star). |
| 130-136 | One more strip a tick, left to right; the card is gone after tick 136. |
| 130-152 | The stars widen, radius +4 a tick, 4 to 92. |
| 153-174 | They shrink, radius -4 a tick, 88 to 4, while their centre slides to the player. |
| 175 | The last slide, radius 0: the stars are gone, the player shows and the map runs. |

`WorldMapRun.holdsThePlayer` is true throughout, and `WorldMapRun.tick` gives the intro the tick before anything else.

### The stars (`WorldMapStars`)

- **Eight stars on a circle.** Each has an angle of 0 to 31 (0 at the top, clockwise), starting at 20, 16, 12, 8, 4,
  0, 28 and 24. A star sits at `x = cx ± SINE[a % 16] * r >> 7` (minus for angles 16-31) and
  `y = cy ± SINE[(a + 8) % 16] * r >> 7` (minus for 24-31 and 0-7), where `SINE` is 0, 24, 48, 71, 90, 106, 118, 125,
  128, 125, ... (sin(k pi / 16) x 128) and `r` the radius; that is the original's 9-step shift-and-add multiply. The
  position is the star's top left corner; a star whose 16 pixels would leave the screen is not drawn (the original
  hides a star whose coordinate wraps).
- **Turning and twinkling.** Every drawn tick a counter adds 112 and, on passing 256, every angle goes up by 1 (about
  one step in 2.3 ticks); another adds 32 and swaps the picture every 8 ticks.
- **The slide.** The centre starts at (136, 92) and goes to the top left of the player's cell on the screen. Each axis
  splits its distance `d` into 23 moves of `d / 23`, the first `d % 23` of them a pixel longer, so it lands exactly.
  The original aims at `World_Map_X + Horz_Scroll`; this project uses the cell's screen position.
- **Drawn** by `WorldMapScreen`: 8 quads at z 0.35, under the frame (in the original the border sprites come first in
  sprite memory and cover the stars) and over the card.

### The card (`WorldMapIntroCard`)

- 128 x 64 at (64, 64) on the screen, `sprites/map/intro/card.png`: the box (`$A0-$A2`, `$E3-$E7`, inside `$FE`),
  "WORLD" and the times sign, from BG palette 0 (black, black, white, cyan (181, 235, 242)).
- Written in at runtime with the outlined font (`font/outlined/<glyph>.png`, 8 x 8, opaque): the world digit at (80,
  16), the name at (16, 40), at most 8 characters, the lives at (96, 40) as two cells (a blank tens below 10, capped
  at 99). The font holds only the letters of MARIO and LUIGI, the digits (the "0" is the letter O) and the blank; any
  other character is refused.
- The name is `PlayerIdentity.getName()`, the world `PlayerData.getWorld()` (the status bar's, set from the map's number
  on each build, section 13) and the lives `PlayerData.getLives()`, read when the map is built.
- The player's icon at (68, 32): `sprites/player/mario/map/icon/normal.png` (patterns `$2D` and `$2F`, also small,
  Super and Raccoon) or `tanooki.png` (`$79`, `$7B`, colour 1 `$17`). Frog and Hammer have their own in the original
  (`$89`, `$4B`); the project has no such map power-ups.
- A wiped strip is left transparent; `WorldMapScreen` redraws the card's texture when the count changes, at z 0.3.

## 12. Cleared panels by player (SMB3-110)

- **The original** (`MO_DoLevelClear`, prg011): on a quadrant-0 tile (the numbered panels) `Map_ClearLevelFXCnt` is
  set to 7 and `SND_MAPINVENTORYFLIP` plays; every fourth tick (`Counter_1 & 3`) the count goes up, and while it is 7
  to 9 two sprites (the right one mirrored, sprite palette 3) draw `Map_ClearLevelFXPatterns` `$B5`, `$A1`, `$B5`
  over the panel: a card face-on, edge-on, face-on. At 10 the tile becomes `Map_CompleteTile` (`TILE_MARIOCOMP_P` for
  Mario, `TILE_LUIGICOMP_P` for Luigi; patterns `Map_PanelCompletePats` `$88-$8B` and `$DC-$DF`). Other tiles poof
  (Toad Houses, spade panels) or crumble (fortresses): section 15.
- **This project.** `WorldMapRun.returnFromLevel` makes a `WorldMapPanelFlip` when a TILE-anchored Level on a
  numbered level tile is cleared by a known player. The sequence after the level (section 14) plays it after a
  14-tick wait: frame 0 on its ticks 1-4, frame 1 on 5-8, frame 0 on 9-12 (the original's first frame lasts 1 to 4
  ticks, by the frame counter's phase), `INVENTORY_FLIP` on its tick 1; it is over on its tick 13, ticks 15-27 of the
  sequence.
- `WorldMapPanelFlipSprite` (built by `WorldMapScene` while a flip is pending, a quarter of a layer step above the top
  layer) shows `sprites/map/level/flip/frame_0..1.png`, then the panel's `ClearedPanel` picture,
  `sprites/map/level/cleared/<initial>.png` (`m.png`, `l.png`: the first letter of the clearer's `PlayerIdentityType`
  name). Once the flip is over, every later build draws that picture into Paths and Levels instead of the number
  (`WorldMapRun.findClearedPanelOf`, `WorldMapPicture`).

## 13. The status bar on the map (SMB3-110)

- The P-meter is emptied each time the map is built (`PlayerData.resetPowerMeter`, with `PlayerPowerLost` if it was
  full, which stops the [P] sound): the level completion freezes the meter until the level ends (`kb/level-completion.md`,
  SMB3-49), and the map always shows it empty.
- The timer is cleared as before, and the HUD draws it as 000 on the map: `HeadsUpDisplay.isTimerAlwaysShown` is true
  in `WORLD_MAP`, so `HeadsUpDisplayRenderer` draws the (zero) time even though no clock runs.
- **The world** (SMB3-111): `buildWorldMap` sets `PlayerData.world` to `WorldMapRun.worldNumberOr(world)`, the map's
  number (`kb/world-map-editor.md`, section 6), so the intro card and the status bar show it; a map stored before it had
  one (number 0) leaves the world as it was. The world carries into the levels entered from the map.

## 14. After a level (SMB3-112)

Back on the map after a level, the map runs a sequence before it lets the player go (`WorldMapReturn`, made by
`WorldMapRun.returnFromLevel`, ticked by `WorldMapRun.tick` after the intro and before the patrol). It ticks only once
the fade-in is over, like the rest of the map's sequence.

### The original

`Map_Operation` (prg010, the `Map_DoOperation` jump table) is set to 6 on a clear (also a Toad House or a bonus game)
and to 2 on a death by the return code in prg030 (`PRG030_90C4`, `PRG030_9128`), which also stops the music
(`MUS1_STOPMUSIC`). From 6 it runs, one operation after another:

| Op | Routine | Length |
|---|---|---|
| 6 | `MO_Wait14Ticks` | 14 ticks (`Map_Intro_Tick` = 14, on to the next at 0) |
| 7 | `MO_DoLevelClear` (prg011) | The flip (section 12), the poof or the rubble; 1 tick when nothing plays |
| 8 | `MO_DoFortressFX` | A lock or bridge effect after a fortress; 1 tick when there is none |
| 9 | `MO_CheckForBonus` (prg011) | The White Toad House and Coin Ship checks; 1 tick |
| A | `MO_Wait14Ticks` | 14 ticks |
| B | `MO_HammerBroMarch` | The march; straight to C when `Map_NoLoseTurn` is set |
| C | `MO_Wait8Proceed` | 8 ticks, then the pads are cleared, `Map_MoveRepeat = $FF`, on to D |
| D | `MO_NormalMoveEnter` | Normal play |

A death goes from 2 (the skid back) to B (`MO_SkidToPrev` and its kin set `Map_Operation = $0B`), then C and D.

- **The badge.** `Map_DoPlayer_As_Marker` (prg010, after `PRG010_D088`) draws the player, for operations 6 to C (and
  $F), as a single 8x16 sprite of pattern `Map_Marker_MorL` (`$63` Mario, `$4F` Luigi, sprite palette 3) in the lower
  right player sprite (`Sprite_RAM+$90`: the player's Y, the player's X + 8), the three others hidden. So after a death
  the badge shows too, during the march and the wait (B and C).
- **Draw order.** The flip's sprites are at `Sprite_RAM+$60/$64`, before the badge, so the card covers it.
- **The music.** `Map_DoMap` queues the world's song (`World_BGM_Arrival`, or the Sky or music box song) only in
  operation D, when no song plays.
- **The brothers.** `MapObjects_UpdateDrawEnter` draws and animates the map objects from operation 1 on
  (`MapObj_DrawAndEnter`: frame on `Counter_1 & 8`, `& 4` marching). `Map_Object_March` sways only in D,
  `Map_Object_March_NonNormal` marches only in B, `Map_March_Count` counts only in D, and the display positions are
  copied from the grid when the map comes back (`PRG010_C481`): until B the brothers stand on their cells and animate.

### The stages (`WorldMapReturnStage`)

| Ticks after a clear | Stage | What happens |
|---|---|---|
| 1-14 | `WAIT_BEFORE_THE_CLEAR_EFFECT` | The badge over the cleared tile. |
| 15-27 | `CLEAR_EFFECT` | The flip (section 12); `INVENTORY_FLIP` on tick 15, the cleared panel on tick 27. A poof or rubble (section 15) takes ticks 15-39. 1 tick when nothing plays. |
| 28 | `LOCKS` | Nothing built: 1 tick. |
| 29 | `BONUSES` | Nothing built: 1 tick. |
| 30-43 | `WAIT_BEFORE_THE_MARCH` | 14 ticks. |
| 44- | `MARCH` | `marchAfterTheTurn` on its first tick when the turn is lost; lasts until the last brother lands (a leg is 32 ticks), 1 tick when nobody marches. |
| next 8 | `LAST_WAIT` | 8 ticks, march or not. |
| then | `OVER` | The patrol runs again (the sway), the player walks. |

With no march that is 52 ticks after a numbered panel, 64 after a poof or rubble, and 40 after any other cleared Level.
A death starts at `MARCH`: the march, then the 8 ticks. `WorldMapRun.holdsThePlayer` is true until `OVER`.

- **The brothers.** `returnFromLevel` puts every brother on his cell (`WorldMapPatrol.standOnTheCells`). Outside the
  march every stage calls `WorldMapPatrol.animateInPlace`: the patrol's tick count goes on, so the frames change every
  8 ticks, and nobody sways.
- **The badge** (`WorldMapRun.showsTheBadge`, `findBadge`): from the return to `OVER`, fade-in included (the original
  draws no sprite during its fade-in; showing the badge then keeps the player's place marked). After a clear that is
  the whole sequence; after a death it is the march and the last wait, as the original's operations B and C.
  `WorldMapBadge` names `sprites/map/badge/<initial>.png`, the clearer's initial, or the map player's after a death or
  when the clearer is not known. `WorldMapPlayer` draws it as an 8 x 16 quad on the right half of the cell, at the
  player's z, hides the player's sprite meanwhile, and hides the badge while the flip shows a card frame (the opaque
  card covers it in the original; `WorldMapClearEffect.coversTheBadge`), so it shows again over the cleared panel.
  A puff is drawn over it instead (section 15).
- **The music** (`WorldMapRun.holdsTheMusic`): after a clear `buildWorldMap` stops the music instead of playing the
  map's, and `tickTheMap` plays it on the first tick the sequence is over. After a death the music starts on the build,
  as before.

### Not built

The skid back after a death (in the original the player is drawn normally while skidding, operation 2, and the badge
only from the march on), lock and bridge effects, the bonuses, the music held back after a
death until operation D, 2P turns and the other player's marker. The badge's position (the right half of the cell)
comes from the code; check it against a capture.

## 15. The poof and the rubble (SMB3-111)

### The original

`MO_DoLevelClear` (prg011, operation 7 of section 14) picks the effect from the tile the player stands on:

- A quadrant-0 tile (`$00-$3F`, the numbered panels) flips (section 12), unless it is one of `Map_ForcePoofTiles`
  (`TILE_TOADHOUSE`, `TILE_SPADEBONUS`, `TILE_HANDTRAP`, `TILE_DANCINGFLOWER`, `TILE_ALTTOADHOUSE`).
- Any other enterable tile, and the forced ones, poof: on the first tick `Map_ClearLevelFXCnt` goes from 0 to 1 and
  `SND_LEVELPOOF` (Level 1 queue) plays, except for a fortress (`TILE_FORT`, `TILE_LARGEFORT`, `TILE_ALTFORT`), which
  is silent. Then the count goes up on every tick with `Counter_1 & 3 == 0`; at 7 the effect ends.
- While the count is 1 to 6, `Map_DrawClearLevelPoof` draws eight 8x16 sprites, sprite palette 3, over a 32 x 32
  square centred on the cell (top row 8 pixels above it, left column 8 pixels left of it): patterns
  `Map_ClearLevelFXPatterns[(count - 1) * 2]` (A) and `+1` (B), top row A, B, B mirrored, A mirrored, bottom row the
  same flipped vertically. Counts 1 and 2 are both `$45 $47`, then `$49 $31`, `$49 $35`, `$49 $39`, `$49 $41`.
- On the tick the count reaches 7 the tile becomes `Map_CompleteTile[quadrant * 2 + player]`:
  `TILE_MARIOCOMP_P/_O/_G/_R` or `TILE_LUIGICOMP_*` for quadrants 0-3, the clearer's initial (`Map_PanelCompletePats`
  `$88-$8B`, `$DC-$DF`) in the tile's own background palette (a map tile's palette is its quadrant). A fortress becomes
  `TILE_FORTRUBBLE` (`$60`, from `TILE_FORT`) or `TILE_ALTRUBBLE` (`$E3`, from `TILE_ALTFORT`) whoever cleared it,
  patterns `$68 $BB $69 $BD`, and `SND_LEVELCRUMBLE` (Level 2 queue) plays on that tick.
- Quadrants: `TILE_TOADHOUSE` `$50` is 1 (orange in World 1), `TILE_FORT` `$67` 1, `TILE_DANCINGFLOWER` `$BD` 2
  (green), `TILE_ALTTOADHOUSE` `$E0`, `TILE_HANDTRAP` `$E6`, `TILE_SPADEBONUS` `$E8` and `TILE_ALTFORT` `$EB` 3 (red).
- World 1's background palettes (`PalSet_Maps`, prg027): 1 `$0F $36 $27 $37`, 2 `$0F $21 $2A $37`, 3 `$0F $30 $16 $37`.
  Only the last entry changes much from world to world.
- Poofing a map object (an N-Spade or White Toad House the player stood on, `PRG011_AB61`) works the same way, with
  the object removed at 7; not built here.

### This project

- **Which effect** (`WorldMapRun.returnFromLevel`, `clearEffectOf`): for a TILE-anchored Level, a `MAP_LEVEL` tile
  flips (section 12), a `MAP_TOAD_HOUSE` or `MAP_SPADE_PANEL` tile poofs (`WorldMapPoof`, not crumbling), a
  `MAP_FORTRESS` tile crumbles (`WorldMapPoof`, crumbling). Castles and pipes play nothing (a castle ends the world in
  the original; a pipe is a way through, not a clear). The flip and the poof need a known clearer for the initial; the
  rubble plays without one. A spade panel cannot be entered yet (`kb/world-map-editor.md`, section 14), so only the Toad
  House and the fortress are reached in a run.
- **The timeline** (`WorldMapPoof`): frame 0 on ticks 1-8, frames 1, 2, 3, 4 on 9-12, 13-16, 17-20, 21-24 (the
  original's first step lasts 1 to 4 ticks by the frame counter's phase; four here, as the flip). It is over on tick 25.
  A poof asks for `TANOOKI` on tick 1 (the project's file of the original's poof); a crumbling one asks for
  `BREAKING_BLOCK` on tick 25 (the brick crumble) and nothing before. In the sequence after the level that is ticks
  15-39.
- **The picture** (`ClearedPanel(clearer, colour, rubble)`): `sprites/map/level/cleared/<colour>/<m|l|rubble>.png`; the
  numbered panel's stays `sprites/map/level/cleared/<m|l>.png` (`ClearedPanelColour.PANEL`). The project's tiles carry
  no palette, so `WorldMapRun.colourOf` reads the tile's pixels: each of `ORANGE`, `GREEN`, `RED` counts the opaque
  pixels within 40 (RGB distance) of its two own colours, palette entries 1 and 2 of World 1 (`$36 $27`, `$21 $2A`,
  `$30 $16`; `$37`, shared by all three, and black do not count), and the most wins, orange on a tie or when nothing
  matches. On the imported World 1 tiles: the Toad House (orange, peach) is orange, the fortresses (white, red) red.
  The pictures use World 1's colours whatever the world.
- **Drawn** by `WorldMapPoofSprite` (built by `WorldMapScene` like the flip's sprite): the puff,
  `sprites/map/level/poof/frame_0..4.png` (32 x 32), centred on the cell at `WorldMapScene.PUFF_Z`, two layer steps over
  the frame, so it covers the badge as the original's earlier sprites do (the badge shows through its gaps; the
  original's frame sprites would cover a puff at the window's edge, here the puff covers the frame there). The tile
  under it shows until the puff is gone; then the picture shows at the flip's z, and later builds draw it into Paths
  and Levels (`WorldMapRun.findClearedPanelOf`, `WorldMapPicture`), as for a flipped panel.
