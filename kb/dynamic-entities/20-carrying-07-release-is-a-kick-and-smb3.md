<!-- Strategy: dynamic / self-driven entities (items, enemies, projectiles) / Carrying (SMB3-9) -->
### Release is a kick, and SMB3-10 made it one

`onReleased` is **gone**, along with the drop-in-place it did. There is no "put the shell down" in the
ROM: `ObjState_Held` falls straight through to `Player_KickObject` the moment B is released
(`BVC Player_KickObject`, `prg000.asm:2819`), and the B-not-held contact jumps to the same label
(`prg000.asm:4042`). `CarriableLevelObject.onKicked(player, toTheRight)` replaced it; see the Kicking
section below.

Two scaffolds went with it. The release no longer sets `Objects_Timer2 = 8` (the kick sets `$10`
instead), and the correction that pulled a shell released inside terrain back to the player's own
column is gone — a kick into an adjacent wall kills the shell outright and a kick that clears the wall
about-faces its way out, so a stationary shell inside a wall is no longer reachable.

**What survived** is `isCarriable()`'s `hitCooldownTicks == 0` conjunct, which is still not the ROM
(which branches on the state before it reaches the `Timer2` gate). It keeps the frame a *stomp* lands on,
with the player still overlapping the fresh shell, from reading as a pickup.

What a release must still **not** do is go through `enterShell()`, which reloads `Objects_Timer3` from
`$FF`. A kicked shell keeps whatever is left on its wake-up clock — the kick never touches it.
