<!-- Strategy: dynamic / self-driven entities (items, enemies, projectiles) -->
## The dasm blueprint (why the abstraction is "Active Object", not "Animation")
The NES ROM uses ONE unified "Objects" system for leaves, mushrooms, goombas, koopas, and
projectiles — the same four-phase handler contract. Map project concepts to it:

| dasm handler | project equivalent | responsibility |
|---|---|---|
| `ObjInit_*` | `@PostConstruct init()` | spawn/initialize, apply spawn offsets/velocities |
| `ObjNorm_*` | `tick()` | per-frame behavior + physics; apply X/Y vel |
| `ObjHit_*` | `onCollisionWith(player)` | player-collision response |
| `ObjKill_*` | `expired` flag + `detach()` | death/removal from scene graph |

Object state lives in `Objects_X/Y/XVel/YVel/Var1/Var2/Timer/State` slots; velocities are 4.4
fixed-point (`value/16` = px/frame). Always port constants/tables from dasm (see `../AGENTS.md`
PRG index; items+enemies are `prg001`–`prg005`, shared object routines in `prg000`).
