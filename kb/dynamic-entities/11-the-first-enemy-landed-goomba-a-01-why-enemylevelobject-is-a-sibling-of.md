<!-- Strategy: dynamic / self-driven entities (items, enemies, projectiles) / The first enemy landed: `Goomba` — a *placed* entity, not a dispensed one (added 2026-09) -->
### Why `EnemyLevelObject` is a SIBLING of `RewardLevelObject`, not a subtype
Both are `ActiveLevelObject`s ticked by a `MotionManager`. But a reward is constructed by whatever
dispenses it, inside a fully running scene (root node, players, baked layers all present), whereas a
placed enemy is constructed **while the collision grid is still being built** — from
`StaticEnvironmentCollisionGridCapabilities.toCollisionGrid`, i.e. inside `GameEngine.setupLevel`,
which runs BEFORE `simpleInitApp`. At that moment there is **no scene graph, no baked layer geometry
and no player**. Consequences, all of them non-negotiable:

- `@PostConstruct init()` may only set `pixelX/pixelY` from the offset. Nothing else.
- The rest of `ObjInit_*` moves into `spawnIntoScene()` (interface method): face the player, build +
  attach the quad, erase the placement tile. The manager calls it once per instance, on its first tick,
  which is the ROM's `ObjState_Initializing` moment. Since SMB3-3 an instance is only built when the
  scroll's look-ahead reaches its placement's column (see "Off-screen lifecycle"), and a respawned one
  goes through `spawnIntoScene()` again (the erase repeats harmlessly).
- Anything touching `gameEngine.getCollisionGrid()` in `init()` NPEs (the grid is the very thing
  being constructed). `findClosestPlayerTo` in particular.
