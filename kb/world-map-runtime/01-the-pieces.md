<!-- World map runtime -->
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
