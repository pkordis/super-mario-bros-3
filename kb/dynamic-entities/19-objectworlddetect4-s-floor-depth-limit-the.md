<!-- Strategy: dynamic / self-driven entities (items, enemies, projectiles) -->
## `Object_WorldDetect4`'s floor-depth limit — the guard that stops an upward teleport (fixed 2026-10)

**Symptom.** A tail-whammed Koopa Troopa shell would occasionally be found resting on a panel top it had
never cleared — snapped up onto it from the middle of its arc.

**Cause.** `GroundWalkingEnemy.isGroundBelow` tested only "is the tile under the feet solid", with no
regard for how far into it the object already was, and `Object_HitGround`'s align-to-tile (`Y & $F0`,
ported as `restOn`) then moved the object up to that tile's top line. For a walker that only ever
descends onto surfaces the two are the same thing. For a shell they are not.

**The ROM has an explicit guard, and the dasm names it:**

```
; The only difference amongst the Object_WorldDetect[x] entries is the input value, which
; specifies the limit that an object should acknowledge a floor tile. E.g., Object_WorldDetect4
; means the object will not detect a floor if it is more than 4 pixels vertically down in to it.
```
(`prg000.asm:905`), enforced at `PRG000_C649` (`prg000.asm:1149`):
```
LDA <Objects_Y,X
AND #$0f          ; tile-relative vertical position
CMP <Temp_Var1    ; the limit
BGE PRG000_C65C   ; too far down into the tile -> RTS, no floor detected
```

`Object_Move` passes **4** (`Object_WorldDetect4`, `prg000.asm:3391`), and 4 is not arbitrary: it is
`OBJECT_MAXFALL / 16`, one frame of terminal-velocity fall. So an object descending onto a surface is
always within the limit on the frame its feet enter it, and the limit only ever rejects a surface the
object is *already sunk into*. **It is a crossing test expressed as a depth** — which is exactly the
right mental model when porting it.

**Why only the shell could reach it.** Two things have to coincide. A panel top is solid underfoot but
not as a ceiling (`isGroundSolidTile` vs `isWallOrCeilingSolidTile` — the two-tier terrain the
Para-Goomba section records), so a rising object passes straight through one. And near the apex of the
`-$50` launch the vertical speed is a fraction of a pixel while the horizontal is still `$08`, so the
shell slides *sideways* into a panel's column while straddling its top line — ten pixels sunk into it,
having approached from neither above nor the side the wall probe watches. The next descending frame then
aligned it up onto the panel. A walking Goomba or troopa never gets into that position, and a
tail-struck Goomba uses `EnemyKnockMotion`, which ignores terrain entirely — so the bug was latent in
shared code until the shell arrived.

**The fix** is the limit, in the shared probe (`GroundWalkingEnemy.isGroundBelow`) where the ROM has it,
so every ground walker gets it. `KoopaTroopaShellTest` pins both halves: the limit itself at 0/3/4/10 px
of depth, and the behaviour — a shell at its apex over a one-way platform is left alone and falls past
it, while one descending onto the same platform from above still lands on it. Both fail without the
guard.

---
