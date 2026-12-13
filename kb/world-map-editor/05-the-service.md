<!-- World map editor -->
## 5. The service

`service.WorldMapService` (implements `WorldMapConverter`, tiles from `TileService`):

- `save(worldMap)`: refuses a background music that is not a looping `WORLD_MAP` track (`isWorldMapMusic`; none is
  allowed) with an `IllegalArgumentException`, stores the normalized record with `updatedAt` set to now, and sets the
  same `updatedAt` on the map.
- `findLastEdited`, `findPage`, `findById`, `findTitlesById`, `delete`: through the repository, records converted to
  maps.
- `countTileCellsOutside(tileId, target)` / `moveTile(tileId, target)`: the world map half of the tile layer move
  (`kb/editor.md`, section 7). In every stored map each cell holding the tile in another layer is cleared and the same
  cell of `target` gets it; a changed map is saved with its `updatedAt` kept, so the map reopened at start does not
  change. Counting saves nothing. Tile editing calls both for a world map tile (section 11).
