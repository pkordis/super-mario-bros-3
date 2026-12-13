<!-- Strategy: dynamic / self-driven entities (items, enemies, projectiles) -->
## Koopa Troopa - `OBJ_GREENTROOPA = $6C` and `OBJ_REDTROOPA = $6D` (SMB3-6, 2026-10)

### One class for both colours - and why that is NOT a retreat from the Para-Goomba rule

The Para-Goomba section above establishes "a separate `ObjNorm_*` handler means a separate entity
class, and mode constants never encode behaviour". The troopa is the first case where the first half of
that rule had to be read more carefully, and the second half still holds.

`$6C` runs `ObjNorm_GroundTroop` - the Goomba's own handler - while `$6D` runs `ObjNorm_RedTroopa`
(`prg004.asm:69-70`). But `ObjNorm_RedTroopa` is not a different handler in any meaningful sense: it is
`ObjNorm_GroundTroop` with `PRG004_B283` spliced in, the branch that "keeps a red troopa from marching
himself right off an edge". Everything else is shared, and shared *in the ROM*, not just in spirit:

| Concern | Green `$6C` | Red `$6D` |
|---|---|---|
| Init | `ObjInit_GroundTroop` | `ObjInit_GroundTroop` |
| Draw | `Troopa_Draw` | `Troopa_Draw` |
| Bound box | `OAT_BOUNDBOX01` | `OAT_BOUNDBOX01` |
| Sprite geometry | `OA1_HEIGHT32 \| OA1_WIDTH16` | `OA1_HEIGHT32 \| OA1_WIDTH16` |
| Walk speed / gravity | `±$08`, `$03` capped `$40` | same |
| Palette | `OA1_PAL2` | `OA1_PAL1` |
| **Ledge guard** | **absent** | **`PRG004_B283`** |

Contrast the Para-Goomba, which earned its own class on *two* counts - `ObjNorm_ParaGoomba` is a
genuinely different handler **and** `ParaGoomba_Draw` adds hardware sprites. The troopas differ by one
conditional. Splitting them would have meant duplicating the init, the draw, the box, the walk, the
wall about-face and the gravity in order to express an `if`.

So `KoopaTroopa` is one class, `configure` reads the `EnemyMode.MODE_ATTRIBUTE` into `mode`, and a
private `turnsAtLedges()` (`mode == RED`) gates `guardAgainstLedge()`. **The knowledge still lives in
the entity, not in the enum** - `KoopaTroopaMode` remains a folder name with no behavioural accessor on
it, which is the part of the rule that matters. The next enemy should read the table above before
reaching for this precedent: one spliced branch justifies it, a different handler does not.

Default mode is `RED`, which is the more forgiving of the two to get wrong - a troopa that turns at an
edge it should have walked off stays on screen and reportable, whereas the reverse quietly leaves the
level.

### Where the Koopa Troopa's code lives

The troopa is split over three types by purpose, not by state, and the hierarchy is the shell first:

| type | owns |
|---|---|
| `KoopaTroopaBody` | (since SMB3-20) the walker shared with the Koopa Paratroopa: facing, `faceClosestPlayer`, the wall turn (`stepWalkHorizontally`), the side bump off other walkers, `restOn`, `applyGravity`, and the 16x32 walker quad (`spriteDrawOffset`, the mirror compensation, the walk bob) |
| `KoopaTroopaShellCapabilities` | extends the body: everything the shell does - enter/wake, the wake-up clock, resting and bouncing, carry, kick, rolling, chain kills, crush kills |
| `KoopaTroopaFamilyEnemy` | extends the shell with the family's drawing constants and all drawing: the state as the renderer reads it (`isShellShowing`, the shake, the waking feet), the shell, the feet, carried depth, and the narrowing of `isSpriteMirrored` to the walker only |
| `KoopaTroopa` | lifecycle (`configure`, `spawnIntoScene`, `detach`), the vertical walk and the ledge guard, the answer to each kind of contact, and the per-state tick dispatch |

