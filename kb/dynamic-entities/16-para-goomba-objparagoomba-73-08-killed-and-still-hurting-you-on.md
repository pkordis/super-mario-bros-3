<!-- Strategy: dynamic / self-driven entities (items, enemies, projectiles) / Para-Goomba — `OBJ_PARAGOOMBA = $73` (SMB3-4, 2026-10) -->
### Killed and still hurting you, on the same frame — a ROM quirk, not a bug

Tail-whacking an enemy that is already touching you hurts you *and* kills it on one frame, and the
original does this too. The order is fixed by the object loop (`prg000.asm` @ PRG000_C9B6), which per
slot runs:

1. `Object_DoStateAction` → the enemy's handler. A ground troop's and `$73`'s both end in
   `JMP Object_HandleBumpUnderneath`, and *that* routine tail-calls `Player_HitEnemy` (`:3608`) — so the
   hurt/stomp resolution is the last thing the handler does.
2. `Object_HitByTailOrBouncer` → `Object_RespondToTailAttack` → `Enemy_Kill`.

The window is exactly one frame wide, and only reachable when the enemy's box overlaps *both* the
player's `Player_BoundBox` and the tail box — i.e. the enemy was already on top of you when you swung.
From the next frame the object is in state `6`, whose `ObjState_Killed` (`:3167`) only falls and draws
(`KILLACT_JUSTDRAWMIRROR`), and it is excluded from the hit tests by `Obj2Obj_EnByState` and by
`Objects_Timer2 = 12` — so a corpse can never hurt anyone. (Watch out for kill actions `5`
`Object_NormalAndKilled` and `9` `Object_NormalWhileKilled`: those *do* keep running the normal handler
while killed, so for objects carrying them the dying frames stay dangerous. Neither applies to `$72` or
`$73`.)

The port reproduces the ordering structurally: `ActiveObjectGrid.resolveActiveObjectCollisions` resolves
every body collision for a player and only then dispatches the tail strike. Pinned by
`ActiveObjectGridTest#bodyHitLandsBeforeTheTailStrikeOnTheSameTick` (ordering) and
`TailStrikeDuringABodyHitTest` (the same thing end-to-end, against a real player). Do not "fix" it by
moving the tail first — that would silently make the swing a shield.

> Ordering alone was not enough to make it happen: the hurt used to clear the swing counter on its way
> out, which disarmed the strike the same tick was about to resolve. See
> `kb/bug-fixes/hurt-cancelled-the-tail-strike.md` — and note that `Player_GetHurt` writes no part of the
> swing state.
