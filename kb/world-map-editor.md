# World map editor

How world maps are stored and edited (epic SMB3-96). This file grows with each ticket of the epic; so far it holds
the persistence (SMB3-98), the editor tab (SMB3-99), Browse, Clear and Set Size (SMB3-100), the palettes (SMB3-101),
the world map tile types and the import from PNG (SMB3-102), editing world map tiles (SMB3-103), map NPCs (SMB3-104),
the Start tile (SMB3-105), Levels (SMB3-106) and Run Map (SMB3-107, section 16). The editor shell the world map tabs
plug into is described in `kb/editor.md`; the map runtime in `kb/world-map-runtime.md`.

Classes use a `WorldMap` prefix, never `Map`, so they never clash with `java.util.Map`. Menus and titles say "Map".

---

## 1. Layers

`enumeration.WorldMapLayerType`, a game enum (`kb/game-enums.md`) whose order and label live in
`game-enums/house.x1337.app.smb3.enumeration.WorldMapLayerType.json`:

| Constant | Order | Label |
|---|---|---|
| `BACKGROUND` | 0 | Background |
| `DECORATIONS` | 1 | Decorations |
| `PATHS_AND_LEVELS` | 2 | Paths and Levels |
| `ACTIVE_MAP_OBJECTS` | 3 | Active Map Objects |

The constants are declared alphabetically; code that needs the layers bottom to top sorts them by `getOrder()`.
`getZ()` is the order times `Z_STEP_BETWEEN_LAYERS`, as for `LevelSceneLayerType`.

## 2. The domain model

`game.map.WorldMap`: `id` (a random UUID until stored), `number` (the world, SMB3-111), `title`, `description`,
`dimensions` (`model.game.WorldMapDimensions`, columns and rows), `updatedAt`, `backgroundMusic` and `layers`, an
`EnumMap` from `WorldMapLayerType` to `WorldMap.WorldMapLayer` (`getLayer(type)`). A layer has its `type`, `visible`, a
`Tile[rows][columns]` grid and its `enemyPlacements` (`EnemyPlacement`, used by the Active Map Objects layer from
SMB3-104).

Unlike `LevelScene`, which has one field per layer, the layers sit in a map keyed by type, so code walks
`WorldMapLayerType.values()` instead of switching over the layers.

## 3. The record

`model.repository.WorldMapRecord`, `@Entity("worldMaps")`: `id`, `number`, `title`, `description`, `rows`, `columns`,
`updatedAt`, `backgroundMusic` (stored by name) and `layers`, a `Map<String, WorldMapLayerData>` keyed by the layer
type's name. A `WorldMapLayerData` holds its `type`, a flat `int[] tileIds` indexed `row * columns + column`, and
`enemyPlacements` (`EnemyPlacementRecord`: stamp id, pixel x and y).

- **Normalized** (`util.normalizer.WorldMapRecordNormalizer`): the stored record always has every layer, each with a
  full `rows * columns` array (`NULL_TILE`, id 0, in empty cells) and a placement list, empty where there is none.
  The normalized record is a copy that shares no array or list with the one given.
- **Converted** (`util.converter.WorldMapConverter`): a missing layer, row or cell, and a tile id that no longer
  resolves, becomes `NULL_TILE`, so the editor always gets full grids. Layers come back visible. Writing a map
  normalizes the record it builds and keeps the map's `updatedAt`.

## 4. Repositories

`repository.WorldMapRepository` has the operations of `LevelSceneRepository`: `findPage(offset, pageSize)` (newest
`updatedAt` first), `findTitlesById`, `findById`, `findLastEdited` (latest `updatedAt`), `delete`, `upsert`.

| Provider (`db.provider`) | Class | Storage |
|---|---|---|
| `NITRITE` (default) | `NitriteWorldMapRepository` | `ObjectRepository<WorldMapRecord>` from `NitriteConfig` |
| `MONGO_DB` | `MongoWorldMapRepository` | collection `spring.data.mongodb.collection.world-maps` (`worldMaps`), `WorldMapRecord` and `WorldMapLayerData` registered with the POJO codec in `MongoDBConfig` |

Nitrite cannot project an object repository, so its `findTitlesById` reads every map whole; Mongo reads the titles
only. Only the Nitrite repository has tests (an in-memory database with the production Jackson mapper); the Mongo one
mirrors `MongoLevelSceneRepository`.

