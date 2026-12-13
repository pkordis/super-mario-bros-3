<!-- Game editor — Knowledge Base -->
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
  rendering starter, the card and each portal move down by the rows added (up by the rows removed), so nothing
  moves relative to the ground. The PNG import grid, when the tab has one, gets the same shift and crop.
- **A shrink over content is refused.** `LevelSceneEditorTab.findContentCutBy(columns, rows)` lists every cell in the
  area that would go: non-empty tiles per layer (the card and portal cells count as the NPC layer's), then the
  spawn point (whichever of its two cells are cut) and the rendering starter, a group each. The error window lists them as `col=… row=…`, in the current
  coordinates, in a scrolling list; OK only closes it and the size stays.
  - An imported scene usually has its Air layer filled with the dominant sky tile everywhere
    (`LevelSceneImportRouter`), so shrinking one is refused until those Air tiles are erased.
- **Painting:** `LevelSceneEditorGrid.paintComponent` draws only the cells inside the graphics clip
  (`visibleCells(clip)`), grid lines included, so a large scene repaints as fast as the part on screen.
