# Game editor — Knowledge Base

How the editor window is put together, how it hosts one kind of editor per tab, and the level scene features that
live in it (SMB3-72). The editor started as a level scene editor only; it is now a shell any editor (world maps
next) can plug into.

---

## 1. Shell versus level scene

| Package | Holds |
|---|---|
| `ui.editor` | `GameEditorWindow`, `EditorStartup`, `LastEdited`, `LastEditedReopener` (startup, section 2) |
| `ui.editor.tab` | `EditorTabSystem`, `core.BaseEditorTab`, `core.BaseEditorTabSystem` (close buttons) |
| `ui.editor.menu` | `EditorMenuBar`, `FileMenu`, `FileMenuContribution`, `TilesMenu`, `GameEditorWindowMenuItem`, `file.SettingsMenuItem`/`SettingsWindow`/`ExitMenuItem` |
| `ui.editor.pane` | `EditorContentPane` (the window's content: the active tab's palettes left, `MiddlePane` right), `PalettesPane` (the base of each editor's palettes), `MiddlePane` (tabs, plus the right area the tester puts its debugger in) |
| `ui.editor.toolbar` | `EditorToolBar`, `EditorToolBarSection`, `TestRunSection`, `RunButton`, `TestRunTarget` (see the toolbar, section 3) |
| `ui.editor.component` | Widgets with no level scene concept: `CustomDataTablePanel`, `WrapLayout`, `ScrollableFlowPanel`, `FontCapabilities`, `GridSizeDialog` / `GridSizeRules` / `GridSize` / `ResizableGrid` / `GridResizer` (the size dialog and resize both editors use, section 4), and `browse` (the Browse window both editors use, section 5, "Browse window") |
| `ui.editor.level.*` | Everything that only works on level scenes; `level.tile.edit` holds the tile form and its saving (section 7) |

- **Naming rule:** shell classes have no `LevelScene` prefix. Level scene classes keep it, or a level domain name;
  inside `ui.editor.level` the package already says they are level scene code, so names like `TilePalettePanel` or
  `ActiveLayerMenu` stay as they are.
- **The palettes follow the active tab (SMB3-101).** Each editor has a `pane.PalettesPane` bean (a `JTabbedPane`
  with `appliesTo(activeTab)`): `level.pane.LevelScenePalettesPane` (Tiles, Enemies, Virtual objects) for a
  `LevelSceneEditorTab`, `map.pane.WorldMapPalettesPane` (Tiles) for a `WorldMapEditorTab`. On every active-tab
  change `EditorContentPane` puts the pane that applies on its left; with none (the Level Scene Tester tab, no tab) it
  shows a hidden placeholder with a zero divider, so `MiddlePane` takes the whole width. Showing a different pane
  first disarms the armed palette item (`PaletteSelectionService.clearSelection`), so nothing picked for one kind of
  tab is placed on another; switching between two tabs of the same kind keeps it. The palettes' width is kept across
  a switch to no palettes and back.
- **Tiles palettes.** `level.tile.palette.TileTypePalettePanel` is the shared palette: the typed tiles of one
  `GameContext` grouped by type, greyed off the active layer, `addTile` (ignores a tile of another context), `showTile`
  and `syncEnabledState`. `TilePalettePanel` is the level scene one (`LEVEL_SCENE`, level layers through
  `LevelSceneTabs`); `map.palette.WorldMapTilePalettePanel` the world map one (`kb/world-map-editor.md`, section 8).
  `TilePalettes` holds both: code that changed a tile calls `TilePalettes.showTile` or `addTile` (tile editing,
  enemy creation, `levelobject.create.LevelObjectCreation` for Create Custom Level Object, `WorldMapObjectCreation`),
  and each palette keeps it only when it is of its context.
- **Palette buttons and layers.** `LayerGatedToggleButton` asks its subclass which layer it belongs on through two
  overridable methods, `activateOwningLayer()` (by default through the level `ActiveLayerMenu`) and
  `owningLayerLabel()` (the tooltip). `map.palette.WorldMapTileButton` answers with the world map layer its type
  owns and `WorldMapActiveLayerMenu.activate`, which reports whether a map tab took the layer and re-greys the map
  Tiles palette.
- `runner/GameEditorRunner` shows the window. Once it is built, `GameEditorWindow.init()` calls
  `LastEditedReopener.reopen()` (section 2, "Startup").

## 2. Tabs

- `EditorTabSystem` holds any `BaseEditorTab`. A tab gives its `resolveTitle()` and may override `onClose()`.
  - `addTab` installs the close button and selects the tab; `updateTitle(tab)` (via `tab.updateTabTitle()`) rewrites
    both the tab title and the label beside the close button.
  - `getActiveTab()` / `getActiveTab(Class)` return `Optional`; `getTabs(Class)` lists the tabs of one kind.
  - Closing (`closeTabAt`, also the close button) removes the tab first, then calls `onClose()`.
  - Removing the active tab always fires the change listeners (`removeTabAt` override). Plain `JTabbedPane` does not
    when the next tab slides into the same index, which would leave menus showing the closed tab's state.
- `level.tab.LevelSceneTabs` is the level scene view of the tabs:
  - `getActiveTab()` is the active `LevelSceneEditorTab` or `null` (tester tab, no tab); `hasActiveTab()`.
  - Tracking: a tab holding a stored scene is tracked by scene id, so `open(LevelScene)` focuses it instead of opening
    a second one. `SaveLevelSceneWindow` tracks a tab once its scene is saved. New and imported scenes
    (`openNew`, `openUnsaved`) stay untracked until then. `LevelSceneEditorTab.onClose()` calls `forget`.
  - The tester tab: `GameEngineTesterTab` (title "Level Scene Tester") stops its `TesterSession` in
    `onClose()`; `addTesterTab` / `removeTesterTab`.
  - `addActiveTabListener` and `enableOnlyWhileActive(component)` are how level scene menus and palettes follow the
    active tab.
- `map.tab.WorldMapTabs` is the same for world map tabs (`WorldMapEditorTab`, `kb/world-map-editor.md`).

### Startup (SMB3-99)

Each editor that reopens something is an `EditorStartup` bean: `findLastEdited()` gives an optional `LastEdited`:
when the item was last saved (`updatedAt`) and a way to open it in a tab. `LastEditedReopener.reopen()` opens
every one, in bean order, then selects the tab of the one saved last; on a tie the first wins. The order is
`@Order(1)` `LevelSceneTabs` (the last edited scene), `@Order(2)` `WorldMapTabs` (the last edited map). With only one
stored, that one opens and is selected; with none, nothing opens. `LevelSceneTabs.open` and `WorldMapTabs.open`
return the tab they focused or opened for this.

## 3. Menus

```
File                                 rebuilt on every active-tab change
  Save Level Scene      Ctrl+S       only while a level scene tab is active
  Save Map              Ctrl+S       only while a world map tab is active
  ---
  Settings...
  ---
  Exit
Tiles
  Handle Unresolved...                every stored tile without a type, in the review window (SMB3-79)
Level
  Scene >
    New Level Scene...  Ctrl+N
    Browse Scenes...
    Import from PNG...  Ctrl+I
    ---
    Clear Level Scene   Ctrl+Shift+C   disabled without an active level scene tab
    Set Size...                        disabled without an active level scene tab
    ---
    Active Layer >                     disabled without an active level scene tab
    Layer Visibility >                 disabled without an active level scene tab
    ---
    Test Level Scene    F9             disabled without an active level scene tab; also the toolbar's Run Level
  Objects >
    Edit Interactive > Single Tiled...
    ---
    Enemies > Create from Image...
    ---
    Create Custom...
    ---
    Pipe Portal Linkage
Map
  New Map...            Ctrl+Alt+N
  Browse Maps...
  Import from PNG...    Ctrl+Alt+I
  ---
  Clear Map             Ctrl+Alt+Shift+C   disabled without an active world map tab
  Set Size...                              disabled without an active world map tab
  ---
  Active Layer >                     disabled without an active world map tab
  Layer Visibility >                 disabled without an active world map tab
  ---
  NPCs > Create from Image...
  Levels...                          disabled without an active world map tab
  ---
  Test World Map        Ctrl+Alt+F9  disabled without an active world map tab; also the toolbar's Run Map (F9)
```

- **Rule:** only what the active tab can use is available. File *hides* items that do not apply; Level > Scene
  *disables* them. That is why their click handlers no longer check for a missing tab.
- **File contributions:** an editor adds File items with a `FileMenuContribution` bean (`appliesTo(activeTab)`,
  `getItems()`); `FileMenu` gets them all injected. The level scene one is `LevelSceneFileMenuContribution`
  (Save Level Scene), the world map one `WorldMapFileMenuContribution` (Save Map). The menu is rebuilt on each active-tab change rather than when it opens, so `Ctrl+S` is only
  bound while Save is in the menu.
- **Plugging in another editor** (e.g. world maps): a `BaseEditorTab` subclass, a `FileMenuContribution` for its
  File items, its own root menu in `EditorMenuBar`, a `TestRunTarget` if its tabs can be run (see the toolbar
  below), and an `EditorStartup` if it reopens anything at start.

### Toolbar (SMB3-76)

A bar under the menu bar for the items used most, split into sections by intention. `GameEditorWindow` puts
`toolbar.EditorToolBar` (a `JToolBar`, not floatable) at the top of its content panel, `EditorContentPane` below it.

- **Sections:** each is an `EditorToolBarSection` bean (`getOrder()`, `getTools()`). The bar sorts them by order,
  lowest first, and puts a separator between each; there are no captions. Adding a section means adding one bean.
- **Test Run** (`TestRunSection`, order 0) holds `RunButton`, the only section so far. Planned follow-ups: File
  (Save), Scene (New, Browse, Set Size), Layers (an active-layer selector).
- **Run button:** runs the active tab through the first `TestRunTarget` bean that `handles` it, and takes that
  target's label ("Run Level", "Run Map") and a tooltip with the shortcut ("Run Level (F9)"). With no target for the
  active tab (no tab, a tester tab, any other kind) it reads "Run" and is disabled. It follows every
  active-tab change through `EditorTabSystem.addChangeListener`.
- **Run targets:** `TestRunTarget` (`handles(activeTab)`, `getLabel()`, `run(activeTab)`). The level scene one is
  `level.toolbar.LevelSceneTestRunTarget`, which holds what used to be in `TestLevelSceneMenuItem`: it refuses a
  scene without a rendering starter or a spawn point with a warning, otherwise starts a `LevelSceneTesterSession`.
  Level > Scene > Test Level Scene calls the same target. The world map one is map.toolbar.WorldMapTestRunTarget,
  labelled "Run Map" (SMB3-107): it runs the Start tile check (kb/world-map-editor.md, section 13), then starts a
  WorldMapTesterSession on the map as the tab holds it, saved or not. Map > Test World Map (Ctrl+Alt+F9) calls
  the same target. The run itself is in kb/world-map-runtime.md.
- **F9** (`RunButton.SHORTCUT`) is bound on the Run button with `WHEN_IN_FOCUSED_WINDOW`, so it works anywhere in
  the window. Test Level Scene has it as its accelerator too, which shows it in the menu. Swing hands a window-wide
  key to component bindings before menu bar accelerators, so the button takes F9 and the menu item never runs a
  second time; a disabled button does not take it, and the menu item is disabled then as well.
- **Icon:** `src/main/resources/ui/toolbar/run.png`, a 24 x 24 green play triangle on a transparent background,
  read once when the button is built. Edit the PNG to restyle it; Swing greys it out itself while disabled.

## 4. Level scene size

`level.menu.scene.LevelSceneSizeRules` (the bounds, a `GridSizeRules`), `component.GridSizeDialog` (columns and rows,
shared by New and Set Size), `component.GridResizer` (applies the size or shows the error window). World maps use the
same three with `WorldMapSizeRules` (`kb/world-map-editor.md`, section 7).

- **`component.ResizableGrid`** is what `GridResizer` works on: `getGridSize()`, `findContentCutBy(columns, rows)`,
  `resizeGrid(columns, rows)`, and the shared defaults `isCutBy(cell, columns, rows)`, `emptyTiles` and
  `shiftedTiles` (the bottom-left shift and crop of one layer's grid). `LevelSceneEditorCapabilities` extends it, so
  `LevelSceneEditorTab` is one; `WorldMapEditorTab` is the other. `GridResizer.resize(parent, grid, size, title)`
  does nothing for the current size, shows the refusal (titled "Cannot Resize Scene" here) when something would be
  cut, and resizes otherwise. Until SMB3-100 the error window was `LevelSceneResizeRefusal` and the method
  `resizeScene`.

- **Bounds:** at least the viewport, 16 columns by 15 rows; at most 65535 a side and 1,000,000 tiles in all. The dialog
  refuses anything else and says why. So the widest scene is 65535×15 and the tallest 16×62500.
- **Why the tile cap:** 65535×65535 is about 4.29 billion cells per layer. A saved layer is one flat `int[]` indexed by
  `row * columns + column`, and Java arrays and `int` indexes stop at about 2.1 billion; in memory it would be about
  17 GB per layer, six layers per scene. A million cells is about 24 MB of tile references.
- **New Level Scene...** asks for the size (16×15 filled in) and opens a blank "Untitled Scene" tab with every layer
  (`LevelSceneTabs.openNew` → `LevelSceneEditorTab.newScene(rows, columns)`).
- **Set Size...** starts from the active scene's size. The **bottom-left corner stays fixed**: rows are added or
  removed at the top, columns at the right (`LevelSceneEditorTab.resizeScene`). Every tile row, the spawn point, the
  rendering starter, the card and each pipe portal move down by the rows added (up by the rows removed), so nothing
  moves relative to the ground. The PNG import grid, when the tab has one, gets the same shift and crop.
- **A shrink over content is refused.** `LevelSceneEditorTab.findContentCutBy(columns, rows)` lists every cell in the
  area that would go: non-empty tiles per layer (the card and pipe portal cells count as the NPC layer's), then the
  spawn point (whichever of its two cells are cut) and the rendering starter, a group each. The error window lists them as `col=… row=…`, in the current
  coordinates, in a scrolling list; OK only closes it and the size stays.
  - An imported scene usually has its Air layer filled with the dominant sky tile everywhere
    (`LevelSceneImportRouter`), so shrinking one is refused until those Air tiles are erased.
- **Painting:** `LevelSceneEditorGrid.paintComponent` draws only the cells inside the graphics clip
  (`visibleCells(clip)`), grid lines included, so a large scene repaints as fast as the part on screen.

## 5. Clear Level Scene

Empties every layer and removes the spawn point, the rendering starter, the card and the pipe portals
(`LevelSceneEditorTab.clearScene`). The scene keeps its id, title, description, music, size and tracking, so saving
afterwards overwrites the stored scene. `newScene` still resets both content and identity. Before SMB3-72 Clear also
dropped the id, so saving created a second scene.

### Browse window

Level > Scene > Browse Scenes... and Map > Browse Maps... open the same `component.browse.BrowseWindow<T>` (modal,
"Browse Scenes" / "Browse Maps"): a table of ID, Title, Description and Dimensions, pages of 25 newest first with Load
More while the last page was full, a preview of the selected entry, Open (opens or focuses its tab and closes the
window) and Delete (after a confirmation). A double click on a title or description edits it and saves the entry.

- **`BrowseCatalog<T>`** says what is listed and what the buttons do: `getEntryName()` ("Scene", "Map", used in the
  titles), `findPage`, `open`, `delete`, `save`, `describeSize` and `createPreviewPanel()` (a new
  `BrowsePreviewPanel<T>` per window). `level.browse.LevelSceneCatalog` goes through `LevelSceneService` and
  `LevelSceneTabs` with `LevelScenePreviewPanel`; `map.browse.WorldMapCatalog` through `WorldMapService` and
  `WorldMapTabs` with `WorldMapPreviewPanel`.
- **Entries** are `model.game.TitledEntry` (id, title, description), which `LevelScene` and `WorldMap` implement
  through their Lombok accessors.
- The column indexes and labels of the editable fields are the game enum `component.browse.core.BrowseTableOwner.Field`
  (`LevelScenesTableOwner.Field` in `level.browse.core` until SMB3-100).

## 6. Spawn point and rendering starter

Since SMB3-75 both are virtual objects, like the level completion card and the pipe portals, and there are no
virtual tiles any more: `TileType` keeps only `NULL` (the empty cell) in the `VIRTUAL` category, and the VIRTUAL
palette group, Tiles > Configure Virtual Tiles... and its window are gone.

| `VirtualObjectType` | Colour | Rows x columns | Drawn as |
|---|---|---|---|
| `SPAWN_POINT` | `Color.GREEN` | 2 x 1 | the standing player (`SpawnPointSprite`) under a 4 px border |
| `RENDERING_STARTER` | `Color.BLUE` | 1 x 1 | a 4 px border |

- **One per scene, NPC layer only.** Like the card: a click on the NPC layer places it, placing it again moves it,
  a right-click on one of its cells removes it, and both are hidden with the NPC layer. Another active layer places
  and removes nothing. The palette buttons show the footprint only, no sprite.
- **The spawn point's cells.** The scene stores the spawn point as one cell, the player's upper cell:
  `LevelScenePlayerCapabilities.initializePosition` puts the player's Y at that cell's top edge, and the feet are
  32 px lower. So the box covers the stored cell and the one below it, which is where the player appears at the
  start. A click places the box's lower cell, as for every virtual object, so the stored cell is the clicked row
  minus one, and a click on the top row places nothing. Example: in a 27-row scene with ground on row 25, the
  author clicks row 24 and the scene stores row 23; the player starts on rows 23 and 24, feet on the ground.
- **Bottom-row spawn points are dropped on load.** A stored spawn point on the bottom row has no cell below it.
  `LevelSceneEditorTabFactory.fromScene` drops it (`LevelSceneEditorTab.spawnPointFits`), so Test Level Scene asks
  for a new one, and the next save persists the removal. The game itself still reads whatever is stored.
- **The sprite.** `SpawnPointSprite` reads `sprites/player/mario/level/normal/still.png` (24 x 32 px, the figure
  14 x 27 px on the left), trims it to its opaque pixels, mirrors it, and draws it at `TILE_SCALE`, centred and
  standing on the box's bottom edge. The border is drawn over it.
- **Right-click order** on a cell holding several: the card, the rendering starter, the spawn point, then a pipe
  portal, the order they are drawn top down.
- **Stored tile records.** The old virtual tiles were stored in the tile repository (ids 1 and 2, type by name),
  and a record whose type no longer exists cannot be read. `dev-toolbox/db/delete_virtual_tile_records.py`
  deletes them from Mongo; run it once before starting the editor on this code (see `kb/dev-toolbox.md`).

## 7. Editing tiles (SMB3-79, SMB3-103)

- **Where.** Right click on a Tiles palette tile opens its context menu (`TileContextMenu.forTile`, set on each
  `TileButton` by `TileTypePalettePanel.addTile`, in both Tiles palettes), whose one item, Edit, opens
  `EditTileWindow` for that tile. Left click still arms the tile. Tiles > Handle Unresolved... opens
  `NewTilesReviewWindow` with `TileService.getUnresolvedTiles()`, every stored tile without a type, level scene and
  world map tiles in one list, or says there is none.
- **One form.** `TilePropertiesForm` (ID, Type, Description, the `TileProcessingPanel` pixel editor, Set) serves both
  windows and both contexts. Set is enabled only once a type is chosen. `changes()` hands back a `TileChanges` (type,
  description, the edited pixels). The review window puts its list ("Tiles Without a Type") beside the form and
  closes once the list is empty; the edit window shows the form alone, is modal, and closes on Set.
- **The Type dropdown follows the tile's context.** A tile's context is set when it is imported or created and
  stored with it, so the form needs no choice of its own: `load(tile)` lists `- (none)` and then, by label, the
  non-virtual types whose `context` holds the tile's (`TileType.belongsTo`). A `LEVEL_SCENE` tile (or one with no
  context) gets the level scene types, a `WORLD_MAP` tile the world map types; `OBJECT_INTERACTIVE_SINGLE` and
  `OBJECT_INTERACTIVE_PART` are in both lists. The list is rebuilt only when the context changes from the previous
  tile, which matters in the review window, where tiles of both contexts follow each other. A `WORLD_MAP` tile hides
  the level object association section and its "or" and always opens on Tile properties.
- **One save, dispatched by context.** `TileEditing.save` applies the changes, stores the tile
  (`TileService.updateTile`) and shows it in the palette of its context as it now is (`TilePalettes.showTile`, then
  `TileTypePalettePanel.showTile` in each: out of its old group, which goes if it empties, back in with a fresh button
  under its type). Then it refreshes the open tabs of the tile's context only. A level scene tile refreshes every open
  level scene tab (`refreshTile`, plus `reRouteImportedLayers` for the tabs whose PNG import holds the tile:
  re-routing rebuilds a tab's layers from its import, so it is not run on the others). A world map tile does the same
  on the open world map tabs (`WorldMapEditorTab.refreshTile` and `reRouteImportedLayers`, `kb/world-map-editor.md`,
  section 10). Editing never changes a tile's context. The review window no longer needs the tab it was opened for.
  `TileWindows` opens every window and dialog of tile editing, so the rest can be tested without them.
- **The layer move.** When the new type's owning layer in the tile's context differs from the old type's, each cell
  holding the tile in any other layer is cleared to `NULL_TILE` and the same cell of the new layer gets the tile,
  overwriting what it held. For a level scene tile the layers are `TileType.getLevelSceneLayerOwningType()`, and the
  move runs on every stored scene (`LevelSceneService.moveTile`: each record normalized, rewritten and upserted with
  its `updatedAt` kept, so the scene reopened at start does not change) and on every open scene tab
  (`LevelSceneEditorTab.moveTile`). For a world map tile they are `getWorldMapLayerOwningType()`, and the move runs on
  every stored map (`WorldMapService.moveTile`, same rules) and every open map tab (`WorldMapEditorTab.moveTile`).
  An interactive object on a world map therefore moves by its map layer, never its scene one. Before anything
  changes, the author confirms a message with both layers and the cells changed in saved scenes (or maps) and in open
  tabs (`countTileCellsOutside`); cancelling changes nothing, not even the type. No confirmation when no cell would
  move. A type within the same layer moves nothing; a tile getting its first type moves nothing either, as unresolved
  tiles are never stored in a layer. `TileEditing.LayerMove` holds one move whatever the context.

### Replacing an existing tile

- **Where.** Only the review window (`NewTilesReviewWindow` calls `TilePropertiesForm.showReplacement()`). Its form
  gets a third section after a second "or": Replace an existing tile (`TileReplacementPanel`). The edit window never
  shows it. The window's minimum width grew from 1180 to 1560 px for it.
- **The list** is `TileService.getClassifiedTiles(context)` for the loaded tile's context (`LEVEL_SCENE` when it has
  none), the same tiles the Tiles palette shows: a type, not virtual, not an enemy part, not merged into another
  tile. Each row shows the thumbnail, the type and `#id description`. Replace is enabled once a row is chosen.
- **What Replace does** (`TileEditing.replace`, after a "Replace Tile" confirmation; cancelling changes nothing):
  `TileService.replacePixels(target, source, argbData)` deletes the unresolved tile (`TileRepository.delete`), then
  gives the chosen tile its `sha256` and `originalArgbData`, and its `argbData` from the pixel editor
  (`TileProcessingPanel.getWorkingPixels()`), stored with `TileRepository.updatePixels`. The unresolved tile has no
  `argbData` of its own (imports store only `originalArgbData`), and a tile with a type and no `argbData` is not
  renderable, so the editor's pixels are used: the unresolved tile's pixels, with any transparency the author
  flood-filled in. Type, description and link of the chosen tile stay.
- **Fingerprints.** The service drops both tiles' old `(context, sha256)` entries and records the chosen tile under
  the new one, so a later import of those pixels reuses the chosen tile, and an import of its old pixels makes a new
  tile.
- **What follows.** The palette shows the chosen tile again (`TilePalettes.showTile`). Every open tab of the context
  gets `replaceTile(source, target)`, which puts the chosen tile in the import grid cells that held the deleted one
  and redraws it everywhere; a tab whose import now holds it re-routes its layers. Stored scenes and maps are not
  swept: unresolved tiles are never stored in a layer, and import grids live only in open tabs. The deleted tile
  leaves the review list like a set or linked one.

### Tile context (SMB3-97)

- **Each tile belongs to a level scene or a world map.** `TileRecord.context` / `Tile.context` is a `GameContext`
  (`LEVEL_SCENE` or `WORLD_MAP`), set once when the tile is created and never changed by `updateMetadata`. Records
  stored before the field existed already hold the right value; no migration was run. `NULL_TILE` has none and serves
  both.
- **Who sets it.** The level scene Import from PNG passes `LEVEL_SCENE` to `TileService.importFromImage(image,
  context)`; enemy parts (`createEnemyPartTiles`) and custom level objects (`createCustomTile`) are always
  `LEVEL_SCENE`. The world map import (SMB3-102) passes `WORLD_MAP`.
- **Reuse is per context.** An import, or an enemy part, reuses a stored tile with the same `sha256` only when its
  context matches (`TileService.TileFingerprint`: context plus sha256). A world map tile with the same pixels as a
  level scene tile is a separate tile, so typing one never changes the other.
- **Who reads it.** Each Tiles palette loads `getClassifiedTiles` of its own context (`LEVEL_SCENE` or `WORLD_MAP`)
  and its `addTile` ignores any other, so re-typing a world map tile never puts it in the level scene palette, nor the
  reverse. `getInteractiveSingleTiles()` only returns level scene tiles. Handle Unresolved lists every untyped tile,
  of both contexts. The tile form lists the types of the tile's context (section 7).
- **`TileType.context`.** Each type lists the `GameContext`s it is used in (`belongsTo(context)`): `[LEVEL_SCENE]`,
  `[WORLD_MAP]` for the `MAP_` types, or both for `OBJECT_INTERACTIVE_SINGLE` and `OBJECT_INTERACTIVE_PART`
  (`kb/world-map-editor.md`, section 9). A type outside `LEVEL_SCENE` paints on no level scene layer.

### Linking tiles to level objects (SMB3-80)

- **Many tiles, one object.** A level object (`LevelObjectRecord`) has the id of the tile it was made from. Other
  tiles, such as the same block in another palette or with a few different pixels, can be linked to it through the
  nullable `TileRecord.levelObjectId`. Records stored before the field existed read it as `null`.
- **Lookup.** `LevelObjectService.findByTile` returns the linked record, and falls back to the record with the
  tile's own id when there is no link or the link names a missing record. `findAllByTiles` (used by the collision
  grid) and `getUnclassifiedIds` go through it. A single-tiled object is drawn with the pixels of the tile painted in
  its cell (`LevelObjectRecordCapabilities.toLevelObject(gameEngine, offset, tile)`). Since a link to another tile's
  object merges the tile into that tile (below), the cells show the object's own tile.
- **Resolved.** A tile is unresolved (`Tile.isUnresolved`) when it has neither a type nor a link. A re-import of
  exactly the same pixels reuses the tile by `sha256`, so a linked tile never reaches the review window again, and
  Handle Unresolved skips it.
- **The form.** `TilePropertiesForm` shows the id and the pixel editor, then two sections separated by "or", each
  with a radio button heading it: Tile properties (type, description, Set) and Associate with existing level object
  (`LevelObjectAssociationPanel`: dropdown, description, data table, Save). Only the selected section is enabled. A
  linked tile opens on the second one. A world map tile shows Associate with existing map object instead, when its
  type can be a map object (`kb/world-map-editor.md`, section 17). `TilePropertiesForm.save`
  saves from whichever is active.
- **The dropdown.** `- (none)`, then every single-tiled level object once (`getSingleTiledLevelObjects`, by type
  label, then id). Choosing one shows its description and data, both editable. Left as they are, the button reads
  Link; once either differs (`LevelObjectAssociationPanel.isModified`, data compared as the table's trimmed text), it
  reads Create New and Link. With None it reads Unlink, and is only enabled for a linked tile.
- **Saving** (`TileEditing.associate`). The tile keeps its description and takes the type of the level object's own
  tile, or Interactive Object - Single when that tile has none. Link stores the level object's id in the tile. Create
  New and Link stores a new level object under the tile's own id (the chosen object's type, the edited description
  and data) and links the tile to it; the chosen object is left as it was. If other tiles are linked to the record
  the new one would replace, the author confirms first. The layer move confirmation and everything after it work as
  for Set, and the new level object is only stored once both are confirmed. Set in Tile properties clears a link.

### Linking merges the tile (SMB3-108)

A link to the object of **another** tile (a level object, or a world map object, whose id is that tile's id) merges
the linked tile into the object's tile, in both contexts: the object then has one entry in the Tiles palette, and its
tile is the one every level scene and world map holds. Linking a tile to its own object, Create New and Link (the new
object takes the tile's own id) and Unlink merge nothing. Enemy and NPC part tiles (`ENEMY_PART`) are never linked:
the tile form shows them no object section, in either context (`TileType.canBeWorldMapObject` leaves them out too).

- **The order** (`TileEditing.link`): the info window "Update All References" (`TileWindows.confirmReferenceUpdate`)
  names both tiles and the number of stored level scenes and world maps. Cancel changes nothing and leaves the Edit
  Tile window open. OK saves the link as before: the tile takes the type of the object's tile, and the layer move
  confirmation runs when that type is on another layer (cancelling it also changes nothing). Then `mergeInto`:
  1. `TileWindows.showReferenceUpdate` runs `TileReferenceReplacement.replace` off the event thread, behind a modal
     window that cannot be closed, with a progress bar "N of M level scenes and world maps updated". `replace` goes
     through every stored level scene, then every stored world map (`LevelSceneService.replaceTile`,
     `WorldMapService.replaceTile`), puts the object's tile in every cell of every layer holding the merged tile,
     and saves each one that changed at once, with its `updatedAt` kept.
  2. Every open tab of the tile's context gets the same replacement, its import grid included (`replaceTile` on
     `LevelSceneEditorCapabilities` and `WorldMapLayerCapabilities`), so a later save of the tab does not bring the
     merged tile back.
  3. Tiles linked to the merged tile are linked to the object's tile instead.
- **The merged tile is kept, hidden.** Its record stays, linked to the object (`TileService.findMergeTarget`: a link to
  another tile of the same context). It leaves the Tiles palettes (`getClassifiedTiles`, `TileTypePalettePanel.addTile`),
  and an import whose cell has its pixels gets the object's tile (`importFromImage`), so a new import of the same art
  lands on the object straight away. Deleting it instead would have made that import create a fresh untyped tile.
- **The look.** Cells that showed the merged tile show the object's tile, with its pixels; the merged tile's own
  pixels, and edits made to them in the Edit Tile window, are no longer shown anywhere.
- **Links made before.** `dev-toolbox/db/merge_linked_tiles.py` merged them once in the Mongo database (SMB3-108: tile
  1132 into 1095, no cell to change; tile 1170 into the Dancing Bush tile 1223, 47 cells of "World 1 Map: Grass
  Land"). The backup is `~/smb3-db-backups/worldMaps-merge-20261206-191005.json`.
- **Tests**: `TileEditingTest` (cancel, the confirmed merge and its order, a world map merge taking the object tile's
  type, a link to the tile's own object, the message), `TileServiceMergeTest`, `TileReferenceReplacementTest`,
  `LevelSceneServiceTileMoveTest.replacingRewritesEveryLayer`, `WorldMapServiceTest.replacingRewritesEveryLayer`,
  `LevelSceneEditorTabTileMoveTest.replacingRewritesEveryLayerAndTheImport`, `WorldMapEditorTabTest.aTileIsReplacedEverywhere`.

## 8. Enemies and objects on the grid (SMB3-83, SMB3-84)

Since SMB3-84 an enemy is not stamped into the NPC layer as part tiles. It is an **enemy placement** in the NPC
layer's own list (section 9). Interactive objects are still tiles of the Interactive Objects layer.

### Removing an enemy

- **A right click inside an enemy's box removes that enemy** (`LevelSceneEditorTab.eraseAt` -> `removeEnemyAt`, NPC
  layer only, after the virtual objects). The box is the stamp's whole grid, empty parts included, around the
  placement's pixel (`EnemyCapabilities.boundsOf`). Where boxes overlap, the topmost (last placed) goes first.
- A right click away from any enemy clears the NPC layer cell under it, as for any layer. Removing the selected enemy
  drops the selection.
- Before SMB3-84 the enemy was resolved back from its part tiles (`findPlacementHolding`, shared-part ties, orphan
  parts). All of that went with the part tiles.
### Hover preview

`PlacementPreview`, owned by `LevelSceneEditorGrid`. While a palette item is selected, the item is drawn at 50%
alpha (`AlphaComposite.SRC_OVER`) on the cell under the pointer, exactly where a left click would place it:

| Selected | Shown | Layer |
|---|---|---|
| Tile | the tile on the cell | only one it `isPaintableOn` |
| Enemy | the assembled stamp (`EnemyImages`, one image per stamp), on the pixel a click would place it (section 9) | NPC |
| Spawn point | the sprite and green border on the cell and the one above; nothing on the top row | NPC |
| Pipe portal | the red border, the cell as its lower-left one (top row `y - rows + 1`) | NPC |
| Card, rendering starter | the yellow / blue border on the cell | NPC |

- Nothing shows outside the scene, while the active layer is hidden, or once the pointer has left the grid
  (`mouseExited`). It is painted after the virtual objects and clipped to the scene.
- **Repaints:** `refreshPreview()` repaints the union of the area last painted and the new one, only. It runs when
  the hovered cell changes, or with an enemy armed the pixel it would go on (`mouseMoved`, `mouseDragged`,
  `mousePressed`), when the selection changes
  (`PaletteSelectionService.addSelectionListener`, registered by the tab in `init` and removed in `onClose`), and when
  the active layer changes (`LevelSceneEditorTab.setActiveLayer`). Moving inside one cell repaints nothing.

### Overlapping objects are refused

- **Objects:** enemies, by their rendering starter part only (`EnemyCapabilities.renderingStarterBoundsOf`: the
  16 x 16 px box at the placement's pixel), on the NPC layer; and interactive objects
  (`TileType.isInteractiveObject`: `OBJECT_INTERACTIVE_SINGLE` / `_PART`), one cell each, on the Interactive Objects
  layer. A multi-tiled level object will block with its whole footprint once it can be placed. An enemy's other parts
  block nothing and may overlap other enemies and tiles; selecting, removing and the selection border still use the
  enemy's whole box (`boundsOf`).
- **The rule:** anything placed on one of those two layers is refused when its box overlaps an object of that layer
  by at least one level pixel (`PixelAreaCapabilities.refusesOverlap`, on `PixelArea`s). That covers an enemy
  placed on a cell or a pixel (its rendering starter), a tile painted on either layer (its cell), and a nudge of the
  selected enemy (section 9), which ignores the enemy being moved. Boxes that only touch do not overlap. To replace
  an object, remove it first with a right click.
- **Not objects:** Air, the decoration layers and Static Environment still overwrite. Virtual objects keep their own
  rules (one per scene, `PipePortalPlacementRules`).
- **Feedback** (`BlockerFlash`): a 4 px border of black and yellow diagonal stripes (a `TexturePaint`, 4 px stripes)
  just inside each blocker's box (an enemy's rendering starter, also when a stamp rule such as the Goomba pipe's
  refuses it), painted last. On for 250 ms, off for 250 ms, for 2 seconds, driven by a
  `javax.swing.Timer`; the blink state is read off the clock, so it stays exact whatever the timer's lag. A new
  refusal adds its blockers and restarts the 2 seconds.
- **Gestures:** `mousePressed` starts a gesture, and so does every nudge key. Within it, each blocker blinks at most
  once, and an object placed during the gesture (`LevelSceneEditorGrid.notePlacement`) never blinks: dragging an
  enemy across the grid is refused where it would overlap the copies just placed, without flashing them.
- **Shared with the world map (SMB3-104):** `BlockerFlash`, `EnemyImages` and the drawing of placed enemies and of
  the selected one's border (`EnemyPlacementDrawing`) are used by `WorldMapEditorGrid` too; both grids are an
  `EnemyPlacementGrid` (`refusePlacement`, `notePlacement`, `repaint`). On a map only NPCs block NPCs. The hover
  preview (`PlacementPreview`) stays level scene only; the map grid draws its armed NPC or tile itself
  (`kb/world-map-editor.md`, section 12).

## 9. Enemy placements (SMB3-84)

**Shared with the world map (SMB3-104):** placing, selecting, removing and nudging a placement, the overlap and
stamp rule refusals and the status notes live in `ui.editor.component.EnemyPlacementCapabilities`, which the level
scene's `EnemyStampCapabilities` and `WorldMapEditorTab` both implement. Each tab says where its placements are
(`findEnemyPlacements`), when its NPC layer is active, what is off its grid (`isOffTheGrid`) and which grid blinks;
the level scene adds the stamp rules against the static environment (`allowsApplication`, the Goomba pipe below) and
its layer-wide overlap rule (section 8). A map NPC is always placed on the cell and moves a cell at a time
(`kb/world-map-editor.md`, section 12). The Enemies palette and the map NPC palette share `EnemyStampPalettePanel`,
each listing the stamps of its context (`EnemyType.context`).

An enemy is stored as an `EnemyPlacement`: its stamp id and the level pixel where the top-left of its rendering
starter part is (`x`, `y`). Its cell is that pixel divided by 16 (`rendererCell`), and `offsetInCell` is how many
pixels into the cell it sits. There is no snapping and no landing: the author decides where an enemy starts, to the
pixel, and the game spawns it exactly there (`kb/dynamic-entities.md`, "Enemy placements in pixels").

- **Storage:** the NPC layer's `LevelSceneLayer.enemyPlacements`, saved as `LevelSceneLayerData.enemyPlacements`
  (`EnemyPlacementRecord`: `stampId`, `x`, `y`) next to the layer's `tileIds`, in Mongo and Nitrite alike. The
  normalizer keeps the list, an empty one for every layer without enemies. A placement whose stamp is gone or
  unusable is kept in the scene but not drawn, and the game skips it with a warning.
- **Placing:** with an enemy armed, the preview and a left click follow the pointer to the level pixel: the pointer
  sits in the middle of the rendering starter part, so its top-left is the pointer's level pixel minus 8 on each
  axis (`LevelSceneEditorGrid.enemyPixelUnder`, `LevelSceneEditorTab.paintTile(cell, enemyPixel)`). Holding Ctrl
  snaps it to the cell instead: rendering starter on the cell's top-left pixel (`EnemyCapabilities.placedAt`), which
  is where the original game's object data puts enemies. The status bar shows the pixel a click would use. The new
  enemy is selected. Refused over another enemy (section 8), or when its rendering starter would be off the scene.
- **Selecting:** a left press on the NPC layer selects the topmost enemy whose box holds the pressed pixel, or drops
  the selection on an empty pixel; on another layer nothing is selected. The selected enemy gets a cyan 4 px border
  (`LevelSceneEditorGrid.SELECTED_ENEMY`), and the status bar shows its pixel position. Escape drops the selection.
- **Nudging:** with an enemy selected and the grid focused (a press focuses it), the arrow keys move it 1 level pixel,
  4 with Shift (`LevelSceneEditorTab.nudgeSelectedEnemy`). It can cross cells. A nudge is refused when its rendering
  starter would leave the scene, or its rendering starter would overlap another enemy's (which blinks). With nothing selected the
  arrow keys are left to the scroll pane (the key actions are disabled).
- **Drawing:** the NPC layer's tiles are drawn as before, then each enemy as one assembled image at its pixel box
  times `TILE_SCALE` (`EnemyImages` keeps one image per stamp instance; a re-saved stamp is a new instance). Only the
  enemies whose box meets the repainted area are drawn.
- **Scene edits:** a resize moves the enemies down by the rows added at the top (up by the rows removed), like every
  other object, and drops those whose rendering starter falls outside. `findContentCutBy` reports an enemy by its
  rendering starter cell, in the NPC layer's group. Clear Level Scene removes them. Re-routing an imported scene keeps
  them.
- **Existing scenes:** scenes saved before SMB3-84 hold their enemies as `ENEMY_PART` tiles in the NPC layer, which
  no longer spawn anything. `dev-toolbox/db/clear_npc_enemy_tiles.py` backs the scenes up and clears those tiles; the
  enemies are then placed again (`kb/dev-toolbox.md`).
### Editing an enemy

Right click an entry of the Enemies palette for its menu (`EnemyContextMenu`, Edit only, as the Tiles palette has).
Edit opens `EditEnemyWindow`, a modal window showing the enemy's parts magnified 8 times (`EnemyTilesGridPanel`, the
grid the PNG import uses), with two tools picked by radio button:

- **Rendering starter:** a click on a part makes it the one the enemy is anchored by, as in the import.
- **Pixel remover:** works like the tile form's pixel editor (`TileProcessingPanel`): a click makes the sprite pixel
  under the pointer fully transparent (ARGB 0), and with it every pixel of the same colour joined to it up, down,
  left or right (`EnemyTilesGridPanel.removePixelAt`, a flood fill). The area runs on across the part edges, as the
  enemy is one picture. A click on a transparent pixel (alpha 0) does nothing, and a drag no longer clears. The
  window edits copies, one per tile (`EnemyStampEditing.editablePixelsOf`): cells holding the same tile share one, so
  a pixel cleared in one shows in all. Empty parts have nothing to clear.

Cancel discards everything. Save (`EnemyStampEditing.save`):

- Each part whose pixels changed gets them as its tile's `argbData` (`TileService.updateTile`); the imported
  `originalArgbData`, and with it the sha256 the import de-duplicates on, are kept.
- Parts are shared tiles: when another enemy uses a changed part, the author is warned with that enemy's name and
  must confirm (`EnemyWindows.confirmSharedParts`); declined, nothing is saved and the window stays open.
- The stamp is stored again as a new `EnemyStamp` instance with the new rendering starter
  (`EnemyStampService.upsert`), and its palette entry shows and arms the new copy (`EnemyButton.show`). Enemies sharing
  a changed part get their entry redrawn. Every open tab redraws the changed tiles and all enemy images
  (`LevelSceneEditorGrid.invalidateTile`).
- A new rendering starter does not move placed enemies: a placement is the pixel of the rendering starter, so the
  enemy's picture is drawn around the new part from then on. In game the enemy's sprite still starts on that pixel.

### Goomba pipe placement (SMB3-87)

`EnemyType.GOOMBA_PIPE_RIGHT` ("Goomba dispensed by pipe (from left to right)") is the stamp for the invisible Goomba
dispenser (`kb/dynamic-entities.md`, "Goomba pipe"). Its stamp is 2 rows high; the author picks its parts from an
image like any enemy, and in game they are a marker only. It sends its Goombas to the right, whatever the terrain.

- **On the grid, not on a pixel:** `EnemyType.isPlacedOnTheGrid()`. With a Goomba pipe armed, the preview and a click
  snap to the cell under the pointer, as with Ctrl held for other enemies. The dispenser works on its cell, and the
  rules below are about cells, so a pixel offset would mean nothing.
- **Rules** (`EnemyApplicationRules.validateApplication`, implemented by `EnemyStamp`, against the static environment
  tiles). Every other type passes. For a Goomba pipe, with its rendering starter on cell (x, y):
  1. the placement is exactly on the cell (offset 0, 0);
  2. (x - 1, y) or (x + 1, y) is a `PIPE_TERMINATION_PART` tile: the stamp sits beside a pipe's lip, either cell of
     it, on either side;
  3. (x, y) is not a `PIPE_BODY_PART` tile.
  No pipe portal is needed: the pipes Goombas come out of are usually not enterable.
- **Where the Goombas come out:** from the cell left of the rendering starter, which for a pipe opening to the right is
  its lip, as in the original game (the original stores the dispenser on the lip cell itself). The rules also accept
  a stamp left of a lip; there the Goombas come out of the cell further left and walk towards the pipe. A
  left-dispensing type would be needed for pipes opening to the left.
- **Refusal:** nothing is written and the stamp's would-be rendering starter blinks, through the same `BlockerFlash`
  as overlap refusals (section 8), checked before the overlap rule. In one press and drag a box blinks once, so
  dragging over the same refused cell blinks it once. Nudging a placed Goomba pipe is always refused (rule 1), with its
  would-be rendering starter blinking. The blink does not say which rule failed.
- `BlockerFlash` takes pixel boxes and knows nothing of the reason. Since SMB3-83 came first, it was built there and is
  reused here, reached through `LevelSceneEditorGrid.refusePlacement`. Pipe portals keep their modal warning.
- **Renamed during SMB3-87:** the type was first called `GOOMBA_PIPE`, with a rule requiring a vertical pipe portal on
  the lip and a direction read from the pipe body. A stamp saved under the old name needs its `enemyType` updated.
## 10. Known gaps

- An enemy part shown in the Tiles palette (parts are added there when an enemy is created in the session) keeps
  its old thumbnail after its pixels are cleared, until the editor restarts.
- Test Level Scene can start a second tester session while one runs, by switching back to a level scene tab; the
  editor then holds two tester tabs' worth of state (`LevelSceneTabs` keeps only the last tester tab).
- Growing a scene leaves the new Air cells empty; it does not extend an imported scene's sky.
- A right-button drag probably paints instead of erasing: `MouseEvent.getButton()` is normally `NOBUTTON` during a
  drag (`SwingUtilities.isRightMouseButton(e)` would fix it). A right click only erases while a palette item is
  selected (`handle` returns early). Both noted on SMB3-83, not verified at runtime.
