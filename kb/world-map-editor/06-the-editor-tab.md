<!-- World map editor -->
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
