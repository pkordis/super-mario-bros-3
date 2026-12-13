<!-- Strategy: dynamic / self-driven entities (items, enemies, projectiles) -->
## The first enemy landed: `Goomba` — a *placed* entity, not a dispensed one (added 2026-09)

`Goomba` (`game/object/level/enemy/goomba/goomba/Goomba.java`, `EnemyLevelObject`,
`EnemyMotionManager`, `enemy/goomba/goomba/motion/GoombaMotionManager`) is the enemy this file
predicted. It validated `ActiveLevelObject` a third time and exposed ONE genuinely new axis, which
is **not** the one predicted above (world collision — that was already solved by the mushroom):

> **A reward is spawned during play; an enemy is spawned by the level itself.**

That single difference drove every structural decision, so start here when adding the next enemy.