## 5. The service

`service.WorldMapService` (implements `WorldMapConverter`, tiles from `TileService`):

- `save(worldMap)`: refuses a background music that is not a looping `WORLD_MAP` track (`isWorldMapMusic`; none is
  allowed) with an `IllegalArgumentException`, stores the normalized record with `updatedAt` set to now, and sets the
  same `updatedAt` on the map.
- `findLastEdited`, `findPage`, `findById`, `findTitlesById`, `delete`: through the repository, records converted to
  maps.
- `countTileCellsOutside(tileId, target)` / `moveTile(tileId, target)`: the world map half of the tile layer move
  (`kb/editor.md`, section 7). In every stored map each cell holding the tile in another layer is cleared and the same
  cell of `target` gets it; a changed map is saved with its `updatedAt` kept, so the map reopened at start does not
  change. Counting saves nothing. Tile editing calls both for a world map tile (section 11).

## 6. The editor tab (SMB3-99)

Package `ui.editor.map`.

- **`tab.WorldMapEditorTab`** (prototype bean): the map's size, its four layers (an `EnumMap`), the active layer type
  (Background at first), and the stored map's id, number (`mapNumber`), title, description and music. A blank 64 x 9 map
  until `newMap(columns, rows)` or `load(worldMap)`; `toWorldMap()` hands the map back for saving, under the tab's id,
  or a new one while the map is not stored. Title "Untitled Map" until saved.
- **Painting** (`paintAt`, `eraseAt`): a left press or drag puts the armed palette tile on the cell of the active layer,
  a right one empties it (`SwingUtilities.isRightMouseButton`, so a right drag erases too). Nothing happens outside the
  map or on a hidden layer. A tile only goes on the layer its type owns on a world map:
  `TileType.isPaintableOnWorldMapLayer` reads the type's `worldMapLayerOwningType`, set only for the world map tile
  types (section 9), so a level scene tile paints nowhere on a map. The armed tile comes from
  the world map Tiles palette (section 8), the only palette shown while a map tab is active.
- **The tab's behaviour is split by area** into interfaces with default methods, which the tab implements:
  `WorldMapLayerCapabilities` (the layers and the queries over all their tiles: Start tiles, tile moves, the import
  grid), `WorldMapNpcCapabilities` (NPC placement on Active Map Objects), `WorldMapLevelCapabilities` (Levels,
  section 14), `WorldMapPaintingCapabilities` (painting and erasing) and `WorldMapResizeCapabilities` (Set Size).
  The tab keeps the state, loading, the status bar and the import re-routing.
- **`tab.WorldMapEditorGrid`**: the visible layers bottom to top, only the cells in the clip, grid lines, and the armed
  tile at half opacity on the hovered cell when it could go there. The status bar shows the armed tile, the active
  layer, the size and the hovered cell.
- **`tab.WorldMapTabs`** mirrors `LevelSceneTabs`: tracking by map id (`open` focuses a tab already holding the map),
  `openNew` (untracked until saved), `save(tab, number, title, description, music)` through `WorldMapService` (then
  tracks the tab and shows its title), `forget` on close, `getActiveTab`, `enableOnlyWhileActive`. It is the `@Order(2)`
  `EditorStartup` that reopens the last edited map (`kb/editor.md`, "Startup").
