<!-- Strategy: dynamic / self-driven entities (items, enemies, projectiles) / Para-Goomba — `OBJ_PARAGOOMBA = $73` (SMB3-4, 2026-10) -->
### Testing

`ParaGoombaHopTest` (hop cadence, hop heights, the `$50` cooldown, net float rate and `$3F` terminal,
ceiling stall, wall about-face, the wall turn coming after a grounded re-face on the same tick (SMB3-95), the
64-tick grounded re-face and the beat that is lost mid-flight, the
shared box, no bump-off-others), `ParaGoombaWingClockTest` (8-up/8-down, the `+3` rising rate, wings
pinned through the cooldown, and more wing flips than body flips over one climb),
`ParaGoombaStompTest` (sub-tile handover, facing, rest `YVel`, the 8-tick untouchability, two-stomps-to-
kill, single expiry, no re-face and no cell erase), `ParaGoombaTailAttackTest` (the kill handover: the
replacement is struck on the spot with no cooldown, inherits the strike position, owes the single
caption, flips and launches on the second tick and sinks through the floor, while the Para-Goomba itself
drives none of it), `ParaGoombaModeTest`, `ParaGoombaAnimatorAssetsTest`.

The entity keeps the Goomba's testability contract: `motionUpdate()` never touches the scene graph
(`positionSprite()` no-ops while `spriteGeometry == null`), so a mocked `GameEngine`,
`StaticEnvironmentCollisionGrid` and `ParaGoombaAnimator` plus a `boolean[][]` of solids is enough, and
the package-private `faceClosestPlayer()` is called directly in place of `spawnIntoScene()`.
`.\mvnw.cmd test` → 374 tests green after this change.

---
