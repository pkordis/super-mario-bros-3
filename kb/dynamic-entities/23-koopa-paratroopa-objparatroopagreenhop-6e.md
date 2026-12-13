<!-- Strategy: dynamic / self-driven entities (items, enemies, projectiles) -->
## Koopa Paratroopa - `OBJ_PARATROOPAGREENHOP = $6E` (SMB3-20, 2026-10)

### It is the walking green troopa with two ID checks

`$6E` runs the walking green troopa's own handler, `ObjNorm_GroundTroop` (prg004.asm:4001-4150), and is
drawn by the same `Troopa_Draw` (prg004.asm:4323). What makes it a hopper is two `CPY #OBJ_PARATROOPAGREENHOP`
tests inside the handler, and the wing is a third inside the draw:

| site | what `$6E` gets |
|---|---|
| prg004.asm:4097-4111 | `DEC YVel` on every airborne frame: net gravity `+$02`, terminal `$3F` (the `DEC` lands after the `$40` cap) |
| prg004.asm:4120-4139 | `YVel = -$30` on **every** landing (`-$18` in water, not ported). No hop counter, no cooldown - that is the Para-Goomba's machine, not this one |
| prg004.asm:4104-4106 | skipped: the store that freezes a plain troopa's `Var5` in the air, so the hopper keeps animating |
| prg004.asm:4396-4434 | one wing |

So the port shares the walker with `KoopaTroopa` through a new mixin, `KoopaTroopaBody` (see "Where the
Koopa Troopa's code lives"), and `KoopaParaTroopa` adds only the hop, the float, the clock and the wing.
It does **not** implement the shell interfaces: it is never shelled, carried or kicked itself.

A hop is exactly 49 frames (24 up from `-$30` by 2, one still frame at the apex, 24 down) and 37.5 px
high. `KoopaParaTroopaHopTest` pins both.

**Ceiling:** the handler stores `YVel = $01` (prg004.asm:4093) and then falls through to the same `DEC`,
so the velocity left at the end of a ceiling frame is `$00`, not `$01`.

### One clock for the body and the wing

`Objects_Var5` advances once every two frames (`Var7 += $80`, carry into `Var5`, prg004.asm:4071-4078).
The body frame is `(Var5 >> 2) & 1` and the wing is up when `(Var5 + 2 + C) & 4 == 0`, where `C` is the
carry out of the `SUB #$08` just before (set unless the middle row is in the top 8 screen lines). Both are
read before this frame's `Var5++`, because the draw runs before `Object_Move`. Result: the body flips every
8 frames, the wing beats 8 up / 8 down, each wing beat 2 frames after a body flip.

### The wing's placement

- **Column:** opposite the head. `TYA / EOR #$04` (prg004.asm:4392): `x + 8` facing left, `x` facing right.
- **Height:** the wing's top is the middle body row's Y less 8 (`SUB #$08`, prg004.asm:4405). It is anchored
  to the middle row **as the port's art draws it**, not to `Troopa_YOffByFrame`: the middle row (`$C2`/`$C4`)
  starts at canvas row 11 in `walk_1` and 9 in `walk_2` (matched against `CHR/chr079.pcx`), so the wing
  spans canvas rows 3..18 and 1..16. The walk frames meet the bob halfway (see above), so deriving the height
  from the ROM's offsets alone put the wing a pixel off. `KoopaParaTroopa.MIDDLE_ROW_CANVAS_TOP` holds the two
  rows, and `KoopaParaTroopaAnimatorAssetsTest` checks them against the art.
- **Flip:** the wing copies the attribute of the body sprite it sits on, so it is `SPR_HFLIP`ped exactly
  when the troopa faces right. The Para-Goomba's `*_right.png` is the unflipped file (its right wing's
  attribute is `$02`, the left's `$42`, prg004.asm:3165-3171), so facing left shows `*_right.png`.
- **Depth:** the wing goes to `Sprite_RAM-$08`, before the body's slots, so it is in front of its own body:
  `depthInFrontOfBody()` from SMB3-19. `EnemyDepthOrderTest` checks it still sorts as one unit with its body.

The body art is copied from the walking green troopa, and a test checks it pixel for pixel. The wing art is
**not** the Para-Goomba's (fixed after review, the wing "floated" with sky showing beneath it). Those files
carry the right shapes but sit 2 px (raised) and 4 px (lowered) higher in their 8x16 canvas than the ROM's
patterns do. The paratroopa's four wing files are therefore generated straight from `CHR/chr079.pcx`:
`$CC/$CD` has art on rows 2..14 and `$CE/$CF` on rows 7..15, colour 1 black and colour 2 white.
`KoopaParaTroopaAnimatorAssetsTest` pins those rows and the left/right mirroring. The Para-Goomba's own
files may have the same offset against `ParaGoomba_Draw`'s `SUB #10`; that has not been checked.

### Defeat: the slot becomes a `KoopaTroopa`

The collide entry is `OCSPECIAL_KILLCHANGETO | OBJ_GREENTROOPA` (prg004.asm:114). The port has one class
per object, so a successor is built and handed what the slot would keep. That contract is now shared:
`SlotPredecessor` (`ParaGoomba`, `KoopaParaTroopa`) and `SlotSuccessor` (`Goomba`, `KoopaTroopa`), whose
default `replace` copies the depth, registers the successor and hands over the placement. Each successor
implements `adoptSlotOf` (position, facing, walking `XVel`, `YVel = 0`, cooldown, `adoptedSlot`).

| defeat | port | outcome |
|---|---|---|
| stomp | the paratroopa pays the chain score, bounces the player, hands over with `Timer2 = 8` | a walking troopa; the cooldown stops the same stomp shelling it |
| tail | hand over, then `troopa.onTailAttack` | upside-down shell, `-$50`/`±$08`, no score |
| block bump | hand over, `SCORE_100` on the troopa, then `troopa.onBumpedFromBelow` | upside-down shell, `-$30`/`±$08`, facing wiped |
| kicked or carried shell | hand over, then `troopa.onStruckByKickedObject` | killed; the ROM draws it with `KILLACT_JUSTDRAWMIRROR` (`Object_ShakeAndDrawMirrored`, no wing), which is what the troopa's own kill draws |

Two details worth keeping:

- **The bump only catches it on a landing.** `Object_HandleBumpUnderneath` tests `Object_TileFeet2`, which is
  only the bumped block's tile on the frame the feet land in it, and the paratroopa leaves again that frame.
  So it is checked on ground-contact frames only, not with `KoopaTroopa`'s "while grounded" test.
- **The bump's 100 points ride on the troopa.** The bump is detected inside `motionUpdate`, and an enemy that
  expires there is removed by its manager before `postCollision` collects scores. A stomp is detected in the
  collision pass, after the managers have run, so the stomp's score can stay on the paratroopa.

`KoopaTroopa#onBumpedFromBelow` was extracted from its own polling for this, unchanged; the plain troopa's
bump still pays nothing.

### Not ported

The green left/right flyer `$80`, the giant hopper `$7E`, water, bounce-block velocities
(`Objects_TargetingXVal`), and `GroundTroop_BumpOffOthers`'s every-other-frame throttle. The red flyer `$6F`
landed in SMB3-21 (below).

---
