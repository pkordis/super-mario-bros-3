<!-- Strategy: dynamic / self-driven entities (items, enemies, projectiles) / Carrying (SMB3-9) -->
### Z depth, and the camera activation window

**The player is drawn in front of what it carries**, and that is the ROM's ordering rather than a
preference — the ticket asserted the opposite and was wrong. An object's OAM slot comes from
`SprRamOffsets` (`prg000.asm:590`), every entry of which is `$40` or higher, while the player is rooted
at `$28` (`prg008.asm:480`, commented as such). A lower index draws in front on the NES. The hands are
part of the player's sprite, so this is simply what makes them visible around the shell.

There is one exception, and it explains a line that otherwise looks arbitrary: `ObjState_Held` forces
`Object_SprRAM = $10` whenever `Player_PipeFace` is non-zero (@ PRG000_CF1A), and `$10` is *below* the
player's `$28`. So for the seven ticks of the camera-facing turn-around — and in pipes — the carried
object is held out **in front** of its holder, towards the viewer. Both sides are implemented and
pinned.

`Z_OFFSET_CARRIED_BEHIND_PLAYER` and `Z_OFFSET_CARRIED_IN_FRONT_OF_PLAYER` are **offsets applied to
`PlayerVisibility.getPlayerZ()`**, not absolute depths, because the player's layer is not fixed: an
absolute value would leave the shell in front of terrain the player had just gone behind. The behind
case still lands ahead of `Z_DEPTH_ENEMY`, which is also right — a carried shell passes in front of a
walking Goomba. `Z_OFFSET_CARRIED_DETAIL_BEHIND_ITS_OBJECT` keeps a waking shell's feet behind the shell
on either side of the comparison, as `Sprite_RAM+$08`/`+$0C` against `+$00`/`+$04` does
(`prg000.asm:2398`). And the carry depth composes with the persistent `SPR_VFLIP` lift rather than
replacing it: **you carry an upside-down shell upside down.**

`EnemyMotionManager.isExemptFromActivationWindow` exists because the window's premise does not hold for
a carried object. The window is there so an object the camera has not reached is not *simulated*; a
carried object is not simulating, it is being **placed**, from a player who is on screen by definition.
Skipping its tick would not pause anything, it would desync it from its holder and drop it out of the
broad-phase. Once released it is an ordinary object again, so the exemption is scoped to the carry and
no wider — which is what the second half of `carriedEnemyIsExemptFromTheActivationWindow` pins. The ROM
reaches the same place differently: `Object_ShellDoWakeUp` pops straight past `Object_DeleteOffScreen`
for a held object (@ PRG000_D155).
