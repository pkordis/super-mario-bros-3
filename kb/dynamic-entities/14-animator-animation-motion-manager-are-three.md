<!-- Strategy: dynamic / self-driven entities (items, enemies, projectiles) -->
## Animator / animation / motion manager are three concerns — where an enemy animator is reset (2026-09)

`GoombaMotionManager.reset()` used to call `getBean(GoombaAnimator.class).reset()`. Wrong owner: a
**motion manager** drives behaviour and physics for a population of entities; it does not own the
**animator** that draws them. (Project vocabulary, unchanged: *animator* = picks the sprite frame,
*animation* = a fixed-lifetime visual FX, *motion manager* = ticks a population.)

Enemy animators still need a **per-level** reset, because their textures are loaded through the outgoing
scene's `AssetManager` and must not leak into the next scene. That now lives in:

- **`Animator`** (`game/object/Animator.java`) — a supertype **above both animator families** holding the
  one member they share: `reset()`. Its nested `@Singleton Registry` is now the **single** animator
  registry (the tile-bound family's and `EnemyAnimator.Registry` are both gone; SMB3-108 renamed the
  tile-bound family `GameObjectAnimator` to `LevelSceneObjectAnimator`, its methods to the names below, and added
  the `WorldMapObjectAnimator` family, `kb/world-map-runtime.md` section 8) and offers:
  - `resetAll(Class<? extends Animator> family)` — reset one family by subtype;
  - `getAll(Class<A> family)` — that family's members (animator counterpart of `getMotionManagers(Class)`);
  - `getLevelSceneObjectAnimators()` — the `LevelSceneObjectAnimator`s, typed for `add` / `registerLevel`;
  - `findSuitableLevelSceneObjectAnimator(LevelObjectType)` — scoped to the tile-bound family, since only it declares
    `getSupportedTypes()` (an enemy animator is chosen by its entity and keyed by `EnemyMode`).
- **`LevelSceneObjectAnimator extends MotionManager<A>, Animator`** and
  **`EnemyAnimator extends Animator, GameRenderer`**. `LevelSceneObjectAnimator` re-declares `void reset()`
  abstract to resolve the Java clash between `Animator.reset()` (abstract) and `MotionManager.reset()`
  (no-op default) — otherwise the two interfaces are "incompatible" and it will not compile.
- **Call sites select the family:** `StaticEnvironmentCollisionGridCapabilities.toCollisionGrid` calls
  `resetAll(LevelSceneObjectAnimator.class)` then `findSuitableLevelSceneObjectAnimator(...)`; `GameEngineRenderer` uses
  `getLevelSceneObjectAnimators()`; `EnemySpawner.resetEnemies()` calls `resetAll(EnemyAnimator.class)`
  alongside clearing the enemy populations.

### Why `EnemyAnimator` must NOT extend `LevelSceneObjectAnimator` (asked 2026-09)

Tempting, since it would give one registry — but the two are unrelated beyond `reset()`:

| | `LevelSceneObjectAnimator` | `EnemyAnimator` |
|---|---|---|
| ticked? | **yes** — it is a `MotionManager`, `update()`-ed every sim step | **no** — the entity calls `applyCurrentFrame` only on the tick its frame changes |
| population | holds a `List<A>` and animates all cells **in lockstep** | holds **none**; each enemy owns its frame index + `Geometry` |
| draws by | painting pixels into the **baked INTERACTIVE_OBJECTS layer texture** (`registerLevel` + `writeTile`) | swapping the texture on the **entity's own sprite quad** |
| keyed by | `LevelObjectType` (`getSupportedTypes`) | `EnemyMode` |
| type bound | `A extends AnimatableLevelObject` (`LevelObject + BakedLayerPainter`) | `E extends EnemyLevelObject` (`ActiveLevelObject + BakedLayerPainter`) — **not** an `AnimatableLevelObject` |

So the inheritance would (a) fail the type bound, (b) force four meaningless members (`add`,
`registerLevel`, `getSupportedTypes`, `update`), and (c) worst, enrol enemy animators in
`MotionManager.Registry` — the engine would tick them every frame. Hoisting the shared member into
`Animator` gets the single-registry benefit without either family pretending to be the other.

`GoombaMotionManager` is now a pure population holder (type + `activeInstances`) with no `reset()`
override. Guarded by `EnemySpawnerTest.levelSetupResetsAnimatorsAndPopulation`, which asserts
`resetAll(EnemyAnimator.class)` — i.e. by family, leaving the tile-bound animators' registration intact.

**Note on `resetEnemies()`'s scoping comment:** it says resetting *all* motion managers here would undo
the collision-grid build's registration — that refers to the tile-bound `LevelSceneObjectAnimator`s, which
*are* `MotionManager`s. Enemy animators are not, so resetting them here is safe.

---
