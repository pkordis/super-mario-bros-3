<!-- Portals -->
## Runtime: coming out of a pipe (SMB3-40)

- **Entry point:** `beginPipeExit(portal)`. The pipe trip (SMB3-41) calls it; nothing else does.
- **Where the code lives:** every pipe behaviour of the player (detection, `beginPipeEntry` / `tickPipeEntering`,
  `beginPipeExit` / `tickPipeExiting`, `centreVerticalScrollOn`, their helpers and constants) is in
  `LevelScenePlayerPipeUsingCapabilities`, which `LevelScenePlayerCapabilities` extends. `LevelScenePlayer` only
  routes `updateFrame` to the two ticks and holds the `pipeTransitPublished` flag behind `isPipeTransitPublished` /
  `setPipeTransitPublished`.
- **Direction** (`PipeEntryRulesAware.exitDirection(tiles, portal)`), from the tiles like the entry's: away from
  the body, out through the lip. Horizontal portal: `UP` with body below (upright pipe), else `DOWN` with body
  above. Vertical portal: `LEFT` with body in the column to the right, else `RIGHT` with it to the left. Empty
  when the lip is gone, and then the player is simply stood on top of the portal, with any entering state dropped so
  it gets control back.
- **Timing** (`Event_Countdown_Init`, prg008.asm:735, loaded by `PRG008_A38E`): `PIPE_EXIT_TICKS_UP = $3F`,
  `_DOWN = $07`, `_SIDE = $20`. The `Pipe_Move_*` handlers (prg029.asm:1626-1740) **move first, then test** the
  countdown, and `PRG008_A1DE` decrements it after; so the player moves on every value from the start down to 0:
  up 64 × 0.5 px = 32 px, down 8 × 3.5 px = 28 px (`YVel = $30` then `PipeMove_UpDown`'s 8), sides 33 × 0.5 px =
  16.5 px. That is the opposite order to the entry, which decrements first.
- **Positions** are defined by where the exit ends (the position is the top of a 32 px box, so feet = Y + 32 for every
  size): up ends with the feet on the lip's top edge, centred on the lip (`(X & $F0) | 8`), and starts 32 px lower;
  down starts with the feet on the lip's bottom edge, centred; sides keep the feet on the mouth's bottom edge and start
  at the mouth tile's left edge, not centred (`X & $F0`).
- **End:** up and sides end in `Player_StopMovement` (standing, no velocity); down ends in the air with the duck
  cleared, `DX = 0` and `DY = $38 / 16 = 3.5`, falling out under normal physics.
- **During:** the state owns `updateFrame` (no input, physics, collision, scroll or pit check), halts gameplay, makes
  the player unhurtable and ignores rewards, like the entry. The player is behind the foreground layers so the pipe
  covers it; side exits use the walk frame (beat from the ticks since the start) and the 2 px step-up draw. The camera
  follows the player again (`setTarget(node)`), since the entry held it.
- **Shared "in a pipe" checks** now use `PlayerRuntimeState.isInPipe()` (entering or exiting): the halt, the hurt and
  reward guards, `enterPipeIfPossible`, the carried object's anchor and draw order, and the animators' pipe pose.
  `startExitingPipe` drops any entering state, so one player can go in and come out within one scene.
