<!-- Strategy: dynamic / self-driven entities (items, enemies, projectiles) / Para-Goomba — `OBJ_PARAGOOMBA = $73` (SMB3-4, 2026-10) -->
### Motion: one `DEC` is the whole "flying" feel

- **Net fall `+$02`/frame.** `Object_Move` applies `OBJECT_FALLRATE = $03` and caps at
  `OBJECT_MAXFALL = $40`; the handler then does one `DEC Objects_YVel`. Because the decrement lands
  *after* the cap, terminal velocity is `$3F`, not the Goomba's `$40`. Do **not** model wing lift any
  other way.
- **Hop cadence — `Objects_Var4`.** On a grounded frame with `Objects_Timer` expired: `Var4++` and
  `YVel = -$10`. On the 4th, `Var4 = 0`, `Objects_Timer = $50` and `YVel = -$30`. Object timers tick
  every frame unconditionally (`prg000.asm:1855`), so `$50` is 80 frames, spent sitting on the ground.
  At `+$02`/frame that is a 4.5 px little hop and a 37.5 px big one.
- **Ceiling** `DetStat & $08` → `YVel = $01` (a stall, not a bounce).
- **Grounded re-face every 64 ticks.** `Objects_Var5` increments every frame but is only *read* inside
  the ground-contact branch, so a beat that falls mid-flight is simply lost.
- **Four clocks, all separate**, which is the thing to get right:

| clock | ROM slot | rate |
|---|---|---|
| hop counter | `Var4` | per ground contact |
| hop cooldown | `Objects_Timer` | −1/frame |
| wing flap | `Var3` | +1/frame, **+3** while rising with `Var4 == 0`, pinned to `0` on the ground while `Var4 == 0` |
| body frame | `Counter_1 >> 3` | flat 8-frame toggle |
