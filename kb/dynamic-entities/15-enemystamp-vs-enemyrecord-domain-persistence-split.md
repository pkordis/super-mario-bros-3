<!-- Strategy: dynamic / self-driven entities (items, enemies, projectiles) -->
## `EnemyStamp` vs `EnemyRecord` — domain/persistence split (added 2026-09)

`EnemyRecord` used to be passed all the way up into the editor UI and the runtime spawner, with its
behaviour (`isWellFormed`, `tileIdAt`, `renderingStarterTileId`) living on the persistence entity. Now it
follows the project's existing `Tile`/`TileRecord` shape:

| | type | package | holds |
|---|---|---|---|
| domain | **`EnemyStamp`** — `@Data @Builder @Prototype @NoArgsConstructor @AllArgsConstructor` | `model.game.enemy` | `Tile[][] tiles` — **resolved tiles**, not ids |
| behaviour | **`EnemyCapabilities`** (`sealed … permits Enemy`) | `model.game.enemy` | `getRows`/`getColumns` (derived), `tileAt`, `renderingStarterTile(Id)`, `containsTile`, `isWellFormed`, `getName` |
| persistence | **`EnemyRecord`** — `@Entity("enemies")`, `Serializable`, `@Id` | `model.repository` | `int[] tileIds` + `rows`/`columns`, no behaviour |
| conversion | **`EnemyConverter extends TilesExtractor`** | `util.converter` | `toEnemy`, `toEnemyRecord`, `toTileGrid` |

`Enemy.id` defaults to a random UUID via `@Builder.Default`, as `LevelScene.id` does.

### Tiles, not tile ids (revised 2026-09)

`EnemyStamp` holds `Tile[][]`, exactly as `LevelScene.LevelSceneLayer` holds `Tile[][]` while its stored
`LevelSceneLayerData` holds a flat `int[] tileIds`. `rows`/`columns` are **not stored on the domain
model** — they are the grid's own shape, derived in `EnemyCapabilities`, so they cannot desync.

Conversion is asymmetric, which is why it is a converter rather than a method on either model:
- **down** needs only the grid → `TilesExtractor.extractTileIds(Tile[][])` (reused, not reimplemented);
- **up** needs a `TilesProvider` to turn each id back into a tile → `toTileGrid(tileIds, rows, columns)`,
  filling unknown/short ids with `NULL_TILE` exactly as `toLevelSceneLayer` does.

`EnemyService implements EnemyConverter` and overrides `getTilesProvider()` to return `TileService` —
identical to `LevelSceneService`. `CreateEnemyFromImageWindow` calls `enemyStampService.toTileGrid(...)` to turn
the ids from `TileService.createEnemyPartTiles` into the new enemy's grid.

**What this deleted:** `EnemyTilesAssembler.resolveTiles` and its `TileService` dependency (the enemy
already carries its tiles), and the assembler dependency inside `EnemyLevelSceneGridStamper` — both now
read `enemy.tileAt(row, column)`. `EnemyRecordCapabilities` is gone too, since the up-conversion needs a
provider. `EnemyService.isEnemyPartTile` is now `enemy.containsTile(tileId)` instead of streaming a flat
`int[]`.

**Test-fixture trap:** `NULL_TILE.getId()` is **0**, and `toTileGrid` looks the fill tile up by that id.
A test provider that registers a stub under id `0` will have it returned instead of `NULL_TILE`, and
`isSameAs(NULL_TILE)` fails. `EnemyConverterTest` deliberately starts its ids at 1.

**`EnemyStampService` is the conversion boundary** (same role as `TileService` / `LevelSceneService`): it
caches `Map<String, Enemy>`, converts on the way in (`toEnemy(record)`) and back down on save
(`toEnemyRecord(enemy)`). `EnemyRecord` is now confined to: the repository interface + its Mongo/Nitrite
implementations, the two DB configs, and `EnemyConverter`. Nothing in `ui.*`, `game.*` or the service API
mentions it.

Knock-on renames: `EnemyButton.fromRecord` → `fromEnemy`, `EnemyButton.getEnemyRecord()` → `getEnemy()`.
`EnemiesPalettePanel`'s private `resolveName(record)` was dropped in favour of `Enemy.getName()`, since
the description-or-type-label fallback is domain behaviour.

Tests: `EnemyRecordTest` was split into `model/game/enemy/EnemyTest` (grid addressing, derived extent,
well-formedness incl. a ragged grid, naming, `containsTile`),
`util/converter/EnemyConverterTest` (id→tile resolution, `NULL_TILE` fill, short-id padding, **record →
`EnemyStamp` → record round-trip**) and `ui/editor/level/enemy/create/EnemyTilesGridPanelTest` (the anchor
default), which had been conflated in one class. Suite: 113 tests green.

---
