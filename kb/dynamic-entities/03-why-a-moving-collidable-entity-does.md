<!-- Strategy: dynamic / self-driven entities (items, enemies, projectiles) -->
## Why a moving + collidable entity does NOT belong in PopAnimation
1. Its motion is stateful/integrative (velocity accumulates, sway reverses at a limit via an
   oscillation counter, phase transitions depend on prior state) — not a closed-form `f(tick)`.
2. Open-ended lifetime (until collected / off-screen), not a fixed `durationTicks()`.
3. It is interactive (`intersectsPlayer` -> `onCollisionWith`); PopAnimation has no player concept.

`tick()` on such an entity is BEHAVIOR/PHYSICS, not sprite animation — it stays with the entity.
