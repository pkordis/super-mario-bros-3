<!-- Strategy: dynamic / self-driven entities (items, enemies, projectiles) / Kicking, and the rolling shell (SMB3-10, 2026-10) -->
### The roll ignores the facing, and its fourth beat ships pre-mirrored

`AND #~SPR_HFLIP` / `ORA ObjShell_AnimFlipBits,Y` (`prg000.asm:2657-2660`) **clears** the facing's
horizontal flip and rewrites it from the beat table, so a shell rolling left and one rolling right are
drawn identically — the facing never reaches the quad. The *vertical* flip survives that write untouched,
which is why an upside-down shell rolls upside down for the rest of its life.

What the beat table then asks for, `{$00, $00, $00, $40}` (`prg000.asm:2709`) — beat 3 is beat 1
mirrored — is shipped **as art**: `koopa_troopa_shell_spin_3.png` is `koopa_troopa_shell_spin_1.png`
already flipped. So `shellSpin` is four files for four beats, `applyShellFrame` is a plain index into it,
and a shell carries no horizontal flip on any beat. `isSpriteMirrored()` reduces to
`!isShellShowing() && facingRight`.

That lands on the same side of the line as the waking feet and the Para-Goomba wings, which also ship
their mirrors as art. The line is not facing-versus-beat — it is whether anything downstream has to be
*told* which way to flip. A facing the renderer already knows; a beat index it does not. An earlier pass
here kept a `SHELL_SPIN_FLIPS` table on the animator and a three-file `shellSpin` whose fourth entry
repeated its second, on the reasoning that a per-beat mirror is not worth a PNG. It cost a draw-time
X-scale that had to stay in lockstep with `mirrorCompensation(quadWidth)`, and two frames of the cycle
that no longer had their own file. Four files, no flip.

`KoopaTroopaFamilyEnemy.isSpriteMirrored()` stays as the generalisation that let the shell answer
differently from the walk at all, and `mirrorCompensation(quadWidth)` still follows it rather than the
facing. For a shell it now answers "no mirror", so the correction is zero — but the pairing is what
stops the 16 px misplacement that method has always warned about, so it is kept and pinned by a test.

One divergence: the ROM indexes off `Level_NoStopCnt`, a scene-wide counter, so every rolling shell is in
phase and a fresh kick does not restart the cycle. There is nothing equivalent to read here, so the
counter is per object and resets on each kick. The 2-tick rate is the same.

> Build note: swapping sprite bytes without changing a filename can leave a stale copy in
> `target/classes` — Maven's resource copy is timestamp-driven. A roll that plays the right *files* in
> the wrong *order* is this, not a code bug. `mvnw clean` is the check.
