<!-- Strategy: dynamic / self-driven entities (items, enemies, projectiles) -->
## Enemy placement → runtime spawn bridge (fixed 2026-09)

> **Superseded by SMB3-84** (section "Enemy placements on the grid"): enemies are no longer painted as tiles or
> baked into the NPC layer, and the spawner reads the NPC layer's placement list. Kept for the history.


**Bug that froze placed enemies.** A placed Goomba rendered but never moved because the two
halves of enemy placement were disconnected:

- **Editor side:** an enemy is authored as a grid of `ENEMY_PART` tiles (`EnemyRecord`,
  `EnemyStampService`, `EnemyLevelSceneGridStamper`), anchored on its **rendering-starter** tile. Placing it
  stamps those tiles onto the `NON_PLAYABLE_CHARACTERS` layer.
- **Runtime side:** `EnemySpawner` (called from `GameEngine.setupLevel` →
  `ActiveObjectGrid.spawnPlacedEnemies`) scans that layer and must turn each placement into a
  live entity handed to its `EnemyMotionManager`.

The spawner used to resolve tiles through `LevelObjectService.findByTileId` →
`LevelObjectRecord.findLevelObjectType`. But an `ENEMY_PART` tile has **no** `LevelObjectRecord`
(those are for tile-classified single-tiled objects), so resolution always returned empty, the
spawner logged "unclassified" and created nothing. The stamped tiles just sat there.

**The correct bridge** (already existed, was simply unused):
`EnemyService.findByRenderingStarterTileId(tileId)` → `EnemyRecord.getEnemyType()` →
`EnemyType.getLevelObjectType()` (always a `LevelObjectTypeMultiTiled`, e.g.
`EnemyType.GOOMBA → LevelObjectTypeMultiTiled.GOOMBA → Goomba.class`) → instantiate with
`getBean(instanceType, gameEngine, offset)` (mirrors `LevelObjectRecordCapabilities.toLevelObject`'s
multi-tiled branch) → `MotionManager.Registry.spawnEnemy`.

Only the **anchor** (rendering-starter) tile spawns; a multi-tile enemy's non-anchor parts resolve
to nothing and are skipped (use `EnemyService.isEnemyPartTile` to keep them from tripping the
"unclassified enemy tile" warning). Guarded by `EnemySpawnerTest`.

**Also fixed:** `StaticBeanFactory.getBean(clazz, args)` forwarded an empty varargs array straight
to Spring (`getBean(clazz, new Object[0])`), which demands a no-arg constructor instead of
autowiring and fails order-dependently for dependency-bearing beans. It now routes through the
(previously dead) `resolve()` helper, which omits the array when empty. Guarded by
`StaticBeanFactoryArgumentForwardingTest`.


---
