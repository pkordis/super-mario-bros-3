# Spade game (SMB3-126)

The bonus game a spade panel on a world map plays: an instruction room, then a roulette of three bands of pictures
stopped one by one. Lining up a whole mushroom, flower or star pays 2, 3 or 5 lives. Win or lose, the panel is cleared.
Only the World Map Tester runs it.

---

## 1. What the original does [research]

### Entering

- A spade panel (`TILE_SPADEBONUS`) loads tileset 15, the bonus room, with `Bonus_GameType = BONUS_SPADE` and the
  Toad host (`PRG012_B384`, prg012). `Map_Entered` is set, `Map_Previous` is not, so a death never skids back to a
  spade panel (`kb/world-map-runtime.md`, "The skid back after a death").
- The usual entry: the map music stops, `SND_MAPENTERLEVEL` plays, the border closes, the room fades in.

### The instruction room

prg030 `PRG030_8CDE` (the set-up), prg022 `BonusGame_Do`, `Bonus_Init`, `Bonus_DoHostText`, `Bonus_WaitA0`.

- **Music:** `MUS2A_BONUSGAME` is queued as the room starts; the loop starts it once the entry sound has ended. It
  carries on through the roulette, and the way back to the map stops it (`PRG030_89D1`, `MUS1_STOPMUSIC`).
- **The room** is background tiles: border, brick floor, table, and the player as background tiles too
  (`LoadLevel_BonusPlayer`): `Player_BonusTiles_Small` for small, `_Raccoon` for raccoon, `_Big` for every other
  power-up, fire and tanooki included.
- **Toad** (`HostToad_DrawSprites`): eleven still 8x16 sprites, palette 0, patterns `$95` down by 2.
- **The box** (`Bonus_InstBoxTop` to `Bot`): name-table `$28A4`, 26 x 5 tiles, queued one row per frame over the
  first five frames (`Bonus_Init`, `Graphics_Queue` 8 to 12).
- **The text** (`BonusGame_Spade_Text`): "Line up the pictures and" / "get a prize!" / "You only get one try."
  from `$28C5`, one tile in from the box's corner; a line break goes back to column 5. `BonusText_CharPause` starts at
  4 and counts down only once the box is done, so the first letter comes on frame 9, then one every 4 frames. A line
  break (`$00`) is handled in the same frame as the letter after it. `SND_LEVELBLIP` is queued whenever the text
  position `BonusText_CPos` is odd as it is read: the position counts the line breaks and the terminator (`$FF`), so
  the blips are not simply every other letter. The terminator takes a frame of its own (frame 237).
- **The wait:** `Bonus_WaitA0`, 160 frames after the terminator (frame 397), then `Level_ExitToMap`.
- **The skip:** in `BonusGame_Do`, a new press of A or B while `Bonus_GameState >= 7` (from frame 6) ends the room at
  once, and starts the bonus music if none plays yet.
- **Leaving:** `Palette_FadeOut`, then tileset 16 (the roulette) is loaded and faded in (`PRG030_8D95`).

### The roulette

prg022 `Roulette_*`, prg031 `IntIRQ_SpadeGame`, prg030 `PRG030_89D1`.

- **The strip:** both name tables, 512 pixels, hold four 128-pixel slots, read as `((PosHi:Pos) >> 7) & 3`: 0
  mushroom, 1 flower, 2 mushroom, 3 star (`Roulette_ShapeLock`). Each picture is 12 x 14 tiles (`Roulette_Shapes`) on
  pink.
- **The bands:** the raster interrupt splits the screen at line 32 and then every 53 lines (`Roulette_RasterDiv =
  $34`), and each band is scrolled by its own `Roulette_Pos` / `PosHi` (bit 0 of `PosHi` picks the name table). The
  status bar follows the third band.
- **Speeds** (4.4 fixed point, `Roulette_Init`): band 1 `$70` (+7 px a frame), band 2 `$90` (-7), band 3 `$7F`
  (+7.9375). Positions move by speed, fraction carried (`Roulette_MoveRow`).
