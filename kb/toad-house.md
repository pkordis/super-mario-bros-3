# Toad House (SMB3-121)

A level scene with three chests and Toad. A press of the run key in front of a chest opens it. Everything halts, the
inventory flips open (`kb/inventory.md`), and the chest's item flies into its slot. The level then ends, cleared.
One stored scene is the Toad House scene, and every Toad House Level on every map runs it (section 7). Toad writes his
message on a green board as the scene starts (section 8).

---

## 1. What the original does [research]

- **Opening** (`ToadHouse_ChestPressB`, prg029): B, while `Level_Tile_Head` is one of the chest tiles
  `TILE7_CHEST_UL`-`LR` ($81-$84). The chest is picked by Player X: below $60, below $90, else the third. Only the
  upper tiles change, to `TILE7_CHEST_OPEN_UL`/`UR` ($86/$87, `TileChng_ToadBoxOpen`). The chests' X are
  `ToadHouse_Box_X` $40, $70, $A0, in a 27-row scene (`TOADL`, chests on rows 24-25 at columns 4, 7 and 10).
- **The award** (`ToadHouse_GiveItem`, prg000, and `ObjNorm_ToadHouseItem`, prg002):
  - The item starts at Y $90 with Y velocity -$30, and its X velocity is `Inventory_DestX[slot] / 4 - boxX / 4`.
    `Objects_Timer` is $FF.
  - The inventory opens on the row of the slot (`InventoryRow_BaseIndex`).
  - The item moves only once the panel is fully open (`InvFlip_Counter = 4`). Each frame it applies X, then Y, then
    adds 2 to its Y velocity, and stops at Y 200. There it is written into `Inventory_Items` and the items are
    redrawn. It then blinks while `Counter_1 & %0011000`.
  - Player input is cleared every frame. When the timer runs out, `Map_ReturnStatus = 0` and `Level_ExitToMap`
    clear the house.
- **What a chest gives:** `THouse_Treasure` comes from the level header in place of the object pointer (prg030:1351):
  - 1-5 give one item: Warp Whistle, P-Wing, Frog, Tanooki, Hammer (`ToadHouse_Item2Inventory`).
  - 6 is a draw among Frog, Tanooki and Hammer.
  - 7 is a draw among Mushroom, Flower and Leaf.
  - The draw reads `ToadHouse_RandomItem[RandomN & 15]` = `0,1,2,0,1,2,...,0`, so the first item has 6 chances in 16.
- **Toad** (`ObjInit_Toad`, `ObjNorm_Toad`, prg002):
  - He is 16 x 32 (`Object_Draw16x32Sprite`) and faces the player every frame (`Object_CalcCoarseXDiff` -> flip bits).
  - His init stops the timer (`Level_TimerEn`) and halts the player for his message.
  - His sprite is patterns $B9 $BB / $BD $BF in chr005 (`OPTS_SETPT5 | $05`), sprite palette 2.

## 2. The chests

- **Tiles:** `TileType.TOAD_HOUSE_CHEST` (Interactive Objects, not colliding) marks every chest tile. A chest is two by
  two chest tiles. `ToadHouseChestFinder` takes a chest tile with an even run of chest tiles to its left and above as
  a chest's upper-left cell, so chests may stand side by side. Chests are numbered from the left, then from the top.
- **Opening** (`ToadHouseVisit.tick`, every level frame, halted or not): a fresh press of the run key while gameplay
  runs. The test point is the player's (X + 8, Y + 24), which is inside the chest when the player stands in front of
  it, big or small. Only one chest opens per visit. From then on `isHaltingGameplay` holds the game
  (`GameEngine.isGameplayHalted`), so the players, objects, camera and timer freeze.
