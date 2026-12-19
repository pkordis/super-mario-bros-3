<!-- Sound -->
## Level music

`house.x1337.app.smb3.game.sound.LevelMusic` (`@Singleton`) decides what plays during a level. It runs on events
only: it is not ticked, and is not a `MotionManager`.

- **What the level wants:** `P_SWITCH` while the P-switch window is open, otherwise the scene's `backgroundMusic`,
  otherwise silence.
- **Every build.** `GameEngine.buildLevel(LevelRunStart)` ends with `levelMusic.start(levelScene, start)`, after the
  grid rebuild has closed any P-switch window. It cuts any jingle and reads the window. A fresh start (test, death
  restart, R, restart after completion) plays the wanted track from its start, or stops the music. A carried-over
  start (`LevelRunStart.isCarryOver()`, through a pipe) keeps the track when `getCurrentTrack()` already is the one
  wanted.
- **The P-switch is announced.** `SwitchBlock` publishes `PowerSwitchActivatedEvent` right after `activate()`;
  `StaticEnvironmentCollisionGrid.tick()` publishes `PowerSwitchExpiredEvent` when `PowerSwitchTimeWindow.tick()` returns
  true (the tick its count reaches 0). `reset()` publishes nothing: its two callers are the grid rebuild, after
  which `start` reads the window, and the card touch, whose jingle silences the level anyway (an event there would
  restart the scene's music for one tick before `COURSE_CLEAR` replaced it). A second press while the window is
  open does not restart the P-switch music. The window itself still counts its 512 ticks: it is a gameplay timer.
- **Jingles** stop the music and play once. Each ends on its own `SoundPlayCompleteEvent`; a track's end that is not the
  jingle in progress is ignored.
  - `PlayerTimerHurryUpEvent`, published by `PlayerTimer.tick()` on the step that brings the time to 100 (never for a
    run starting at 100 or less, nor through `takeOff`): `HURRY_UP`, then what the level wants, from its start and in its
    faster version (see "Faster music after Hurry Up").
    `hurry_up.ogg` was trimmed to 2.784 s, where its music ends; the original carried a thump and about 2 s of
    200 Hz buzzing after 2.817 s.
  - `PlayerDeathStartedEvent` (both kinds): `PLAYER_DOWN`, then silence until the rebuild. The death ends on its end
    (see `PlayerDeathSequence` in `dynamic-entities.md`), so the jingle is heard in full.
  - `LevelCardCollectedEvent`: `COURSE_CLEAR`, or `VICTORY_FANFARE` when the card makes three of a kind
    (`LevelCardCollectedEvent.isThreeOfAKind()`, SMB3-48), then silence. `LevelCompletion` lets the time bonus start on
    the end of whichever of the two played.
  - While a jingle plays, a P-switch change only decides what plays after it.
- `GameEngine.simpleInitApp` calls `subscribe()` once per engine, after `SoundPlayer.attach`, since the bus is
  purged on `destroy()`. `PowerMeterSound`, `PlayerDeathSequence` and the engine's `LevelCompletion` subscribe there
  too.
