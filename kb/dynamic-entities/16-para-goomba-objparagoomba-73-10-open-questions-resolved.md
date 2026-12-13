<!-- Strategy: dynamic / self-driven entities (items, enemies, projectiles) / Para-Goomba — `OBJ_PARAGOOMBA = $73` (SMB3-4, 2026-10) -->
### Open questions, resolved

1. **Is `RED` vs `NORMAL` a palette or `$73` vs `$74`?** A palette. `$73` carries `OA1_PAL1`
   (`prg004.asm:161`) where `$72` carries `OA1_PAL3` (`:160`), and `$74` is a different handler, not a
   second palette. So `RED` is the authentic ROM appearance and `NORMAL` is a project extension — kept as
   the default because it is the Goomba-palette body the art drop targets. The de-winged replacement is
   always a plain `NORMAL` Goomba, matching `$72`'s own `OA1_PAL3`.
2. **`red/` art is a placeholder.** The folder currently holds a copy of the `normal/` art so the mode
   loads and animates; replacing those six PNGs is a pure file swap.
