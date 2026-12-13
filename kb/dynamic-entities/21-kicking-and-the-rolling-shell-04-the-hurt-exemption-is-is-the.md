<!-- Strategy: dynamic / self-driven entities (items, enemies, projectiles) / Kicking, and the rolling shell (SMB3-10, 2026-10) -->
### The hurt exemption is "is the shell ahead of you", not "are you moving away"

`prg000.asm:4080-4103`, three conjuncts in order: the player must be moving at all, the two must share an
X-velocity sign, and `Y` from `Level_ObjCalcXDiffs` must **differ** from "is the player moving right".
Decoded, that last one means the shell is on the *leading* side of the player's motion. Chasing your own
shell is safe; having it run you down from behind is not.

`Objects_Timer2` is the same counter as the stomp cooldown — `hitCooldownTicks` here — seeded with `$10`
by the kick rather than the stomp's `$08`. That 16-tick window is the only thing stopping the shell you
just kicked from killing you while it is still inside your hitbox.
