<!-- Strategy: dynamic / self-driven entities (items, enemies, projectiles) / Carrying (SMB3-9) -->
### `CarriableLevelObject` is a sibling of `EnemyLevelObject`, not a subtype

Same reasoning as `EnemyLevelObject` beside `RewardLevelObject`, one axis over: carriability and
enemyhood are orthogonal. An Ice Block and a thrown brick are carriable and are not enemies; a Goomba is
an enemy and never carriable. `KoopaTroopa` implements both, which is the only reason the two ever meet.

`isCarriable()` is **per state, not per type** — the ROM encodes it as
`Objects_State == OBJSTATE_SHELLED` inside `Object_HoldKickOrHurtPlayer` (`prg000.asm:4042`), so a
walking troopa hurts you and only a shelled one goes in your hands. A type-level marker would have let
the player grab a walking troopa, which is why there is no type-level marker.

The carry *positioning* lives on the interface as a default (`carryAnchorFor`) rather than on the player,
because that is where the ROM puts it: `ObjState_Held` is the **object's** state routine and it reads
`Player_X`, `Player_Y` and `Player_Suit` directly (`prg000.asm:3041-3069`). `getCarryAnchorOffset()` is
the per-object correction on top; the ROM's one user of it is a giant object (`-$02` in place of
`+$0D`), which is out of scope, so for now every implementation returns zero.

**The turn-around tuck crosses the body towards the new facing, not away from it**, and
`ObjectHoldXOff`'s index arithmetic hides that. `Y = (facing right ? 0 : 1) + 2 + (PipeFace >= 5 ? 1 : 0)`
against `{$0B, -$0B, $04, -$04, $04, ...}` gives a right-facing player `-$04` for the first two posed
ticks and `+$04` for the remaining four: the object starts on the side the player came **from** and
swings across. Getting this backwards is easy, reads plausibly, and is invisible without the table in
front of you — it was caught in review, not in testing, which is why both facings and both sides of
`CARRY_TUCK_SIDE_SWAP_TICKS` are now pinned.
