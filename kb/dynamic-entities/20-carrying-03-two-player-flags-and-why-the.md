<!-- Strategy: dynamic / self-driven entities (items, enemies, projectiles) / Carrying (SMB3-9) -->
### Two player flags, and why the second is not redundant

`Player_IsHolding` ("animation effect only") and `Player_ISHolding_OLD` (smb3.asm:1904-1905). The
**second** is what gates a new pickup. Ported as `PlayerRuntimeState.carriedObject` (a reference) plus
`wasCarrying`, snapshotted at the top of `updateFrame` beside `tickTailAttackCountdown` and above every
early return.

The lag is load-bearing because of the engine's tick order, which matches the ROM's: players update,
then the object loop runs (`motionUpdate` → `ObjState_Held`, where the release is detected), then the
player collision pass runs (`onPlayerOverlap` → the pickup test). Release and pickup therefore land in
that order **within one tick**, and testing the live reference in the second would let the frame that
dropped one shell take the next.

`canPickUpCarriable()` ANDs the lag flag with `!isCarrying()`, and the second conjunct is **not** in the
ROM. The ROM gets away with the lag alone because it has eight object slots and a flag: two carriables
overlapping the player on the same pass both go to `OBJSTATE_HELD` and it carries whichever it draws. A
single reference cannot — the other object would be stranded in a state nothing ever leaves.
