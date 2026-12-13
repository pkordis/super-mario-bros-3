<!-- Strategy: dynamic / self-driven entities (items, enemies, projectiles) / The first enemy landed: `Goomba` — a *placed* entity, not a dispensed one (added 2026-09) -->
### Player interaction is deliberately absent
`EnemyLevelObject.onCollisionWith` is a documented no-op and enemy managers **never insert into
`ActiveObjectGrid`** — an enemy currently walks through the player. `Player_HitEnemy`, the squash
state, stomping and the bump-from-below are the next slice of work (all since done; the bump in SMB3-82). Z is `Z_DEPTH_ENEMY = 0.07f`
(in front of items at `0.06`, behind the player at `0.1`). Since SMB3-19 that is only the lowest of 64
per-enemy base depths; see `bug-fixes/enemy-parts-interleaved-across-enemies.md`.
