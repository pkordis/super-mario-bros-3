<!-- Strategy: dynamic / self-driven entities (items, enemies, projectiles) / Kicking, and the rolling shell (SMB3-10, 2026-10) -->
### Carrying something into an enemy kills both — and it is a different routine again

`ObjState_Held` runs its *own* `ObjectToObject_HitTest` (`prg000.asm:3094`) and the block after it
(`:3106-3137`) kills **both slots**: `OBJSTATE_KILLED` and `YVel = -$30` on the victim, the same on the
object in your hands, a flat 100 points, and `ObjectToObject_HitXVel = {-$08, $08}` on the victim. A
carried object is a one-use weapon. That is the whole difference from a kicked one, which survives
everything it kills and carries on, and it is why `resolveCarriedObjectKills()` is a third pass beside
the other two rather than a branch inside the kicked one: folding them would put "I live" and "I die"
behind one call.

Three details worth not re-deriving:

- **The knock direction comes from the player, not from the carried object.** `TYA / TAX / JSR
  Level_ObjCalcXDiffs` (`:3130-3132`) re-points the index at the *victim* before asking which side of it
  the player is on. The two answers diverge only while the victim's centre sits between the player and
  what they are holding, which `CARRY_SIDE_OFFSET_PIXELS` leaves eleven pixels of room for.
- **Flat 100, never the ladder.** `Score_Get100PlusPts` is called with `A = 0` (`:3123`) and
  `Objects_KillTally` is never touched here. Walking a shell into three enemies in a row pays 100 each
  time; only a *rolling* shell builds a chain, and this one never gets to roll. The striker banks it, at
  the striker's slot, so the victim awards nothing.
- **The corpse keeps your momentum.** `Objects_XVel = Player_XVel` every tick it is held (`:3087-3088`)
  and the kill block only rewrites Y. Run something over and the body flies forward; stand still and it
  drops straight up and down. This port does not copy the velocity per tick — a held object's position is
  assigned outright — so `onKilledByCarryContact` reads it off the carrier at the moment of death instead.

`Objects_Timer2,X = 16` at `:3127-3128` is **deliberately dropped**: the object it guards has just been
killed and nothing reads the timer again. The *read* of the same timer at `:3097` is kept and is
currently unreachable, because this project's `isCarriable()` already refuses a shell inside that window
— the ROM has no such guard on the pickup and relies on the held-state test instead.
