<!-- Strategy: dynamic / self-driven entities (items, enemies, projectiles) / Carrying (SMB3-9) -->
### The `isHittable()` split, finally

The previous section's "`isHittable()` is too coarse" prediction came true exactly as written. It is now
two questions:

- **`isHittable()`** — reachable in the broad-phase. Its manager inserts it only while this holds, so
  `false` makes an object untouchable by every path at once.
- **`canHurtPlayer()`** — whether a body contact costs the player a suit. Defaults to `isHittable()`,
  because for every enemy up to the shell the two coincided.

A shelled troopa is the first object that is the former without the latter. The old Javadoc argued one
flag was enough because "a defeated object's state routine never calls `Player_HitEnemy`"; the shelled
state *does*, and from there `Object_HoldKickOrHurtPlayer` — so it has to stay reachable or it could be
neither picked up nor kicked nor tail-struck. `KoopaTroopa.canHurtPlayer()` replaced the private
`doesNotRespondToPlayerContact()` stopgap verbatim (`state == NORMAL && hitCooldownTicks == 0`), and is
also the stomp gate, deliberately the same expression: the ROM reaches both past one `Objects_Timer2`
test.

`Obj2Obj_EnByState` (`prg000.asm:6094`) is the authority on which states stay reachable, and it is worth
reading before adding one: `Normal`, `Shelled`, `Held` and `Kicked` are all **enabled**; `Killed`,
`Squashed` and `Dying` are not. So `KoopaTroopa.isHittable()` is `state != KILLED` and nothing more —
and a *held* shell being object-to-object enabled is not an oversight.

One open thread there. `Object_BumpOffOthers` itself (`prg000.asm:2423`) tests `OBJSTATE_NORMAL`, where
`KoopaTroopa.bouncesOffOtherObjects()` is a constant `true` that SMB3-7 pinned by test with the comment
"Object_BumpOffOthers in the shell". Either the comment or the ROM reading is wrong. Left exactly as
SMB3-7 left it rather than reversed here, because the only consequence is a facing flip on a shell whose
facing is not read again, and widening it into a state-dependent method would change shelled behaviour
this ticket has no business changing. Worth settling when the kick lands.
