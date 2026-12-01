# World map editor

How world maps are stored and edited (epic SMB3-96). This file grows with each ticket of the epic; so far it holds
the persistence (SMB3-98). The editor shell the world map tabs plug into is described in `kb/editor.md`.

Classes use a `WorldMap` prefix, never `Map`, so they never clash with `java.util.Map`. Menus and titles say "Map".

---

## 1. Layers

`enumeration.WorldMapLayerType`, a game enum (`kb/game-enums.md`) whose order and label live in
`game-enums/house.x1337.app.smb3.enumeration.WorldMapLayerType.json`:

| Constant | Order | Label |
|---|---|---|
| `BACKGROUND` | 0 | Background |
| `DECORATIONS` | 1 | Decorations |
| `PATHS_AND_LEVELS` | 2 | Paths and Levels |
| `NON_PLAYABLE_CHARACTERS` | 3 | Non-Playable Characters (NPCs) |

`getZ()` is the order times `Z_STEP_BETWEEN_LAYERS`, as for `LevelSceneLayerType`.

## 2. The domain model

`game.map.WorldMap`: `id` (a random UUID until stored), `title`, `description`, `dimensions`
(`model.game.WorldMapDimensions`, columns and rows), `updatedAt`, `backgroundMusic` and `layers`, an `EnumMap` from
`WorldMapLayerType` to `WorldMap.WorldMapLayer` (`getLayer(type)`). A layer has its `type`, `visible`, a
`Tile[rows][columns]` grid and its `enemyPlacements` (`EnemyPlacement`, used by the NPC layer from SMB3-104).

Unlike `LevelScene`, which has one field per layer, the layers sit in a map keyed by type, so code walks
`WorldMapLayerType.values()` instead of switching over the layers.

## 3. The record

`model.repository.WorldMapRecord`, `@Entity("worldMaps")`: `id`, `title`, `description`, `rows`, `columns`,
`updatedAt`, `backgroundMusic` (stored by name) and `layers`, a `Map<String, WorldMapLayerData>` keyed by the layer
type's name. A `WorldMapLayerData` holds its `type`, a flat `int[] tileIds` indexed `row * columns + column`, and
`enemyPlacements` (`EnemyPlacementRecord`: stamp id, pixel x and y).

- **Normalized** (`util.normalizer.WorldMapRecordNormalizer`): the stored record always has every layer, each with a
  full `rows * columns` array (`NULL_TILE`, id 0, in empty cells) and a placement list, empty where there is none.
  The normalized record is a copy that shares no array or list with the one given.
- **Converted** (`util.converter.WorldMapConverter`): a missing layer, row or cell, and a tile id that no longer
  resolves, becomes `NULL_TILE`, so the editor always gets full grids. Layers come back visible. Writing a map
  normalizes the record it builds and keeps the map's `updatedAt`.

## 4. Repositories

`repository.WorldMapRepository` has the operations of `LevelSceneRepository`: `findPage(offset, pageSize)` (newest
`updatedAt` first), `findTitlesById`, `findById`, `findLastEdited` (latest `updatedAt`), `delete`, `upsert`.

| Provider (`db.provider`) | Class | Storage |
|---|---|---|
| `NITRITE` (default) | `NitriteWorldMapRepository` | `ObjectRepository<WorldMapRecord>` from `NitriteConfig` |
| `MONGO_DB` | `MongoWorldMapRepository` | collection `spring.data.mongodb.collection.world-maps` (`worldMaps`), `WorldMapRecord` and `WorldMapLayerData` registered with the POJO codec in `MongoDBConfig` |

Nitrite cannot project an object repository, so its `findTitlesById` reads every map whole; Mongo reads the titles
only. Only the Nitrite repository has tests (an in-memory database with the production Jackson mapper); the Mongo one
mirrors `MongoLevelSceneRepository`.

## 5. The service

`service.WorldMapService` (implements `WorldMapConverter`, tiles from `TileService`):

- `save(worldMap)`: refuses a background music that is not a looping `MAP` track (`isWorldMapMusic`; none is
  allowed) with an `IllegalArgumentException`, stores the normalized record with `updatedAt` set to now, and sets the
  same `updatedAt` on the map.
- `findLastEdited`, `findPage`, `findById`, `findTitlesById`, `delete`: through the repository, records converted to
  maps.
- `countTileCellsOutside(tileId, target)` / `moveTile(tileId, target)`: the world map half of the tile layer move
  (`kb/editor.md`, section 7). In every stored map each cell holding the tile in another layer is cleared and the same
  cell of `target` gets it; a changed map is saved with its `updatedAt` kept, so the map reopened at start does not
  change. Counting saves nothing. Wiring it into tile editing is SMB3-103.

## 6. Tests

`NitriteWorldMapRepositoryTest`, `WorldMapConverterTest` (the converter and the normalizer), `WorldMapServiceTest`,
and `WorldMapLayerType` in `GameEnumHydratorTest`.
