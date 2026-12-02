# World map editor

How world maps are stored and edited (epic SMB3-96). This file grows with each ticket of the epic; so far it holds
the persistence (SMB3-98), the editor tab (SMB3-99), Browse, Clear and Set Size (SMB3-100) and the palettes (SMB3-101).
The editor shell the world map tabs plug into is described in `kb/editor.md`.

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
| `NON_PLAYABLE_CHARACTERS` | 3 | Non-Playable Characters (NPCs) |

`getZ()` is the order times `Z_STEP_BETWEEN_LAYERS`, as for `LevelSceneLayerType`.

## 2. The domain model

`game.map.WorldMap`: `id` (a random UUID until stored), `title`, `description`, `dimensions`
(`model.game.WorldMapDimensions`, columns and rows), `updatedAt`, `backgroundMusic` and `layers`, an `EnumMap` from
`WorldMapLayerType` to `WorldMap.WorldMapLayer` (`getLayer(type)`). A layer has its `type`, `visible`, a
`Tile[rows][columns]` grid and its `enemyPlacements` (`EnemyPlacement`, used by the NPC layer from SMB3-104).

Unlike `LevelScene`, which has one field per layer, the layers sit in a map keyed by type, so code walks
`WorldMapLayerType.values()` instead of switching over the layers.

## 3. The record

`model.repository.WorldMapRecord`, `@Entity("worldMaps")`: `id`, `title`, `description`, `rows`, `columns`,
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

- `save(worldMap)`: refuses a background music that is not a looping `MAP` track (`isWorldMapMusic`; none is
  allowed) with an `IllegalArgumentException`, stores the normalized record with `updatedAt` set to now, and sets the
  same `updatedAt` on the map.
- `findLastEdited`, `findPage`, `findById`, `findTitlesById`, `delete`: through the repository, records converted to
  maps.
- `countTileCellsOutside(tileId, target)` / `moveTile(tileId, target)`: the world map half of the tile layer move
  (`kb/editor.md`, section 7). In every stored map each cell holding the tile in another layer is cleared and the same
  cell of `target` gets it; a changed map is saved with its `updatedAt` kept, so the map reopened at start does not
  change. Counting saves nothing. Wiring it into tile editing is SMB3-103.

## 6. The editor tab (SMB3-99)

Package `ui.editor.map`.

- **`tab.WorldMapEditorTab`** (prototype bean): the map's size, its four layers (an `EnumMap`), the active layer type
  (Background at first), and the stored map's id, title, description and music. A blank 64 x 9 map until
  `newMap(columns, rows)` or `load(worldMap)`; `toWorldMap()` hands the map back for saving, under the tab's id, or a
  new one while the map is not stored. Title "Untitled Map" until saved.
- **Painting** (`paintAt`, `eraseAt`): a left press or drag puts the armed palette tile on the cell of the active layer,
  a right one empties it (`SwingUtilities.isRightMouseButton`, so a right drag erases too). Nothing happens outside the
  map or on a hidden layer. A tile only goes on the layer its type owns on a world map:
  `TileType.isPaintableOnWorldMapLayer` reads the type's `worldMapLayerOwningType`, `null` for every type that exists
  today, so only the empty cell paints until the world map tile types arrive (SMB3-102). The armed tile comes from
  the world map Tiles palette (section 8), the only palette shown while a map tab is active.
- **`tab.WorldMapEditorGrid`**: the visible layers bottom to top, only the cells in the clip, grid lines, and the armed
  tile at half opacity on the hovered cell when it could go there. The status bar shows the armed tile, the active
  layer, the size and the hovered cell.
- **`tab.WorldMapTabs`** mirrors `LevelSceneTabs`: tracking by map id (`open` focuses a tab already holding the map),
  `openNew` (untracked until saved), `save(tab, title, description, music)` through `WorldMapService` (then tracks the
  tab and shows its title), `forget` on close, `getActiveTab`, `enableOnlyWhileActive`. It is the `@Order(2)`
  `EditorStartup` that reopens the last edited map (`kb/editor.md`, "Startup").
