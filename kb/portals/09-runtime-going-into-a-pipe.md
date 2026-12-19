<!-- Portals -->
## Runtime: going into a pipe (SMB3-33)

- **Start** (`LevelScenePlayer.beginPipeEntry`, dasm `PipeEntryPrepare` prg008.asm:6729-6811): the countdown is
  `PIPE_ENTRY_TICKS = $3C`; DX, DY and the duck are dropped; a side pipe turns the player to face the way it walks;
  visibility goes to `BACKGROUND` with `updateForegroundLayerBuckets()`, so the `STATIC_ENVIRONMENT` pipe tiles cover
  the player (this replaces the ROM's masking sprite and sprite trimming); `CameraState.hold()` keeps the camera where
  it is; the pipe pose is drawn at once.
- **Halt:** `isHaltingGameplay()` includes `isEnteringPipe()` (`Level_PipeMove` is ORed into `Player_HaltGame`,
  prg008.asm:347-353), so `GameEngine.simpleUpdate` freezes the timer, enemies, projectiles and rewards while score
  popups keep rising. The P-switch window keeps counting (SMB3-69): the ROM's countdown sits after the halt flag in
  `Player_DoGameplay` and does not read it. `isHurtable()` is false and `onRewardConsumption` ignores rewards.
- **Tick** (`tickPipeEntering`, `Level_PipeEnter` prg029.asm:1323-1434): runs instead of input, physics, collision,
  scrolling and the pit check. The countdown is decremented first; that reads the same values as the ROM, which
  decrements `Event_Countdown` at the end of every frame including the entry frame (`PRG008_A1DE`). So:
  - up / down: 0.5 px on each of the 59 ticks reading 59 to 1 (`PipeMove_YVel = 8, -8`), 29.5 px;
  - left / right: 0.5 px only while the countdown is at least 16 (`PipeMove_XVel`), 44 ticks and 22 px; the
    sprite is drawn 2 px higher meanwhile (`pipeStepUp()`; the ROM lowers `Player_Y` around the draw only), and is
    not drawn below 16;
  - the tick reading 0 hides the player and publishes `PortalTransitRequestedEvent` once (guarded by
    `pipeTransitPublished`), which starts the pipe trip below; without a destination the trip restarts the level as R
    does, and `buildLevel` then restores the camera target, visibility and timer.
- **Frames** (`BaseLevelScenePlayerAnimator.renderPipePose`, checked before every other pose): face forward going
  up or down (`PipeMove_Frame`, the carry turn-around frame); the suit's walk sequence going sideways, at beat
  `(ticks since entry & $0C) >> 2`. The port had no `Counter_1` then, so the ticks since the entry stand in for
  it; SMB3-44 added `LevelFrameCounter` (see `kb/level-completion.md`), which this pose does not use yet.
- **Held objects:** a shell carried into a pipe sits right over the player (`CarriableLevelObject.carryAnchorFrom`):
  in a pipe the ROM uses `ObjectHoldXOff` entry 10, `$00`, instead of the facing and turn-around entries
  (prg000.asm:2804, 2997-3001). The Y drop is unchanged. The carry can't be released in the pipe, because the
  object's state routine is halted along with the rest of gameplay.
- **Out of scope:** exits, transit pipes and junctions, Kuribo's shoe, sound (`SND_PLAYERPIPE`).
