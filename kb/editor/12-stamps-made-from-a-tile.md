<!-- Game editor -->
## 12. Stamps made from a tile (SMB3-131)

A Tiles palette tile can become an enemy, an object or a map NPC, built from the tile's own pixels instead of a PNG.

- **The menu** (`TileContextMenu`, below Edit and Replace With...): a level scene tile offers **Create Enemy from
  Tile...** and **Create Object from Tile...**, a world map tile **Create NPC from Tile...**. A level object tile
  (`OBJECT_INTERACTIVE_SINGLE`) also offers **Create Variant...** (`kb/color-variants.md`, "Create Variant"). Only from the palettes,
  not from a tile on the grid.
- **The window** is the one Create from Image opens (`CreateEnemyFromImageWindow` with the tile's context, or
  `CreateObjectFromImageWindow`), given `tile.toImage()`. A level scene stamp gets its color variant from the
  window's drop-down (`kb/color-variants.md`). The part tile it stores is the source tile itself, found by
  its pixels (`TileService.createEnemyPartTiles`). `whenCreated` hands the saved stamp to `TileStampCreation`.
- **Once saved** (`TileStampCreation.standFor`):
  - the tile record keeps the stamp: `Tile.replacedByEnemyStampId` or `replacedByObjectStampId`
    (`TileService.markReplacedByStamp`, `TileRepository.updateReplacedByStamp`). The record stays in the database
    as a placeholder; `isReplacedByAStamp` keeps it out of the palettes (`getClassifiedTiles`,
    `TileTypePalettePanel.addTile`).
  - every stored area of the tile's context changes (`TileReferenceReplacement.replaceWithStamp`): in each level
    scene (`LevelSceneService.replaceTileWithStamp`) or world map (`WorldMapService.replaceTileWithNpc`) every cell
    holding the tile, on any layer, is emptied, and the stamp is placed at that cell on the NPC layer (level scene:
    an enemy at the cell's top-left pixel, or an object on the cell) or on Active Map Objects (map), unless the same
    placement is already there. No confirmation is asked and no backup is made.
  - every open tab of that context does the same (`ObjectPlacementCapabilities.replaceTileWithItsStamp`,
    `WorldMapLayerCapabilities.replaceTileWithItsNpc`); the tab's import grid keeps the tile.
  - the palettes drop the tile, and a message says how many saved cells changed.
- **Later imports.** `importFromImage` still finds the tile by its pixels. `LevelSceneImportRouter` and
  `WorldMapImportRouter` route it as its stamp: no layer gets the tile, the NPC layer (or Active Map Objects) gets the
  placement. A re-route keeps the tab's own placements and adds the imported ones it lacks.
- The stamps made this way are one tile, their rendering starter that tile, so a placement on the cell is exact.
- Tests: `TileContextMenuTest`, `TileStampCreationTest`, `LevelSceneServiceTileStampTest`,
  `WorldMapServiceTileNpcTest`, `LevelSceneImportRouterStampTest`, `WorldMapImportRouterTest`,
  `WorldMapEditorTabTileNpcTest`, `TilePalettePanelShowTileTest`.
