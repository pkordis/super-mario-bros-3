<!-- Strategy: dynamic / self-driven entities (items, enemies, projectiles) / Kicking, and the rolling shell (SMB3-10, 2026-10) -->
### Deliberately not done

- Bob-omb (`prg000.asm:2844-2878`) and Ice Block kick specialisations.
- `Level_PipeMove`'s branch: a player moving through a pipe keeps holding and does not kick. Noted at the
  one site it belongs on; there are no pipes yet.
- `ShellKillFlash` — `ObjectKill_SetShellKillVars` also seeds a 10-tick flash at the victim's position
  (`prg000.asm:2698-2704`). The kill and the knock are ported; the flash is not.
- The player's global stomp chain. `PRG000_D2A2` scores a shell stomp from `Kill_Tally`, which is the
  *player's* running chain and not the per-object one a rolling shell accumulates. There is no global
  counter in the project, so a shell stomp pays a flat 100 — `forKillTally(0)` is exactly that, which
  makes it both right for a chain of one and the place to thread a real counter through.
- Two-player kick interactions.

---
