<!-- World map editor -->
## 3. The record

`model.repository.WorldMapRecord`, `@Entity("worldMaps")`: `id`, `number`, `title`, `description`, `rows`, `columns`,
`updatedAt`, `backgroundMusic` (stored by name) and `layers`, a `Map<String, WorldMapLayerData>` keyed by the layer
type's name. A `WorldMapLayerData` holds its `type`, a flat `int[] tileIds` indexed `row * columns + column`, and
`enemyPlacements` (`EnemyPlacementRecord`: stamp id, pixel x and y).

- **Normalized** (`util.normalizer.WorldMapRecordNormalizer`): the stored record always has every layer, each with a
  full `rows * columns` array (`NULL_TILE`, id 0, in empty cells) and a placement list, empty where there is none.
  The normalized record is a copy that shares no array or list with the one given.
- **Converted** (`util.converter.WorldMapConverter`): a missing layer, row or cell, and a tile id that no longer
  resolves, becomes `NULL_TILE`, so the editor always gets full grids. Layers come back visible. Writing a map
  normalizes the record it builds and keeps the map's `updatedAt`.