The family extends the shell and not the other way round because there is no troopa without a shell.
The shell is a separate type at all because in the ROM it is not the troopa's code: `ObjState_Shelled`,
`ObjState_Held`, `ObjState_Kicked`, `Player_KickObject`, `ObjState_Killed` and `Object_ShellDoWakeUp`
are shared object-state handlers in prg000 that every shelled object runs, while only the walk lives in
the troopa's own prg004 handler.

The shell needs drawing but cannot know how, so it declares `positionSprite` and `showGeometryForState`
(supplied by the family) and `refreshShellFrame` (supplied by the class, which owns the animator).

The price of mixins is that they reach state through accessors, so `KoopaTroopa` exposes setters for
its motion and shell fields. They are the family's internals - nothing outside it should call them.

### Palette: the two folders are a one-colour swap, derived not eyeballed

`sprites/enemy/koopa/troopa/{green,red}/` hold the same two 16x32 frames differing in exactly 43 pixels
each. That is forced by the ROM: the object attribute table picks `OA1_PAL2` or `OA1_PAL1`
(`prg004.asm:154-155`), and in `PalSet_Plains` (`prg027.asm:1474`) those two sprite palettes agree on
colour indices 1 and 2 and differ only at index 3 - `$16` red vs `$2A` green. The head and feet are
forced to `SPR_PAL3` by `Troopa_Draw` regardless of colour (`prg004.asm:4375`), so they are untouched.
RGB values came from the project's own capture (`captures/_probe/f0000.png`, where `$16` reads
`#B53120` and `$2A` reads `#5CE430`), not from a guess at a palette table.
`KoopaTroopaAnimatorAssetsTest.theTwoColoursDifferOnlyInTheShell` pins this pixel by pixel, so a future
re-extraction of one folder cannot silently drift from the other.

### The walk frames meet the bob halfway (clarified in SMB3-7)

`Troopa_YOffByFrame = {$06, $05}` (`prg004.asm:4266`) draws the odd walk frame one pixel *lower* than
the even one, and this project reproduces that as a draw-time quad offset
(`KoopaTroopaBody#walkFrameBob` since SMB3-20). The art is **not** authored identically between the two frames,
and that is correct rather than a defect: `koopa_troopa_walk_2.png`'s silhouette sits one row higher in
its own canvas (rows 4-30 against `walk_1`'s 6-31), so the draw-time drop cancels at the feet and both
frames plant them on the quad's bottom edge. What survives the cancellation is the bob itself — the odd
frame reaches a pixel further up, so the troopa's head bobs while its feet stay planted.

The trap, and it cost a wrong "fix" before being understood: **measure the drawn band, not the raw
canvas.** Asserting that both frames carry art on canvas row 31 looks like the right invariant and is
not one — `walk_2` legitimately stops at row 30. `KoopaTroopaAnimatorAssetsTest` adds the frame's bob to
each measurement before asserting, so it pins the real invariant (both feet lines coincide once drawn,
and no frame reaches higher than 27 px above them) without over-constraining the art. Repad one frame
without the other and the feet start sinking.

### Testing

`KoopaTroopaWalkTest` (walk speed and direction, spawn facing, wall about-face, fall rate and terminal
velocity, floor alignment, walk cadence, the shell-only box, the 16x32 sprite, the mirror compensation
and the draw bob), `KoopaTroopaLedgeTurnTest` (red: the about-face, the double
`Object_ApplyXVel`, indefinite patrol of a narrow island, the `Objects_Var4` one-shot latch, re-arming
on landing - green: walking straight off the edge, never about-facing in the air, and the paired
red-vs-green comparison that pins `configure` as the switch), `KoopaTroopaAnimatorAssetsTest` (per-mode
descriptors, left-facing art only, 16x32 canvases, and the green/red palette-swap identity).

`.\mvnw.cmd test` -> 422 tests, 2 failing when this landed: the `artIsBottomAnchored` /
`artFacesLeft` walk-art assertions. **Resolved in SMB3-7** - see "The walk frames must agree on the feet
line" below; the art was wrong, not the test.

---
