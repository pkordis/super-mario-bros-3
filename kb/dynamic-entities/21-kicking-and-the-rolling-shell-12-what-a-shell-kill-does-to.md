<!-- Strategy: dynamic / self-driven entities (items, enemies, projectiles) / Kicking, and the rolling shell (SMB3-10, 2026-10) -->
### What a shell kill does to a Goomba, and why it is the tail strike's death

`ObjectKill_SetShellKillVars` is state-only and knows nothing about what it is killing
(`prg000.asm:2689-2706`), so every victim dies the same way — and the vertical flip comes from the
**shared dead-object move** (@ `PRG000_D045`), not from any kill site. Which means a shell kill *is* the
tail strike's death with two numbers changed: the throw is `-$30` against the tail's `-$50`, and the knock
arrives already resolved from the striker instead of from the player's side. `EnemyKnockMotion.shellKill`
is `strikeFrom` with those two substituted; `Goomba.onStruckByKickedObject` is three lines on top.

A **Para-Goomba** dies outright, wings and all: there is no de-winging branch for a state-only kill to
take. Routed through the ground-Goomba handover anyway, because that is where this family's dying motion
lives.

Gated on the dying state rather than on `isHittable()`, deliberately: `Obj2Obj_EnByState`
(`prg000.asm:6095-6103`) disables object-to-object detection for the killed, squashed and dying states and
says nothing about `Objects_Timer2`, so a Goomba inside its post-spawn cooldown is still shell-food. In
practice `EnemyMotionManager` only inserts `isHittable()` enemies into the grid at all, so that cooldown
keeps them out of every object-to-object pass regardless — a pre-existing divergence, noted here rather
than widened.
