<!-- Game editor — Knowledge Base -->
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
