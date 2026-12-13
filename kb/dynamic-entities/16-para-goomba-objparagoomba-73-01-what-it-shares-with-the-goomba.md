<!-- Strategy: dynamic / self-driven entities (items, enemies, projectiles) / Para-Goomba — `OBJ_PARAGOOMBA = $73` (SMB3-4, 2026-10) -->
### What it shares with the Goomba, and what it does not

| concern | shared? | site |
|---|---|---|
| Init — face the nearest player, nothing else | **yes**, `ObjInit_GroundTroop` | `prg004.asm:34` |
| Walk speed `±$08`, facing IS direction | **yes**, `GroundTroop_XVel` | `prg004.asm:3019-3027` |
| Collision box `OAT_BOUNDBOX01` (left +1, w 13, top +2, h 8) | **yes**, same table row | `prg000.asm:413` |
| Body draw — the mirror pair, unmodified | **yes**, `GroundTroop_DrawMirrored` | `prg004.asm:3131` |
| `OA3_HALT_NORMALONLY \| OA3_SQUASH`, points, kill action | **yes**, byte-identical | `:244`, `:286`, `:328` |
| Per-frame handler | **no** — `ObjNorm_ParaGoomba` | `prg004.asm:3011` |
| `OAT_BOUNCEOFFOTHERS` | **no** — `$73` lacks it, `$72` has it | `prg000.asm:412-413` |
| `OA2_GNDPLAYERMOD` | **no** — `$73` lacks it, `$72` has it | `prg004.asm:201-202` |
| Collide table | **no** — `OCSPECIAL_KILLCHANGETO \| OBJ_GOOMBA` | `prg004.asm:119` |

The missing `OAT_BOUNCEOFFOTHERS` is a **correction to the ticket**, which listed `:413` as "the same
row the Goomba uses" — the *box* is the same row, but the bounce flag is not set. Two Para-Goombas walk
straight through one another, so `bouncesOffOtherObjects()` keeps the interface default of `false`.
`OA2_GNDPLAYERMOD` is deliberately unmodelled: the branch it selects (`PRG000_D205`) is a documented
no-op in the dasm itself, and the Goomba port does not model it either.
