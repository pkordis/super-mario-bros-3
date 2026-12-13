<!-- Strategy: dynamic / self-driven entities (items, enemies, projectiles) / Carrying (SMB3-9) -->
### A reference does not lapse the way a flag does

The ROM re-asserts `Player_IsHolding` every tick from inside `ObjState_Held`, so a carry ends for free
the moment that routine stops running — a wake-up, a tail strike, anything. A reference does not, and a
carry still pointing at a troopa that has gone back to walking is a troopa stapled to the player. Hence
`KoopaTroopa.endCarry()`, called from **every** exit from `HELD`: the release, the wake-up, and
`enterShell()` (which is how a tail strike on your own held shell takes it off you). Adding a new way
out of the held state means calling it.

What it deliberately does **not** clear is the turn-around pose. `PRG008_AF2F` reaches the
decrement-and-draw on `Player_PipeFace` alone, *before* it tests `Player_IsHolding`, so a player who
drops the shell two ticks in keeps facing the camera for the remaining five — which is why
`renderCarryPose` tests the pose ahead of the carry rather than inside it.

Nothing releases on the death or transition path, and that is the ROM too: `ObjState_Held` draws the
held object and returns while `Player_IsDying` is set, so a player who dies holding a shell dies holding
it. The pipeline is frozen for the duration either way and the restart builds a fresh player and state.
