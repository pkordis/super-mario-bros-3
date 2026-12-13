<!-- World map editor -->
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