- **Stopping** (`Roulette_Run`): a new press of A or B starts the stop of the first band still spinning, but band 2
  only once band 1 is at least slowing (stop state 2), and band 3 only once band 2 is. An accepted press queues
  `SND_MAPPATHMOVE`. The band then spins on for a random count: `RandomN & $0F | $20` (32-47), `& $1F | $20` (32-63),
  `& $3F | $40` (64-127). Every band's count goes down by one each frame before its state runs; the bands run 3, 2, 1.
- **The states** (`RouletteRow_DoStopState`):
  1. Waiting: moves until the count is 0.
  2. Slowing: while `speed + $3F >= $7F` (unsigned), 2/16 is taken off the speed's size each frame; then on to 3.
  3. Catching: moves until `Pos & $7C == 0`, the first 4 pixels of a slot; then `SND_PLAYERSWIM`, count 18, `Pos`
     snapped to `(Pos + $20) & $80` (the nearest slot, fraction kept), on to 4, and it moves once more.
  4. Bouncing: while the count runs, speed +16 (1 px) when `count & 4`, else -16. At 0 it snaps again and records the
     slot. Band 3 then decides; the others go to 5, which does nothing.
- **The ringing:** `RouletteRow_Move` queues `SND_PLAYERPOWER` whenever band 3 moves, which is in every state up to
  the bounce: it rings until band 3 has decided.
- **The decision:** bands 2 and 3 must match band 1 by `Roulette_MatchSets`, where the two mushroom slots count as
  the same picture. A match pays `Roulette_MatchReward` (mushroom 2, flower 3, star 5). A miss queues `SND_MAPDENY`,
  sets band 3's count to 80, and when it reaches 0 the fade-out starts (`RouletteRow_EndTurn`; `Roulette_Turns`,
  extra spins, is always 0).
- **The prize** (`Roulette_GiveReward`): the "n UP" is three 8x16 sprites (the digit at X 112, U at 124, P at 132,
  sprite palette 3) that rise from Y 240 by 4 a frame and stop once below 96 (at 92). Then the count is set to 80,
  and on each frame after it counts down: when the 1-up sound no longer plays and lives are left, a life is given,
  `SND_LEVEL1UP` queued and the count set to 160. When the count reaches 0, 160 frames after the last life, the
  fade-out starts.
- **The fade-out** (`Roulette_DoFadeOut`): 16 taken off every colour each 4 frames. The roulette then goes straight
  back to the map (`Roulette_ExitToMap`, `FadeOut_Cancel`).

### Back on the map

`Map_Operation = 6` as for any clear, won or lost. `TILE_SPADEBONUS` is a forced poof (`Map_ForcePoofTiles`): it
poofs into the clearer's letter in its own red (`kb/world-map-runtime.md`, "The poof and the rubble"). The turn is
kept: the brothers do not march.

---

## 2. The map: a spade panel is a Level of its own

- `WorldMapRun` adds a Level to its list for every `MAP_SPADE_PANEL` cell of Paths and Levels with none stored:
  TILE anchor, number 0, time 0, no scene (`withSpadeGames`). It is never stored and the editor offers no Level window
  on a spade panel.
- `isSpadeGame(level)`: a TILE Level on a spade panel. `findLevelAt` takes it without a scene, so A enters it, C
  clears it, and it never blocks the way (`blocksPassage`): the player may walk past it unplayed. After a clear it poofs into the clearer's red initial, keeps the turn
  and is never where a death skids back to, all as already built for spade panels.

## 3. The round trip

`WorldMapTesterSession`:

- **In:** `onLevelEntryRequested` on a spade Level stops the music, plays `LEVEL_START`, closes the border, takes the
  map and the map player down, then `GameEngine.buildSpadeGame(mode)` and a `STANDARD` fade-in.
- **Out:** `SpadeGameEndedEvent` fades out (`STANDARD`) and comes back to the map as after a clear by the map's player
  (`PlayerData.identity`), with the power-up they came in with.
- R does nothing in the spade game (`requestLevelSceneRestart`).

