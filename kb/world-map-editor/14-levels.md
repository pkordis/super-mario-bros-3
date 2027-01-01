<!-- World map editor -->
## 14. Levels (SMB3-106)
A **Level** links a place on a world map to the stored level scene it starts (its entry point). It sits on one of:

- the cell of a level tile on Paths and Levels: `MAP_LEVEL`, `MAP_CASTLE`, `MAP_FORTRESS`, `MAP_TOAD_HOUSE` or
  `MAP_PIPE` (`TileType.isLevelTile`). The spade panel takes no Level: a run makes one of its own for every spade
  panel, which plays the spade game (`kb/spade-game.md`).
- the cell of any NPC on Active Map Objects. Which NPCs get a Level is up to the author.

A Level on a `MAP_LEVEL` tile (`TileType.isNumberedLevelTile`) has a number from 1 to 99, unique on its map; every
other Level has 0, shown read-only and never drawn. A level tile or NPC without a Level is allowed: the map saves and
runs, and entering it on the map does nothing (`kb/world-map-runtime.md`).

- **Model and storage.** `game.map.Level` (id, world map id, `LevelAnchor` `TILE` or `NPC`, cell, number, level scene
  id, type, description, and for a Hammer Bro variant the brothers' Level ids, section 19), `LevelRecord` in the `levels` collection, `LevelRepository` (Mongo and Nitrite), `LevelConverter` and
  `LevelService` (`findByWorldMapId`, `findByWorldMapIdAndType`, `save`, `delete`, `replaceAll`,
  `deleteByWorldMapId`). `game.map.LevelSpot` is a place that can hold a Level (anchor, cell, numbered).
- **Type** (SMB3-131). `Level.type` / `LevelRecord.type` is a `LevelType` (`DEFAULT`, `FORTRESS`, `TOAD_HOUSE`), the
  enum the level scenes use too (it was `LevelSceneType`). The Level window sets it on Save from the chosen scene's
  type (`LevelSceneService.findTypeOf`); a Toad House is always `TOAD_HOUSE`. A record without one reads as
  `DEFAULT`. The type, not the tile, makes a Level a fortress: the lock window lists by it, and the run draws the
  fortress sprites, crumbles the rubble and opens the lock by it (`WorldMapRun.isFortress`). Changing a scene's type
  later does not update the Levels that start it; open and save each Level again.
- **When it is written.** Confirming the Level window stores the Level at once, and every deletion below deletes it
  at once; neither waits for Save Map. A map needs an id first, so the window refuses a map that was never saved.
  Moves (an NPC nudged with the arrow keys, Set Size) change the Levels in the tab only; Save Map stores the tab's
  Levels where they now stand (`replaceAll`), so the stored Levels always match the stored map. Opening a map loads
  its Levels and the scene titles (`WorldMapTabs.open`).
- **The Level window** (`ui.editor.map.level.LevelWindow`): a double click on a level tile with Paths and Levels
  active, or on an NPC with Active Map Objects active (`WorldMapEditorTab.findLevelSpotAt`, `openLevelAt`). It shows
  what the Level sits on, a dropdown of stored scenes by title (required), and the number: a 1 to 99 spinner starting
  at the lowest free number for a `MAP_LEVEL` tile, a read-only 0 otherwise. Save checks the rules
  (`findLevelProblem`); Delete Level asks first. The first click of the double click acts as a single click, so with
  a different tile armed it paints and asks about the Level first. A `MAP_TOAD_HOUSE` Level has no scene dropdown: it
  runs the one Toad House scene (`kb/toad-house.md`, "The Toad House scene").
- **Erasing.** A right click or right drag on a level tile with a Level, painting another tile over it, or removing an
  NPC with a Level asks: "This will also delete Level N: scene title from the database." OK deletes the Level and
  removes the tile or NPC; Cancel keeps both, and that cell is not asked about again until the next press
  (`WorldMapEditorTab.beginGesture`). Painting the same tile again asks nothing. `WorldMapLevelEditing` holds the
  confirmation and the database calls.
- **Clear Map** warns that the map's Levels go too, then deletes them with the tiles. **Deleting a map** (Browse
  Maps) deletes its Levels (`WorldMapService.delete`). **Deleting a level scene** leaves its Levels, which then show a
  missing scene.
