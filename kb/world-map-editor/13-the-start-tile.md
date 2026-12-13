<!-- World map editor -->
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
