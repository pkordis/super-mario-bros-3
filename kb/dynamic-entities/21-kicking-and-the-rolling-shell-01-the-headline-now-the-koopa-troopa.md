<!-- Strategy: dynamic / self-driven entities (items, enemies, projectiles) / Kicking, and the rolling shell (SMB3-10, 2026-10) -->
### The headline: now the Koopa Troopa can die

SMB3-7 recorded that *nothing* in the game removed a troopa — every defeat path on `$6D` routed back into
`OBJSTATE_SHELLED`. Kicking is what changes that, and it brings three kill paths with it:

- a held shell kicked into an adjacent wall (`prg000.asm:2905-2932`) — 100 pts, `OBJSTATE_KILLED`,
  `YVel = -$40`
- a rolling shell striking another object, and two rolling shells meeting (`prg000.asm:2600-2637`)
- a kicked shell leaving the bottom of the level, through `hasFallenBelowTheLevel` (since SMB3-14 a rolling
  shell also falls into pits)