`GameEngine.buildSpadeGame` sets `GameContext.BONUS_GAME`, takes down what `buildWorldMap` takes down, retires the
player (its input listener detached, `allPlayers` empty) and builds a `SpadeGameContext`. The HUD stays, with the
timer shown as on the map (`HeadsUpDisplay.isTimerAlwaysShown`), and syncs the lives with no player.
`buildWorldMap` and `buildLevel` tear the spade game down. `PlayerFactory` refuses to spawn a player in it.

## 4. The game

`SpadeGameContext` (`game.engine.bonus`) holds its own `PlayerInputHandler`: a new press of the jump (X) or the run
(Z) key is the original's A or B. Presses are used up every tick, even while a fade halts the game, so a press during
a fade is lost as in the original. It ticks only while no fade halts it.

- **`SpadeGameRoom`**: the box opens a row a tick (`getBoxRowsShown`), the first letter on tick 9 and one every 4
  ticks after, the end one step after the last letter (tick 237), over on tick 397, or on a press from tick 6.
  `tick` returns `FONT_BEEP` for the steps that pass an odd place, line breaks and the end counted as places.
- The room's end fades out (`STANDARD`); the fade's end shows the roulette and fades it in.
- **`SpadeGameRoulette`** with three **`RouletteBand`s**: positions and speeds in sixteenths of a pixel, the strip 512
  pixels round, states `SPINNING`, `WAITING`, `SLOWING`, `LOCKING`, `BOUNCING`, `DONE` (`RouletteBandState`, ordered
  by its `order`). The stop delays use the `RandomGenerator` the roulette is given. A press accepted plays
  `MOVE_CURSOR`, a catch `ENEMY_STOMP` (the project's file of the original's swim and stomp sound), a miss `WRONG`.
  `isRinging` (band 3 not done, no prize) loops `POWER_ON` (`SoundPlayer.loop`).
- **`SpadeGamePrize`**: the rise to 92, the first life 1 tick after the 80-tick wait begins, the next ones
  `ONE_UP_SOUND_TICKS` (48, as `LivesBonus`) apart, `PlayerData.addLives(1)` and `ONE_UP` each, over 160 ticks after
  the last.
- When the roulette is over, the context publishes `SpadeGameEndedEvent` once and the session fades back.
- The music: `N_SPADE` (the project's file of the bonus game music) when the room is built; the map's build after the
  game stops it, as after every clear.

## 5. Drawing

`SpadeGameScreen` (`game.bonus.spade`, a prototype bean built with `getBean` and drawn in its `@PostConstruct`) follows the camera, which the context holds on a 16 x 12 cell screen:

- **The pictures** are injected `ImageResource`s: the rooms as `SpadeGameRoomImageResource` and the prize digits as `SpadeGamePrizeImageResource`, the rest one `@Value` each.
- **The room:** `sprites/bonus/spade/room/room_<small|big|raccoon>[_luigi].png` (by `roomPictureOf`; Luigi's room has his own colours), Toad
  (`room/toad.png`), and the box (`room/instruction_box.png`), repainted when a row or a letter is added: the rows
  shown so far, and the letters written with `DialogFont` one tile in from the box's corner, 8 pixels apart.
- **The roulette:** three quads, one per band, all on `roulette/strip.png` with the texture wrapping across: each
  shows 256 of the strip's 512 columns from its band's pixel, and its own rows of the strip. `roulette/frame.png`
  covers them. The prize's digit and "UP" are the card lives bonus's pictures
  (`sprites/object/card/lives_bonus/digit_N.png`, `up.png`), drawn one line below the prize's Y as sprites are.
- The pictures and the screen positions are in `kb/sprites_extraction.md`, "The spade game".

## 6. Tests

`SpadeGameRoomTest`, `RouletteBandTest`, `SpadeGameRouletteTest`, `SpadeGamePrizeTest`,
`WorldMapRunTest.aSpadePanelNeedsNoLevel`, `WorldMapTesterSessionTest.aSpadePanelPlaysTheSpadeGame`.

## 7. Not built

The N-Spade card game, the other bonus hosts, the "n UP" showing over the status bar as it
rises (the play area's viewport clips it).
