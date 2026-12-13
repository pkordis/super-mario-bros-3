<!-- World map editor -->
## 9. World map tile types (SMB3-102)

`TileType.context` is the list of `GameContext`s a type is used in (`belongsTo(context)`). A type in `WORLD_MAP`
owns one `worldMapLayerOwningType`; a type outside it owns none. A type in `LEVEL_SCENE` owns a
`levelSceneLayerOwningType` (except `NULL`); a type outside it owns none and paints on no level scene layer
(`isPaintableOn` is `false`), so even a level scene tile given one by mistake cannot be painted into a scene
(`TileTypeGameContextTest`).

- **World map only types**: the constants with a `MAP_` prefix, context `[WORLD_MAP]`, category `NON_COLLIDING`
  except `MAP_LOCK_GATE` (`COLLIDING`).
- **Both contexts**: `OBJECT_INTERACTIVE_SINGLE` and `OBJECT_INTERACTIVE_PART`, context `[LEVEL_SCENE, WORLD_MAP]`.
  They own `INTERACTIVE_OBJECTS` in a level scene and `ACTIVE_MAP_OBJECTS` on a world map. Since SMB3-104, `ENEMY_PART`
  too: `NON_PLAYABLE_CHARACTERS` in a level scene, `ACTIVE_MAP_OBJECTS` on a world map (the parts of map NPCs,
  section 12).
- **Every other type** is `[LEVEL_SCENE]`.

A first list, to adjust while World 1 is imported:

| Layer | Types (label) |
|---|---|
| Background | `MAP_LAND` (Land), `MAP_WATER` (Water) |
| Decorations | `MAP_BUSH_TREE` (Bush / Tree), `MAP_ROCK` (Rock), `MAP_RIVER` (River), `MAP_BORDER` (Border) |
| Paths and Levels | `MAP_PATH` (Path), `MAP_LEVEL` (Level Panel), `MAP_FORTRESS` (Fortress), `MAP_CASTLE` (Castle), `MAP_TOAD_HOUSE` (Toad House), `MAP_SPADE_PANEL` (Spade Panel), `MAP_START` (Start), `MAP_BRIDGE` (Bridge), `MAP_PIPE` (Pipe) |
| Active Map Objects | `MAP_LOCK_GATE` (Lock / Gate), `OBJECT_INTERACTIVE_SINGLE`, `OBJECT_INTERACTIVE_PART`, `ENEMY_PART` |

- **NPCs are stamps**, placed on the Active Map Objects layer (section 12). NPC pixels in an imported image stay
  untyped or are typed as background, and the import places no NPC.
- **The original game's map tiles** (dasm, `smb3.asm`, the `TILE_*` world map constants) cover the same ground: level
  panels and their cleared forms, horizontal and vertical paths (also over water), Toad houses, rocks that break into
  a path, mini-fortress locks that open into a path, mini-fortresses and their rubble, castles, the START panel,
  spade bonus panels, bridges and draw bridges, river segments and World 8's hand traps. The original keeps them all
  in one tile layer; here they are split by role. Locks, and the interactive objects, are on the Active Map Objects
  layer, as map behaviour (SMB3-107) changes them; breakable rocks are Decorations for now.
- The tile form's Type dropdown lists the `WORLD_MAP` types for a world map tile (section 11).
