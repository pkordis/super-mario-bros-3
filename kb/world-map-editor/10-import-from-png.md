<!-- World map editor -->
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