- **Map menu** (`menu.WorldMapMenu`, after Level): New Map... (Ctrl+Alt+N, the size dialog with 64 x 9 filled in and
  `WorldMapSizeRules`: 64 to 256 columns, 9 to 256 rows), Browse Maps..., Import from PNG... (section 10), Clear Map
  and Set Size... (section 7), Active Layer > and Layer Visibility > (disabled without an active map tab, and showing
  that tab's state), NPCs > (section 12), Levels... (section 14) and Test World Map (section 16).
- **File > Save Map** (Ctrl+S, `menu.file.WorldMapFileMenuContribution`, only while a map tab is active):
  `SaveWorldMapWindow` asks the world (a 1 to 9 spinner, `FIRST_WORLD` / `LAST_WORLD`: worlds 1-8 and the warp zone),
  a title (required), a description and the background music, None or a looping `WORLD_MAP` track. It opens only for
  a map with exactly one Start tile (section 13).
- **The world number** (SMB3-111). `number` travels like the title: record, `WorldMap`, the tab, `WorldMapConverter`
  both ways and `WorldMapRecordNormalizer`, which rebuilds the record field by field and would drop a field it forgot.
  Maps stored before it read 0, are not migrated, and the save window offers 1 for them. The run shows it
  (`kb/world-map-runtime.md`, section 13); a map still at 0 leaves the run's world as it was.
- **Run Map** (the toolbar, F9, or Map > Test World Map, Ctrl+Alt+F9): section 16.

## 7. Browse, Clear and Set Size (SMB3-100)

The level scene versions are in `kb/editor.md` (section 4, section 5 and its "Browse window"); the map ones share
their classes rather than copying them.

- **Browse Maps...** (`menu.BrowseWorldMapsMenuItem`, always enabled): the shared `BrowseWindow` over
  `browse.WorldMapCatalog`. Pages come from `WorldMapService.findPage`, newest `updatedAt` first; Open goes through
  `WorldMapTabs.open` (so an open map's tab is focused), Delete through `WorldMapService.delete`, and a title or
  description edit through `WorldMapService.save`, which also sets `updatedAt`.
- **The preview** (`browse.WorldMapPreviewPanel`) draws the whole map, every layer bottom to top, shrinking each tile
  to the largest whole number of pixels that fits the panel, between 1 and 16 (`tilePixels()`). A 64 x 9 map in a
  400-pixel-wide panel gets 6-pixel tiles. The drawn image is kept until the selection or that tile size changes.
- **Clear Map** (`menu.ClearWorldMapMenuItem`, Ctrl+Alt+Shift+C, disabled without an active map tab, after a Yes/No
  confirmation): `WorldMapEditorTab.clearMap()` empties the 4 layers to `NULL_TILE` and clears their placements. The
  tab keeps its id, title, description, music, size and tracking, so the next Save Map overwrites the same stored map.
- **Set Size...** (`menu.SetWorldMapSizeMenuItem`, disabled without an active map tab): `GridSizeDialog` titled "Set
  Map Size" with the map's size, `WorldMapSizeRules` and two radio buttons for where rows and columns are added or
  removed (`GridResizeEdge`, "At the end" selected first), then `GridResizer.resize` with that edge and the refusal
  titled "Cannot Resize Map". The level scene dialog shows no radio buttons. `WorldMapEditorTab` is a `ResizableGrid`:
  - `resizeGrid(columns, rows, edge)`: `START` adds or removes rows at the top and columns at the left, so what stays
    moves down and right by the rows and columns added (up and left by those removed); `END` adds or removes them at
    the bottom and the right, and nothing moves. Every layer's grid gets `shiftedTiles` with both shifts, placements
    move by the shifts times 16 pixels, Levels move by the shifts, and what ends outside is dropped. Without an edge,
    `resizeGrid(columns, rows)` keeps the bottom-left corner fixed (rows at the top, columns at the right), as for
    level scenes.
  - `findContentCutBy(columns, rows, edge)`: per layer label, bottom to top, the non-empty cells and the placements'
    rendering starter cells that would end outside, top to bottom then left to right, then the Levels. Example:
    shrinking 64 x 9 to 60 x 7 cuts rows 0 and 1 and columns 0 to 3 at the start, rows 7 and 8 and columns 60 to 63
    at the end. Any entry refuses the resize, listed in the same error window as for scenes.
## 8. Palettes (SMB3-101)

How the left side of the editor follows the active tab is in `kb/editor.md`, section 1.

- **`map.pane.WorldMapPalettesPane`** shows for a `WorldMapEditorTab`, and only then. It has one tab so far, the
  Tiles palette, and the NPC palette (section 12). A map tab shows none of the level scene palettes, and
  switching between a map tab and a level scene tab disarms the armed item.
- **`map.palette.WorldMapTilePalettePanel`** is the shared `TileTypePalettePanel` for `WORLD_MAP`: the typed world
  map tiles (`TileService.getClassifiedTiles(WORLD_MAP)`) grouped by type. Level scene tiles are turned away. A tile
  is greyed while its type cannot be painted on the active map tab's active layer
  (`TileType.isPaintableOnWorldMapLayer`); it re-greys on every active-tab change and whenever
  `WorldMapActiveLayerMenu.activate` changes the layer.
- **`map.palette.WorldMapTileButton`**: clicking a greyed tile switches the map to the layer its type owns
  (`worldMapLayerOwningType`) through `WorldMapActiveLayerMenu.activate`, then arms it; the tooltip names that layer.
  A type that owns no world map layer cannot be armed.
- **What fills the palette**: the `WORLD_MAP` tiles come from the import (section 10), and show once typed with a
  world map type (section 9). Its right click Edit is the shared tile form, set up for a world map tile (section 11).

## 9. World map tile types (SMB3-102)

`TileType.context` is the list of `GameContext`s a type is used in (`belongsTo(context)`). A type in `WORLD_MAP`
owns one `worldMapLayerOwningType`; a type outside it owns none. A type in `LEVEL_SCENE` owns a
`levelSceneLayerOwningType` (except `NULL`); a type outside it owns none and paints on no level scene layer
(`isPaintableOn` is `false`), so even a level scene tile given one by mistake cannot be painted into a scene
(`TileTypeGameContextTest`).

- **World map only types**: the constants with a `MAP_` prefix, context `[WORLD_MAP]`, category `NON_COLLIDING`
  except `MAP_LOCK_GATE` (`COLLIDING`).
- **Both contexts**: `OBJECT_INTERACTIVE_SINGLE` and `OBJECT_INTERACTIVE_PART`, context `[LEVEL_SCENE, WORLD_MAP]`.
  They own `INTERACTIVE_OBJECTS` in a level scene and `ACTIVE_MAP_OBJECTS` on a world map. Since SMB3-104, `ENEMY_PART`
  too: `NON_PLAYABLE_CHARACTERS` in a level scene, `ACTIVE_MAP_OBJECTS` on a world map (the parts of map NPCs,
  section 12).
- **Every other type** is `[LEVEL_SCENE]`.

A first list, to adjust while World 1 is imported:

| Layer | Types (label) |
|---|---|
| Background | `MAP_LAND` (Land), `MAP_WATER` (Water) |
| Decorations | `MAP_BUSH_TREE` (Bush / Tree), `MAP_ROCK` (Rock), `MAP_RIVER` (River), `MAP_BORDER` (Border) |
| Paths and Levels | `MAP_PATH` (Path), `MAP_LEVEL` (Level Panel), `MAP_FORTRESS` (Fortress), `MAP_CASTLE` (Castle), `MAP_TOAD_HOUSE` (Toad House), `MAP_SPADE_PANEL` (Spade Panel), `MAP_START` (Start), `MAP_BRIDGE` (Bridge), `MAP_PIPE` (Pipe) |
| Active Map Objects | `MAP_LOCK_GATE` (Lock / Gate), `OBJECT_INTERACTIVE_SINGLE`, `OBJECT_INTERACTIVE_PART`, `ENEMY_PART` |

- **NPCs are stamps**, placed on the Active Map Objects layer (section 12). NPC pixels in an imported image stay
  untyped or are typed as background, and the import places no NPC.
- **The original game's map tiles** (dasm, `smb3.asm`, the `TILE_*` world map constants) cover the same ground: level
  panels and their cleared forms, horizontal and vertical paths (also over water), Toad houses, rocks that break into
  a path, mini-fortress locks that open into a path, mini-fortresses and their rubble, castles, the START panel,
  spade bonus panels, bridges and draw bridges, river segments and World 8's hand traps. The original keeps them all
  in one tile layer; here they are split by role. Locks, and the interactive objects, are on the Active Map Objects
  layer, as map behaviour (SMB3-107) changes them; breakable rocks are Decorations for now.
- The tile form's Type dropdown lists the `WORLD_MAP` types for a world map tile (section 11).

## 10. Import from PNG (SMB3-102)

- **Map > Import from PNG...** (`menu.ImportFromPngWorldMapMenuItem`, Ctrl+Alt+I, always enabled): `PngFileImporter`
  picks the file, `menu.WorldMapImageImporter.importImage` checks it and cuts it, `WorldMapTabs.openImport` opens the
  tab, and the untyped tiles open in the review window (`NewTilesReviewWindowFactory.fromTiles`), as for level scenes
  (`kb/editor.md`).
- **The checks, before any tile is stored**: the sides must be multiples of 16 (`TileService.assertTileGridMultiples`,
  the level scene message), then the size in tiles must pass `WorldMapSizeRules`. An image of 40 x 9 tiles is refused
  with "The image is 40 x 9 tiles, outside the map bounds: 64 to 256 columns, 9 to 256 rows." Both show in an "Import
  Error" message and the import stops.
- **The tiles**: `TileService.importFromImage(image, WORLD_MAP)`. New tiles are stored untyped with the `WORLD_MAP`
  context; a stored `WORLD_MAP` tile with the same `sha256` is reused, a `LEVEL_SCENE` one never (`kb/editor.md`,
  "Tile context").
- **The tab** (`WorldMapEditorTab.loadImport`): a new, unsaved and untracked map of the image's size in tiles, titled
  "Untitled Map", Background active, with the import grid kept. `util.factory.WorldMapImportRouter.route` builds the
  4 layers from it:
  - a typed tile goes to its type's `worldMapLayerOwningType`; an untyped tile, or one whose type is not in the
    `WORLD_MAP` context, goes nowhere;
  - the Background layer fills its empty cells with its most frequent tile when that tile covers at least 60% of all
    the map's cells (`BACKGROUND_DOMINANCE_PERCENT`), else with `NULL_TILE`. A 64 x 9 map needs 346 of its 576 cells;
  - Decorations, Paths and Levels and Active Map Objects fill theirs with `NULL_TILE`; no placement comes from an
    import.
- **Re-routing as tiles get a type**: `TileEditing.save` calls `refreshTile` on every open map tab and
  `reRouteImportedLayers` on those whose import grid holds the tile (`importsTile`). Re-routing rebuilds the 4 layers
  from the import grid, as for level scenes, so cells painted by hand since the import are lost; the layers keep their
  visibility and placements, and the active layer stays.
- **The import grid's life**: Set Size shifts it with the layers (`shiftedTiles`, same bottom-left anchor), so a later
  re-route keeps the tiles in place. Clear Map, New Map and loading a stored map drop it; a stored map never has one,
  as the grid is not saved.

## 11. Editing world map tiles (SMB3-103)

The shared tile form and save (`kb/editor.md`, section 7) follow the tile's stored context; nothing in the form picks
it.

- **Where**: Edit in the world map Tiles palette's right click menu (inherited from `TileTypePalettePanel`), and
  Tiles > Handle Unresolved..., which lists the untyped tiles of both contexts in one list.
- **The form**: for a `WORLD_MAP` tile the Type dropdown lists the `WORLD_MAP` types, the two interactive object types
  among them, and the level object association section is replaced by the map object one (section 17).
- **The save**: a `WORLD_MAP` tile refreshes the open map tabs, and re-routes those whose import holds it; open
  level scene tabs are left alone. A new type with another world map layer moves the tile in every stored map
  (`WorldMapService.moveTile`) and open map tab (`WorldMapEditorTab.moveTile`, `countTileCellsOutside`) after the same
  confirmation as for scenes, which counts "saved map(s)". Re-typing Rock (Decorations) to Bridge (Paths and Levels)
  is such a move. The tile's context never changes, so it stays in the world map palette.

## 12. NPCs (SMB3-104)

World map NPCs (Hammer Bros, airships, ...) are enemy stamps (`EnemyStamp`) of a world map `EnemyType`, placed on the
Active Map Objects layer as `EnemyPlacement`s. The placing is the level scene's, shared (`kb/editor.md`, sections 8 and
9); what differs is below.

- **Types**: `EnemyType.context`, one `GameContext` per type in the game enum JSON (`"context": "WORLD_MAP"`; a
  `TileType` may have several). The level scene enemies are
  `LEVEL_SCENE`; the world map NPCs are `WORLD_MAP` with no `levelObjectType` and no `mode`: Airship, Battleship,
  Boomerang Bro, Canoe, Coin ship, Fire Bro, Hammer Bro, Help bubble, Piranha plant (map), N-Spade, Sledge Bro, Tank,
  White toad house. They match the original game's map objects (dasm, `smb3.asm`, `MAPOBJ_*`): Sledge Bro is its
  "Heavy Bro", and one Airship type covers its regular and World 8 airships.
- **One tile each.** The editor assumes a map NPC is a single 16 x 16 tile, as the original's map objects are.
  Map > NPCs > Create from Image... (`menu.CreateWorldMapNpcFromImageMenuItem`, no shortcut) refuses any other image
  size before the window opens (`TileService.assertSingleTile`, "Invalid NPC Image"). The 1 x 1 rule is a UI
  assumption only: the stamp model and the services take any grid.
- **No rendering starter.** A map NPC is anchored by its only tile, (0, 0). `CreateEnemyFromImageWindow` with
  `WORLD_MAP` lists only the `WORLD_MAP` types and hides the marker (`EnemyTilesGridPanel.hideRenderingStarter`);
  `EditEnemyWindow` for a map NPC offers the pixel remover only, without the tool choice.
- **Part tiles**: `TileService.createEnemyPartTiles(parts, description, WORLD_MAP)` stores the part as an `ENEMY_PART`
  tile with the `WORLD_MAP` context, and reuses only a `WORLD_MAP` tile with the same pixels. Map NPC parts never show
  in the map Tiles palette (`WorldMapTilePalettePanel.addTile`, and `getClassifiedTiles` leaves parts out), and the
  tile form does not offer the enemy type for a world map tile: an NPC is placed from the NPC palette only.
- **The NPC palette** (`map.palette.WorldMapNpcPalettePanel`, second tab of `WorldMapPalettesPane`) and the level scene
  Enemies palette share `EnemyStampPalettePanel`: each lists the stamps whose type belongs to its context
  (`EnemyStampPalettes.addEnemy` sends a new or edited stamp to both, and each keeps its own). An entry
  (`WorldMapEnemyButton`) is greyed while Active Map Objects is not the active layer; a click switches to it through
  `WorldMapActiveLayerMenu.activate`, then arms the NPC. Without a map tab the entries are disabled. Edit is in the
  entry's right click menu.
- **Placing** (`WorldMapEditorTab`, `WorldMapEditorGrid`): with an NPC armed, a left press or drag places it exactly on
  the cell (`placeArmedEnemyAt`, `EnemyCapabilities.placedAt`); there is no pixel placement and no Ctrl modifier.
  Only on Active Map Objects, and only while that layer shows (`isNpcLayerActive`). Refused off the map and over
  another NPC, which blinks (`BlockerFlash`). The preview is the NPC at half opacity on the hovered cell.
- **Selecting and moving**: a left press selects the NPC under it (cyan border); the arrow keys move it one cell
  (16 level pixels, no Shift step), refused over another NPC or off the map; Escape drops the selection. A right click
  removes the NPC under it, or else empties the cell of the active layer.
- **Storage**: the Active Map Objects layer's `enemyPlacements` (section 3), saved and loaded with the map. Resize,
  Clear Map and the content cut of Set Size handle them (section 7), and drop the selection.

## 13. The Start tile (SMB3-105)
The player starts a map, the first time it is run, on its `MAP_START` tile (Start, Paths and Levels layer). The map
stores no separate start point: the tile is the start point, so saving, resizing and clearing need nothing extra.
Where the player stands after coming back from a level is runtime state (`kb/world-map-runtime.md`), not part of
the map.

- **Exactly one per map.** `WorldMapEditorTab.findStartTileCells()` lists the cells holding a `MAP_START` tile, on any
  layer, top to bottom then left to right. `tab.WorldMapStartTileCheck.passes(parent, tab)` accepts exactly one;
  none or several show an error window, "Start Tile Required", that lists the cells (`col=  row=`, as the status bar).
- **Where it applies.** File > Save Map runs the check before the save window opens, so a map with no Start tile or
  several cannot be stored. Run Map runs the same check before starting (section 16).
- Painting does not stop a second Start tile: the map may be invalid while it is being edited, only saving and running
  refuse it.

## 14. Levels (SMB3-106)
A **Level** links a place on a world map to the stored level scene it starts (its entry point). It sits on one of:

- the cell of a level tile on Paths and Levels: `MAP_LEVEL`, `MAP_CASTLE`, `MAP_FORTRESS`, `MAP_TOAD_HOUSE` or
  `MAP_PIPE` (`TileType.isLevelTile`). The spade panel is not a level; it is left for later.
- the cell of any NPC on Active Map Objects. Which NPCs get a Level is up to the author.

A Level on a `MAP_LEVEL` tile (`TileType.isNumberedLevelTile`) has a number from 1 to 99, unique on its map; every
other Level has 0, shown read-only and never drawn. A level tile or NPC without a Level is allowed: the map saves and
runs, and entering it on the map does nothing (`kb/world-map-runtime.md`).

- **Model and storage.** `game.map.Level` (id, world map id, `LevelAnchor` `TILE` or `NPC`, cell, number, level scene
  id), `LevelRecord` in the `levels` collection, `LevelRepository` (Mongo and Nitrite), `LevelConverter` and
  `LevelService` (`findByWorldMapId`, `save`, `delete`, `replaceAll`, `deleteByWorldMapId`). `game.map.LevelSpot` is a
  place that can hold a Level (anchor, cell, numbered).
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
  a different tile armed it paints and asks about the Level first.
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
  with the cell, what they sit on, the number, the scene and a problem ("Missing scene", "No level tile on its cell",
  "No NPC on its cell"); Open Scene opens the scene in a level scene tab, Delete asks first.
- **Status bar**: hovering a cell names its Levels, the tile's first ("Level 3: World 1-3", "Level: Airship").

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

## 15. Tests
`NitriteWorldMapRepositoryTest`, `WorldMapConverterTest` (the converter and the normalizer), `WorldMapServiceTest`,
`WorldMapLayerType` in `GameEnumHydratorTest`; `WorldMapEditorTabTest` (painting rules with the real map types, and
the import: routing, re-routing a typed tile, Clear dropping the grid, Set Size shifting it),
`WorldMapEditorTabResizeTest` (the shift, the cut content, placements, Clear, the start and end edges), `WorldMapTabsTest` (including a save
after Clear keeping the id, and an import opening untracked), `WorldMapMenuTest` (enablement, Ctrl+Alt+Shift+C,
Ctrl+Alt+I, the menu order), `WorldMapSizeRulesTest`, `WorldMapCatalogTest`, `WorldMapPreviewPanelTest`,
`WorldMapTilePalettePanelTest` (only `WORLD_MAP` tiles, greying, the layer switch on click, each tile to the palette
of its context), `LastEditedReopenerTest`, `TileTypeOwningLayerTest.worldMapLayersTakeOnlyWorldMapTypes`,
`TileTypeGameContextTest` (the owning layers per context, the types per layer, the interactive objects in both
contexts, no level scene painting), `WorldMapImportRouterTest` (routing, interactive objects to Active Map Objects,
the 60% rule both ways, untyped and level scene only tiles left out), `WorldMapImageImporterTest` (new tiles are
`WORLD_MAP`, the bounds refused with nothing stored, the tile size check), `TileEditingTest` (re-routing the map tabs
for an imported map tile, the map layer move confirmed and cancelled, a map tile moving by its map layer),
`TilePropertiesFormTest` (the dropdown per context, the hidden association section), `WorldMapEditorTabTest` (the
tab's `moveTile` and `countTileCellsOutside`), `WorldMapTilePalettePanelTest.aWorldMapTileOffersEdit` and
`TileServiceUnresolvedTilesTest.unresolvedTilesOfBothContexts`. Map NPCs: `EnemyTypeGameContextTest` (the type split),
`TileServiceGameContextTest` (map NPC parts are `WORLD_MAP`, the 16 x 16 check), `WorldMapNpcPalettePanelTest` (only
world map stamps, each stamp to the palette of its context, greying and the layer switch), `WorldMapEditorTabNpcTest`
(placing on the cell, layer and overlap refusals, selecting, moving by a cell, removing, Clear, save and load),
`EnemyTilesGridPanelTest` (the hidden marker), `WorldMapTilePalettePanelTest.mapNpcPartsStayOut`. Start tile:
`WorldMapEditorTabTest` (the Start tiles on every layer, in order), `WorldMapStartTileCheckTest` (one passes, none and
several refused with the cells), `WorldMapMenuTest.saveMapNeedsTheStartTileCheck`. Levels: `LevelNumberOverlayTest` (the font, one and two digits,
the outline, the range), `WorldMapEditorGridLevelNumberTest` (the number over a numbered level tile only),
`NitriteLevelRepositoryTest`, `LevelServiceTest` (round trip, `replaceAll`), `WorldMapEditorTabLevelTest` (which tiles
and NPCs hold a Level, the number rules, erasing, painting over, declining, NPC moves, Set Size, Clear, the status
note), `WorldMapTabsTest` (Levels loaded on open, stored on save), `WorldMapLevelsTableModelTest` (the list rows and
the deletion warning), `WorldMapMenuTest.clearMapWarnsAboutLevels`, `WorldMapServiceTest` (deleting a map deletes its
Levels). Run Map: `WorldMapTestRunTargetTest`, `WorldMapMenuTest.testWorldMapRunsTheActiveMap`, and the runtime's
tests in `kb/world-map-runtime.md`. Shared with level
scenes: `GridResizerTest` (apply, the edge passed on,
refuse, same size, the refusal text, the cut area), `BrowseWindowTest` (needs a display; skipped headless) and
`EditorContentPaneTest` (the palettes per kind of active tab, none for the tester or no tab, the disarm).

## 16. Run Map (SMB3-107)
`map.toolbar.WorldMapTestRunTarget` (label "Run Map") is the Run button's target for a map tab, and Map > Test World
Map (`menu.TestWorldMapMenuItem`, Ctrl+Alt+F9, disabled without a map tab) calls it too.

- **The check first.** `WorldMapStartTileCheck` (section 13): no Start tile, or several, shows the error and nothing
  starts.
- **What runs** is the map as the tab holds it, saved or not (`toWorldMap()`), with the tab's Levels and the NPCs
  whose stamp is still stored (`findStampOf`). The player starts on the Start tile. The run does not change the tab,
  and nothing of the run is stored.
- **The session**, `map.tester.WorldMapTesterSession`, opens a "World Map Tester" tab and the debugger panel, as Run
  Level does. Walking, entering Levels and coming back are in `kb/world-map-runtime.md`.

## 17. Map objects (SMB3-108)

A world map object is a world map tile that animates on the running map (`kb/world-map-runtime.md`, section 8). It
is a `WorldMapObjectRecord` (`id`, `type`, `description`, `data`) in its own `worldMapObjects` collection
(`WorldMapObjectRepository`, Mongo and Nitrite, `WorldMapObjectService` with a cache), typed by the game enum
`WorldMapObjectTypeSingleTiled` (JSON: `label`, `tileType`, the world map type its tile is stored with).

- **Map > Create Custom Map Object...** (`menu.CreateCustomWorldMapObjectMenuItem`, after the NPCs menu) picks a PNG
  that must be one tile (`TileService.assertSingleTile`, "Invalid Tile Size" otherwise), then opens
  `map.object.CreateCustomWorldMapObjectWindow`: the transparency editor shared with Create Custom Level Object, the
  type dropdown, a description and the custom data table. Create (`map.object.WorldMapObjectCreation.create`) stores
  a `WORLD_MAP` tile of the type's `tileType` (`TileService.createCustomTile`) and the record with the tile's id, and
  adds the tile to the world map Tiles palette. Unlike Create Custom Level Object there is no first Single / Multi
  Tiled dialog: its other choices are not built, so the menu goes to the PNG at once, as Map > NPCs > Create from
  Image does.
- **Any layer but Background.** `TileType.canBeWorldMapObject()`: a `WORLD_MAP` type whose layer is not Background.
  A type whose tile type fails it is left out of the dropdown, and `create` refuses it with an
  `IllegalArgumentException` before anything is stored ("... a world map object goes on any layer but Background.").
- **The tile form** (`kb/editor.md`, section 7) shows **Associate with existing map object**
  (`tile.edit.WorldMapObjectAssociationPanel`) for a world map tile whose type passes `canBeWorldMapObject`, in place of
  the level object section; for a Background or untyped map tile it shows neither. Its dropdown lists the map objects
  of a known type (`WorldMapObjectService.getWorldMapObjects`, by label then id) and None. Link
  (`TileEditing.associateWorldMapObject`) gives the tile the type of the map object's own tile and keeps its
  description; a link to another tile's map object merges the tile into that tile (`kb/editor.md`, "Linking merges
  the tile"). None with a link shows Unlink. A linked tile opens on the section. Setting the tile properties clears the link, as for
  level scene tiles.
- **The link** is the tile's `levelObjectId`, which for a `WORLD_MAP` tile names a map object record. A tile stands for
  its linked record, or else the record with its own id (`WorldMapObjectService.findByTile`), as for level objects.
- **Tests**: `WorldMapObjectCreationTest` (the tile and the record, the Background refusal, which tile types qualify),
  `WorldMapObjectServiceTest`, `NitriteWorldMapObjectRepositoryTest`, `TilePropertiesFormTest` (the map object section
  shown, hidden for Background, linking), `WorldMapMenuTest.theMenuOrder`, `WorldMapObjectTypeSingleTiled` in
  `GameEnumHydratorTest`.
