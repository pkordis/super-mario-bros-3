<!-- World map editor -->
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