- **Set Size** moves the Levels with their cells, and the shrink refusal lists them under "Levels".
- **Map > Levels...** (`WorldMapLevelsWindow`, `WorldMapLevelsTableModel`): the active map's Levels, top to bottom,
  with the cell, what they sit on, the number, the scene, the description and a problem ("Missing scene", "No level
  tile on its cell", "No NPC on its cell", and "No brother" for a Hammer Bro variant left without one); Open Scene opens the scene in a level scene tab, Delete asks first.
- **Status bar**: hovering a cell names its Levels, the tile's first ("Level 3: World 1-3", "Level: Airship").

### Description (SMB3-142)

Every Level may have a description (`Level.description`, `LevelRecord.description`; none in a record stored
before): free text saying what the Level is about, set in the Level window's Description field (blank stores none)
and in the variant window (section 19). Map > Levels shows it in its Description column, and the variant window's
lists of brothers show it after the brother and his cell.

### Time and Toad Houses (SMB3-121)

- **Time.** Every Level has a time (`Level.time`, `LevelRecord.time`), set with the window's Time spinner, 0 to 999,
  300 for a new Level; a record stored before reads as 300 (`LevelConverter`). 0 is no limit. The unit and the run
  are in `kb/settings.md`, "Level time".
- **A Toad House** (`LevelSpot.toadHouse`, a `MAP_TOAD_HOUSE` tile) shows a read-only time of 0 and stores 0. Its
  window also has *Chests*, an enum dropdown (`ToadHouseTreasureMode`): *Item per chest* enables three dropdowns of the
  onboarded items, and "(empty)", for chests 1 to 3 left to right; *By Toad House type* enables the house type
  dropdown (`ToadHouseType`), where a house none of whose items is onboarded is greyed and refused on Save. The choice
  is stored on the Level (`ToadHouseTreasure`; flat fields `toadHouseTreasureMode`, `toadHouseChestItems` with
  "" for an empty chest, `toadHouseType`, by name). Painting a Toad House tile over another tile opens the window at
  once (`WorldMapPaintingCapabilities.paintAt`); a map never saved gets "Map Not Saved" instead. See
  `kb/toad-house.md`.

### The level number
`game.map.LevelNumberOverlay` draws a number as a transparent 16 x 16 image laid over the tile when the cell is
drawn; the tile's own pixels never change, since one `MAP_LEVEL` tile is shared by every cell that uses it. The editor
grid draws it over each `MAP_LEVEL` cell of Paths and Levels whose Level has a number, under the NPCs; the map runtime
(SMB3-107) uses the same class.

- **Font**: `WorldMapLevelFont`, one constant per digit 0 to 9, each a 4 x 6 glyph in its JSON file (`#` lit).
- **Where**: one digit at x 9 to 12, y 8 to 13 of the tile, where the original single-digit panels have it; two digits
  side by side with a 1 pixel gap, tens at x 4 to 7 and ones at x 9 to 12.
- **Colour**: white digits with a 1 pixel black outline (the 8 pixels around each lit pixel). Over the original's
  black panel body the outline cannot be seen, so a black tile looks as in the original, and the digits still read on
  a light tile.
- **Origin of the glyphs.** The original level panels are map tiles $03 to $0C (`TILE_PANEL1`, PRG012
  `Tile_Layout_TS0`). Their upper-left, lower-left and upper-right 8x8 patterns are shared ($8C, $8E, $8D); only the
  lower-right one changes per number: $8F (1), $A4 to $A7 (2 to 5), $C8 to $CB (6 to 9) and $BF (10). The map loads
  BG patterns $80 to $FF from CHR bank $16 (PRG030, the world map graphics load), so those patterns are in `CHR/chr022`
  and `chr023`. In that quadrant each digit is a 4 x 6 glyph at columns 1 to 4, rows 0 to 5, in colour 2 of map
  palette 0 ($30, white; PRG027 `PalSet_Maps`) over colour 1 ($0F, black); column 7 and row 7 are the panel border.
  The 10 panel squeezes a 2-wide 1 and a 3-wide 0 into the quadrant. No panel shows a single 0, so the 0 glyph is
  the 8 without its middle bar.
