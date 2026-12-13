<!-- World map editor -->
## 2. The domain model

`game.map.WorldMap`: `id` (a random UUID until stored), `number` (the world, SMB3-111), `title`, `description`,
`dimensions` (`model.game.WorldMapDimensions`, columns and rows), `updatedAt`, `backgroundMusic` and `layers`, an
`EnumMap` from `WorldMapLayerType` to `WorldMap.WorldMapLayer` (`getLayer(type)`). A layer has its `type`, `visible`, a
`Tile[rows][columns]` grid and its `enemyPlacements` (`EnemyPlacement`, used by the Active Map Objects layer from
SMB3-104).

Unlike `LevelScene`, which has one field per layer, the layers sit in a map keyed by type, so code walks
`WorldMapLayerType.values()` instead of switching over the layers.
