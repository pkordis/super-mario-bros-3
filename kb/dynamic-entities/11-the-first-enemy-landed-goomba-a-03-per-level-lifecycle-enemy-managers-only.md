<!-- Strategy: dynamic / self-driven entities (items, enemies, projectiles) / The first enemy landed: `Goomba` — a *placed* entity, not a dispensed one (added 2026-09) -->
### Per-level lifecycle: enemy managers only
A manager singleton outlives a level, and placed enemies are handed to it rather than accumulated
during play, so without a reset the previous level (or the previous run of the editor's tester) leaks
its population into the next scene. `EnemyLevelObjectSpawner.spawnPlaced` calls
`MotionManager.Registry.resetEnemies()` before spawning, which resets **only** the
`EnemyMotionManager` beans — deliberately: animators are `MotionManager`s too, and a
blanket reset here would undo the registration `toCollisionGrid` has just done. `GoombaMotionManager`
extends its reset to clear `GoombaAnimator`'s per-mode asset cache (those textures belong to the
outgoing scene's asset manager).