- **Map menu** (`menu.WorldMapMenu`, after Level): New Map... (Ctrl+Alt+N, the size dialog with 64 x 9 filled in and
  `WorldMapSizeRules`: 64 to 256 columns, 9 to 256 rows), Browse Maps..., Clear Map and Set Size... (section 7),
  Active Layer > and Layer Visibility > (disabled without an active map tab, and showing that tab's state).
- **File > Save Map** (Ctrl+S, `menu.file.WorldMapFileMenuContribution`, only while a map tab is active):
  `SaveWorldMapWindow` asks a title (required), a description and the background music, None or a looping `MAP` track.
- Not yet: the import (SMB3-102, which is to use the same `WorldMapSizeRules`), NPC placements on the grid and the
  NPC palette (SMB3-104), Run Map (SMB3-107).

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
  Map Size" with the map's size and `WorldMapSizeRules`, then `GridResizer.resize` with the refusal titled "Cannot
  Resize Map". `WorldMapEditorTab` is a `ResizableGrid`:
  - `resizeGrid(columns, rows)`: the bottom-left corner stays fixed. Rows are added or removed at the top, columns
    at the right. Every layer's grid gets `shiftedTiles`, and each placement moves down by the rows added times 16
    pixels (up by the rows removed); a placement whose rendering starter cell ends outside is dropped.
  - `findContentCutBy(columns, rows)`: per layer label, bottom to top, the non-empty cells and the placements'
    rendering starter cells in the area that would go, top to bottom then left to right. Example: shrinking 64 x 9 to
    60 x 7 cuts rows 0 and 1 and columns 60 to 63. Any entry refuses the resize, listed in the same error window as
    for scenes.

## 8. Palettes (SMB3-101)

How the left side of the editor follows the active tab is in `kb/editor.md`, section 1.

- **`map.pane.WorldMapPalettesPane`** shows for a `WorldMapEditorTab`, and only then. It has one tab so far, the
  Tiles palette; the NPC palette joins it in SMB3-104. A map tab shows none of the level scene palettes, and
  switching between a map tab and a level scene tab disarms the armed item.
- **`map.palette.WorldMapTilePalettePanel`** is the shared `TileTypePalettePanel` for `MAP`: the typed world map tiles
  (`TileService.getClassifiedTiles(MAP)`) grouped by type. Level scene tiles are turned away. A tile is greyed while
  its type cannot be painted on the active map tab's active layer (`TileType.isPaintableOnWorldMapLayer`); it
  re-greys on every active-tab change and whenever `WorldMapActiveLayerMenu.activate` changes the layer.
- **`map.palette.WorldMapTileButton`**: clicking a greyed tile switches the map to the layer its type owns
  (`worldMapLayerOwningType`) through `WorldMapActiveLayerMenu.activate`, then arms it; the tooltip names that layer.
  A type that owns no world map layer cannot be armed.
- **Today the palette is empty**: no tile is stored with the `MAP` context until the import (SMB3-102), and no type
  owns a world map layer yet. Its right click Edit is the shared tile form, whose type list and layer move are still
  level scene ones (SMB3-103).

## 9. Tests

`NitriteWorldMapRepositoryTest`, `WorldMapConverterTest` (the converter and the normalizer), `WorldMapServiceTest`,
`WorldMapLayerType` in `GameEnumHydratorTest`; `WorldMapEditorTabTest` (painting rules, with one tile type made to own
the paths layer for each test and the types hydrated again after), `WorldMapEditorTabResizeTest` (the shift, the cut
content, placements, Clear), `WorldMapTabsTest` (including a save after Clear keeping the id), `WorldMapMenuTest`
(enablement, Ctrl+Alt+Shift+C, the menu order), `WorldMapSizeRulesTest`, `WorldMapCatalogTest`,
`WorldMapPreviewPanelTest`, `WorldMapTilePalettePanelTest` (only `MAP` tiles, greying, the layer switch on click,
each tile to the palette of its context), `LastEditedReopenerTest` and
`TileTypeOwningLayerTest.worldMapLayersTakeNoLevelSceneType`. Shared with level scenes: `GridResizerTest` (apply,
refuse, same size, the refusal text, the cut area), `BrowseWindowTest` (needs a display; skipped headless) and
`EditorContentPaneTest` (the palettes per kind of active tab, none for the tester or no tab, the disarm).