- **The open lid:** `sprites/object/chest/opened_top.png` (32 x 16) is drawn over the chest's upper row at
  `Z_DEPTH_PLATFORM`. Its background is meant to be transparent: on opening, `ToadHouseVisit` clears the
  closed chest's upper row from the baked Interactive Objects texture (`BakedLayerEraser`), so the lid's transparent pixels show the layers
  behind it. A restart bakes the layer again, closed. It was exported by `dev-toolbox/level/export_toad_house_chest.py`, which renders `TOADL` with
  the game's own loader after setting the first chest's upper tiles to $86/$87.

## 3. What a chest gives

- **`ToadHouseType`** has the original's seven houses: `WARP_WHISTLE_HOUSE`, `POWER_WING_HOUSE`, `FROG_SUIT_HOUSE`,
  `TANOOKI_SUIT_HOUSE`, `HAMMER_SUIT_HOUSE`, `SUIT_DRAW` and `POWER_UP_DRAW`. `draw(roll, onboarded)` builds the 16
  entries as `items[entry % size]`, keeps the onboarded ones, and picks `(roll & 15) % kept`. A house whose items
  are all onboarded draws exactly as the original does. A house with some onboarded draws among those only, and one
  with none gives nothing (`isAvailable` is false).
- **`ToadHouseTreasure`** (`mode`, `chestItems`, `type`), on the Level: `BY_CHEST` gives chest `n`'s own item, if it
  is onboarded. A chest past the third counts as the third. `BY_TYPE` draws by the type. With nothing stored, the
  house gives `STANDARD`, the power-up draw. A scene run from the editor, not from a map, gets that too.
- **The Level window** for a `MAP_TOAD_HOUSE` tile (`kb/world-map-editor.md`, section 14) sets it. It opens on a
  double click, as for every Level, and at once when a Toad House tile is painted on a cell that had another tile
  (`WorldMapPaintingCapabilities.paintAt`).

## 4. The award

The award is an `InventoryAward` (`kb/inventory.md`, "Awards"), the same as a grant on the map.

