<!-- Strategy: dynamic / self-driven entities (items, enemies, projectiles) / Para-Goomba — `OBJ_PARAGOOMBA = $73` (SMB3-4, 2026-10) -->
### Tail attack — one hit, killed *through* a replacement Goomba

`Object_RespondToTailAttack` (`prg000.asm:5906`) falls into `Enemy_Kill`, which gates on `OA3_DIESHELLED`
— `$73` does not carry it (`prg004.asm:244`), so the branch that would consult the collide table, and
with it `OCSPECIAL_KILLCHANGETO`, is never taken. One hit, not two, and no de-winged stage to survive.

`Enemy_Kill` itself (`prg000.asm:5996`) is worth reading before touching the throw: it sets
`Objects_Timer2 = 12`, queues `SND_PLAYERKICK`, scores `Score_Get100PlusPts`, sets state `6`
(`OBJSTATE_KILLED`), sets `YVel = -$50` for a tail kill (`-$30` for a bouncer — it branches on
`Temp_Var4 == $0F`, the caller's box width, which is `$0A` for the tail), picks `XVel` from
`EnemyKill_XVels` by which side the player is on, and ORs in `SPR_VFLIP`. `EnemyKnockMotion`'s `-80` and
its away-from-the-player X are those numbers.

The port nevertheless routes the kill through the **same slot handover the stomp uses** and then strikes
the replacement — `handSlotOverToAGoomba(0).onTailAttack(player)` — rather than owning a second copy of
the death throw:

- The corpse the ROM throws **is** a ground Goomba's. `$73`'s kill action is `KILLACT_JUSTDRAWMIRROR`
  (`prg004.asm:328`), so `ParaGoomba_Draw` stops running and the wings go from the frame after the blow;
  the tumble itself is the one shared `ObjState_Killed`.
- `hitCooldownTicks = 0`, because the kill path sets no `Objects_Timer2` — and a grace period would make
  `Goomba.isHittable()` swallow the very blow that created the replacement.
- `EnemyKnockMotion`, `SPR_VFLIP` and the `TailAttackFlashMotionManager` flash therefore live only in
  `Goomba`. `ParaGoomba` draws nothing inverted and holds no knock state; `positionSprite()` is
  unconditionally upright and winged.
- Score: the `SCORE_100` caption is queued on the **replacement**, which its own manager's
  `postCollision` awards later in the same tick (`GameEngine` order: managers update → bumps →
  collisions → `postCollision`). Queuing it on both would pay twice.

> Earlier revisions duplicated the whole throw inside `ParaGoomba`. If you are tempted to put it back,
> note that the only observable difference the handover makes is that the wings disappear one frame
> earlier — which is what `KILLACT_JUSTDRAWMIRROR` does.
