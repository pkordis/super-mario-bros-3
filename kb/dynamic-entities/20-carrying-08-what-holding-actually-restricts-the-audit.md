<!-- Strategy: dynamic / self-driven entities (items, enemies, projectiles) / Carrying (SMB3-9) -->
### What holding actually restricts — the audit, because the ticket's list was wrong

prg008 reads `Player_IsHolding` in exactly **six** places. All six:

| site | what it does | here? |
|---|---|---|
| `:1376` PRG008_A6F2 | forces ducking off | **yes**, `handleDucking` |
| `:1713` PRG008_A86C | blocks grabbing a vine | no vines yet |
| `:2023` `GndMov_Frog` | zeroes `Player_FrogHopCnt` | Frog suit, out of scope |
| `:2581` PRG008_AC41 | blocks the star-invincibility **backflip** | no star invincibility yet |
| `:3182` PRG008_AF0F | selects the hold frame | **yes**, the mode animators |
| `:3213` PRG008_AF2F | arms the turn-around pose | **yes**, `handleHorizontalMovement` |

So, contrary to the ticket's table:

- **The P-meter charges while carrying.** `Player_PowerUpdate` (@ PRG008_A4C7) has no holding test, and
  neither has the single write of `Player_RunFlag` that feeds it (@ PRG008_AB75 — airborne, sliding, B
  held, `>= PLAYER_TOPRUNSPEED`, and nothing else). `:2581` is the somersault, not the meter.
- **A raccoon can fly and tail-wag with a shell in hand.** `Player_JumpFlyFlutter` and
  `Player_AnimTailWag` have no holding test. `:2023` is the Frog suit's hop counter.
- **The tail attack is not blocked either.** `Player_TailAttackAnim` (@ PRG008_B0CE) gates the swing on
  `Pad_Down` and its own countdown. The swing connects while you carry; it is simply never *drawn*,
  because the hold frame overwrites the frame the swing chose two branches later. The only thing in the
  ROM that clears `Player_TailAttack` here is the **kick** (@ PRG008_AF52) — which is SMB3-10's, and
  which is also the one addition the `neutraliseMotionForTransition` Javadoc anticipates.

None of those gates are implemented. The audit is repeated at the head of
`LevelScenePlayerMoveCapable` so it is read by whoever next wonders.
