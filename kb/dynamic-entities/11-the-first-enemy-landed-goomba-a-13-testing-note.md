<!-- Strategy: dynamic / self-driven entities (items, enemies, projectiles) / The first enemy landed: `Goomba` — a *placed* entity, not a dispensed one (added 2026-09) -->
### Testing note
The entity is written so `motionUpdate()` never touches the scene graph (`positionSprite()` no-ops
while `spriteGeometry == null`, and drawing is delegated to a stubbable animator), which is what makes
`GoombaWalkTest` possible with nothing but a mocked `GameEngine`, `StaticEnvironmentCollisionGrid` and
`GoombaAnimator` plus a `boolean[][]` of solids; the package-private `faceClosestPlayer()` is called
directly in place of `spawnIntoScene()`. Keep that separation for the next enemy.
`LevelObjectRecordTypeResolutionTest` guards the "no enemy is single-tiled" rule for every enemy added
from here on; `TileServiceEnemyPartsTest` and `EnemyRecordTest` guard the authoring side (part
de-duplication, ENEMY_PART typing, row-major grid, lower-left default anchor) and the placement side
(`EnemyPaletteStampingTest`: assembly, missing-part tolerance, anchor arithmetic, edge clipping).
`.\mvnw.cmd test` → 94 tests green after this change.

---