- **`ToadHouse.open`:** draws the item (`ToadHouseLevelScene`'s `Random`), takes `inventory.nextSlot()` as its slot,
  makes the `InventoryAward` (none when nothing can be given) and opens the panel on that slot's bank.
  `INVENTORY_FLIP` plays. `ToadHouseVisit` hands the award to the engine (`GameEngine.inventoryAward`), which the
  flight's overlay draws from.
- **`ToadHouse.tick`:** counts the visit's frames and ticks the award with `ToadHouseVisit.plan`. When the item lands
  it goes into the inventory, over the last item when the inventory is full, and the slot flashes: in full colour,
  then as its silhouette (`kb/inventory.md`, section 7).
- **The flight** (`kb/inventory.md`, "Awards") starts at the chest's top, centred on the chest
  (`InventoryItemFlightPlanner.toColumn`).
- **The end:** `VISIT_END_FRAMES` (255) frames after the chest opened, `ToadHouseVisit` publishes `LevelCompletedEvent`
  with the player's identity once. The world map session then returns to the map with the house cleared, and the
  house poofs (`kb/world-map-runtime.md`, section 15). The award is in the inventory by then: the flip and the
  flight take 78 frames.

## 5. Toad

- **`VirtualObjectType.TOAD_SPAWN_POINT`** (pink, 2 x 1, category `SPAWN_POINT`) is placed like Mario's spawn point
  (`kb/editor.md`, section 6) and stored as `LevelScene.toadSpawnPoint`, his upper cell.
- **`ToadNpc`** (built by `ToadHouseLevelScene.setUp` when the scene has the spawn point):
  - His sprite is `sprites/npc/toad/standing.png`, 16 x 32 and facing left. It was extracted with
    `extract_chr_sprite.py --bank 5 --first-pattern 80 --layout "B9 BB / BD BF" --colours 0F 36 16`, the toad
    house's first object palette row, palette 2.
  - It is mirrored while the player's X is greater than his.
  - He has no collision box, and nothing touches him.
  - When the cell under his feet (at his centre column) is not ground (`isGroundSolidTile`), he falls with the
    objects' gravity, 3/16 px a frame, up to 4 px a frame. He lands on the top of the next ground cell below.
  - He ticks only while gameplay runs, so he freezes during the award, as the original's
    `OA3_HALT_JUSTDRAWTALL` does.

## 6. Time

A Toad House Level has time 0, no limit (`kb/settings.md`, "Level time"), so the status bar shows 000. The original
stops the timer the same way in `ObjInit_Toad`.

## 7. The Toad House scene

- **`LevelSceneType`** (`DEFAULT`, `TOAD_HOUSE`) is stored on `LevelSceneRecord.type` and carried by `LevelScene.type`.
  A scene stored before the field existed reads as `DEFAULT` (`LevelSceneRecordNormalizer`, `LevelSceneConverter`).
- **At most one** scene is `TOAD_HOUSE`. **Level > Scene > Set Toad House...** (`SetToadHouseMenuItem`, always enabled)
  opens the modal `SetToadHouseWindow`. It names the current Toad House and lists every stored scene that is not it
  (`LevelSceneService.findDefaultTitlesById`), by title. **Set** (enabled once a scene is selected) calls
  `LevelSceneService.setToadHouse` and closes the window: the selected scene's record becomes `TOAD_HOUSE`, and any
  scene that was `TOAD_HOUSE` becomes `DEFAULT`. Neither scene's `updatedAt` changes. Cancel changes nothing. The Toad
  House cannot be unset, only replaced.
- **Saving a scene keeps its stored type** (`LevelSceneService.save`), so a tab can never write `TOAD_HOUSE` back over
  a scene that was replaced, and only Set Toad House changes the type. `LevelSceneRepository.findIdsByType` finds the
  Toad House (`findToadHouseId`, `findToadHouse`).
- **The Level window** for a `MAP_TOAD_HOUSE` tile shows the Toad House scene's title, read-only, in place of the scene
  dropdown, and saves its id as the Level's `levelSceneId`. With no Toad House set, it refuses to save and says to use
  Level > Scene > Set Toad House...
- **On the map** a Level on a `MAP_TOAD_HOUSE` tile (`WorldMapRun.isToadHouse`) always enters the current Toad House
  scene (`WorldMapTesterSession.onLevelEntryRequested`), whatever id the Level stored. So Levels saved before the Toad
  House changed still run the right scene. With no Toad House set, entering does nothing.
- **Run Level** gives the scene the type it has stored (`LevelSceneService.findTypeOf`), so testing the Toad House
  scene from the editor shows the message too.

## 8. Toad's message

### What the original does [research]

- **Init** (`ObjInit_Toad`, prg002): `Player_HaltTick = $FF` (the player is not updated for 255 frames, only drawn;
  objects keep running), `ToadTalk_CPos = 0`, VRAM address `$28C8`.
- **One frame of play first** (SMB3-123): the scene's fade-in (`Palette_FadeIn`, prg030 before the level loop) runs no
  gameplay. Each level frame then runs `Player_DoGameplay` before `Objects_HandleScrollAndUpdate` (prg030, after
  `PRG030_8EE7`), and Toad is spawned and initialised inside the latter. So the player gets one frame with the pad
  before the halt: an arrow held as the scene opens starts a walk (the walking frame, a first bit of speed). With
  `Player_HaltTick` set, `Player_Update` skips the player's physics and animation altogether (prg008, `PRG008_A3FA`),
  so that walking frame stays on screen, frozen, with its speed kept for when the halt ends.
- **No sprites during the fade-in** (every level, `kb/screen-fades.md`, "Sprites during a level's fade-in"): the
  house fades in empty, and Mario and Toad appear together on the loop's first frame, Mario already in the pose that
  frame gave him, as the board starts.
- **Which walking frame:** the level start clears `Player_WalkFrame` ($75-$F4 are cleared, prg030 after `PRG030_8964`),
  but not `Player_WalkAnimTicks` ($0552, unused on the map, so left from the last level). On that one frame
  `Player_CommonGroundAnims` (prg008) draws `Player_WalkFramesByPUp` from walk frame 0: `$0C` for Super Mario
  (`walking_1.png`), `$3E` for small Mario (his standing picture). Only when the leftover ticks are one short of
  `Player_WalkAnimTickMax` does it step to frame 1 instead; the port does not reproduce that.
- **The box** (`Toad_DrawDiagBox`): one row of 17 patterns per frame, for 8 frames: `TDiagBox_R1` (top border),
  `TDiagBox_R2` six times (side borders around `$FE` blanks), `TDiagBox_R3` (bottom border). It is written into the
  lower nametable, which holds the scene's rows 15-26, at tile column 8, row 6. On a 27-row scene scrolled to its
  bottom that is screen x 64, y 48 (scene cells 4-12, rows 18-21). The box is background, so every sprite covers it.
  Its colours are the palette of the tiles it overwrites: black `$0F` border and letters on green `$3A` (`#B3F3CC`).
- **The text** (`Toad_DoToadText`): when the box is done, `Objects_Timer = $10`, and the text starts at `$28E9`
  (column 9, row 7). Each time the timer runs out one character is written and the timer is set to 4, so a letter
  every 4 frames. Every cell is written, spaces included: 6 rows of 15 (a line break after column 23), 90 in all,
  then the state goes idle and the message stays. `SND_LEVELBLIP` plays for a non-space character whose VRAM address
  is odd, that is the columns 9, 11, ..., 23 (every other letter, from the first column).
- **Messages** (`ToadMsg_Low/High`, by `Objects_Var5`): 0 Warp Whistle ("One toot on / this whistle / will send you /
  to a far away / land!"), 1 standard ("Pick a box. / Its contents / will help you / on your way."), 2 Anchor/P-Wing
  ("Hello! You / found my shop / of strange and / wonderful / things!"). Var5 is 1 unless Toad is high up
  (`Objects_YHi = 0`, then 0) or the house was entered through a map override (then 2).

### The port

- **`ToadMessage`** counts frames: board row `n` shows on frame `n` (1-8); the first letter comes after a 16-frame
  pause (frame 24), then one every `LETTER_FRAMES` (4). `tick()` returns `FONT_BEEP` (`font_beep.ogg`) for a letter
  in an even column of its row (0, 2, ..., 14) that is not a space. `isHoldingThePlayer` is true for the first 255
  frames. Only the standard message (`ToadMessage.STANDARD`) is used.
- **`ToadMessageBoard`** draws it as one 136 x 64 quad at `Z_DEPTH_TOAD_MESSAGE_BOARD` (0.055: in front of every tile
  layer, behind every sprite), 4 cells from the scene's left and its bottom 5 cells above the scene's bottom, so a
  27-row scene puts it exactly where the original does. Rows not shown yet are transparent. The texture is repainted
  only when a row or a letter is added (`update`, every render frame). As each board row appears, every tile layer is
  cleared under it (`BakedLayerEraser`), since the board replaces those tiles; its transparent pixels (the border,
  palette index 0) then show the backdrop, black, as in the original. The letters are written over the board's green
  with `DialogFont` (`game.text`), in black.
- **Assets:** `sprites/npc/toad/message_board.png` (the empty box, palette index 0 transparent, `kb/sprites_extraction.md`,
  "Extraction rules and pitfalls", rule 12) and `font/dialog/<glyph>.png` (8 x 8, one per `DialogFontGlyph`: `lower_a`,
  `upper_p`, `period`, `space`, ...), both exported by `dev-toolbox/level/export_toad_house_message.py` from the game's
  own data. The font is meant for use anywhere: opaque black ink on transparent paper (the blank pattern's colour), so
  `DialogFont.write` puts it over any picture, in black or in the colour given, and leaves the paper's pixels alone.
- **`ToadHouseLevelScene`** builds both in `setUp` (section 10). Its `tick` moves the message on every
  level frame, halted gameplay or not, unless a blocking fade halts the scene, so the message waits for the fade-in.
  While the message holds the player, `PlayerInputHandler.holdPlayerInput(true)`: every key reads as released and a
  press made meanwhile is used up, so no chest can be opened. The player is also frozen (`LevelScenePlayer.frozen`):
  `updateFrame` returns at once, so it is only drawn, in the pose, place and speed it had. The engine ticks the players
  before the scene, so the first frame after the fade-in still reads the keys and moves the player once, then the
  message's first tick freezes it: an arrow held as the scene opens leaves the walking frame on screen until the hold
  ends. That walk shows its first picture (`walking_1.png` for Super Mario; for small Mario it is his standing
  picture): the scene's `onPlayerSpawned` (a `LevelSceneContext` hook the engine calls after every spawn) calls
  `LevelScenePlayer.startWalkCycle`, which puts the animator's walk on its first picture. Otherwise a walk from standing
  starts on the standing picture, since the spawn's first draw stands the player still. Standing on that frame undoes
  it. Like every level, the house fades in with its sprites hidden (`kb/screen-fades.md`, "Sprites during a level's
  fade-in"): the player and Toad first show on the render after that free frame, the player already in its pose, as
  the board starts. The board and the open lid are background. A restart (R) starts the message over.

## 9. Tests

`ToadHouseTest` (opening, one chest only, the award's flight, landing, flash and the end), `ToadHouseChestFinderTest`,
`InventoryItemFlightTest`, `ToadHouseTypeTest`, `ToadHouseTreasureTest`, `ToadNpcTest`, `LevelWindowTest`,
`WorldMapEditorTabLevelTest.paintingAToadHouseOpensItsWindow`, `SpawnPointAndRenderingStarterPlacementTest` for
Toad's spawn point, `ToadMessageTest`, `ToadMessageBoardTest`, `PlayerInputHandlerHoldTest`,
`LevelSceneServiceToadHouseTest`, `SetToadHouseWindowTest`, `ToadHouseLevelSceneHoldTest`, `PlayerFrozenTest`, `PlayerWalkCycleStartTest`, `LevelWindowTest.aToadHouseRunsTheToadHouseScene` and
`WorldMapTesterSessionTest.aToadHouseEntersTheToadHouseScene` and `GameEngineLevelSceneContextTest`.

## 10. Where it runs

Everything in this article that happens inside the scene belongs to **`ToadHouseLevelScene`** (`game.level.toadhouse`),
the `LevelSceneContext` (`game.engine.level`) of a scene whose type is `TOAD_HOUSE`. `GameEngine.buildLevel` asks
`createLevelSceneContext` for the context once the scene's grids are built: `ToadHouseLevelScene` for a Toad House
scene, `DefaultLevelScene` (which adds nothing) for any other. It tears the previous context down first, and
`buildWorldMap` tears it down too. The context's hooks:

- `setUp`: the visit (only when the scene has chests), Toad (only with a Toad spawn point) and the message board.
- `tick`, every level frame, halted or not: the visit, then the message unless a blocking fade halts the scene.
- `tickGameplay`, on the frames gameplay runs: Toad.
- `update`, every rendered frame once the camera is placed: Toad's sprite and the board's texture.
- `isHaltingGameplay`: the visit's halt, read by `GameEngine.isGameplayHalted`.
- `tearDown`: detaches the chest lid, Toad and the board.

So chests and Toad work only in the Toad House scene: a `DEFAULT` scene still draws its chest tiles, but none opens,
and no Toad appears at a Toad spawn point. `InventoryItemFlightOverlayState` finds the award on the engine
(`GameEngine.inventoryAward`), where `ToadHouseVisit` puts it. The inventory panel stays on the engine, since the map
shows it too.