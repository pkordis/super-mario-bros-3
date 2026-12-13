<!-- Strategy: dynamic / self-driven entities (items, enemies, projectiles) / The first enemy landed: `Goomba` — a *placed* entity, not a dispensed one (added 2026-09) -->
### Goomba motion (dasm prg004 `ObjInit_GroundTroop` :3753 / `ObjNorm_GroundTroop` :4001)
`OBJ_GOOMBA = $72` shares the ground-troop handlers with the Buzzy Beetle and the troopas.

- **Facing IS direction.** Every frame the handler re-reads the `SPR_HFLIP` bit and loads
  `GroundTroop_XVel` (`prg004.asm:3994`) from it: `-$08` unflipped, `$08` flipped — half a pixel a
  frame. So `Object_FlipFace` (flip only, no velocity negate) is a complete about-face, and the port
  keeps a single `facingRight` field and derives `xVel` from it each tick.
- **`ObjInit_GroundTroop` does exactly one thing**: face the nearest player
  (`Level_ObjCalcXDiffs` `$DD2C` + `GroundTroop_FlipTowardsPlayer`). A Goomba always appears walking
  *towards* the player. Tie / no player → unflipped → walks left.
- **Gravity** `OBJECT_FALLRATE = $03`/f capped at `OBJECT_MAXFALL = $40`, applied at the END of
  `Object_Move` (after the move + world detect), so a landed object carries one frame of fall speed
  into the next tick and is re-snapped by `Object_HitGround` (`$C515`).
- **Walk animation = 8 frames per flip.** Derivation (do not guess this): frame is
  `(Objects_Var5 >> 2) & 1`, and `Var5` advances through a fractional accumulator —
  `Objects_Var7 += $80` per frame (`PRG004_B353`, indexed by `LRBounce_Vel`, normally 0), carrying
  every 2nd frame. 4 `Var5` steps × 2 frames = 8.
- **NO ledge turn.** A Goomba walks off an edge and falls. The ledge-avoiding about-face belongs to
  `ObjNorm_RedTroopa` (`PRG004_B283`, the `Objects_Var4` branch that applies X velocity twice to undo
  the step) and is never reached by the ground-troop path.
- **Omitted on purpose:** ceiling bounce (`YVel = $01`). `Object_HandleBumpUnderneath` was ported in SMB3-82
  ("Who reacts to a block bump", at the end of this document).
