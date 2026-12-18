<!-- World map editor -->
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
- **The Objects palette** (SMB3-121, third tab, `map.palette.WorldMapItemPalettePanel`): the onboarded inventory items,
  each with its picture; right click Edit... opens `InventoryItemWindow`. Nothing is placed from it. See
  `kb/inventory.md`, section 5, and Map > Import Item from PNG... there.
