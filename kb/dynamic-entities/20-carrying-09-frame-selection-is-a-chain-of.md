<!-- Strategy: dynamic / self-driven entities (items, enemies, projectiles) / Carrying (SMB3-9) -->
### Frame selection is a chain of overwrites, so the carry branch goes first

`prg008` picks `Player_Frame` by writing it repeatedly: movement, then duck, then tail attack
(`Player_TailAttackAnim`), then **hold** (@ PRG008_AF0F), then **face-forward** (@ PRG008_AF2F), then
kick (@ PRG008_AF52). Later wins. So `renderCarryPose` is tested *first* in every mode animator —
ahead of ducking and ahead of the tail swing — and the turn-around pose is tested inside it, ahead of
the hold frames.

Three details that are easy to lose:

- **No new clock.** The beat is the shared `Player_WalkFrame`. It advances while the player moves, and a
  player who stops dead is **forced to beat 2**, not left on whichever beat the last stride ended on —
  `PRG008_AE03` writes `#$02` outright when no direction is held and `XVel == 0`, which is the same
  thing `renderStill` already does on the ordinary path. Beat 2 is `holding_3` for the large suits and
  `holding_1` for small.
- **Airborne pins the cycle** to entry 0, or entry 1 when small (@ PRG008_AF15, off
  `Player_InAir_OLD`). Small Mario's cycle therefore starts on its *second* pose in mid-air.
- **Carrying is not a `PlayerMovement`**, so `frameChanged(state, orientation, frame)` cannot see the
  pose change on its own. `wasCarryPosed` is the same device, for the same reason, as
  `RaccoonAnimator.wasTailAttacking`.
- **The hold cycle is indexed by its own length.** `walkFrameIndex` is bounded by the *walk* sequence's
  length, which is four in every mode today and has nothing to do with how many hold poses a bundle
  ships; `holdFrame` wraps rather than relying on the coincidence.
