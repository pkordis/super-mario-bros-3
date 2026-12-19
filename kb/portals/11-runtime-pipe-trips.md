<!-- Portals -->
## Runtime: pipe trips (SMB3-41)

- **ROM model** (dasm): `Level_PipeEnter` stores the pipe action in `Level_JctCtl` when the entry countdown ends
  (prg029.asm:1325-1361); the main loop sees it (`PRG030_8ECC`) and runs `HandleLevelJunction` (prg026.asm:1496-1575):
  fade out, display off, `LevelJct_General` places the player and sets the scroll, the area reloads through
  `PRG030_897B`, and the fade-in at `PRG030_8B9A` finishes before `Level_MainLoop`. The timer is not reset
  (prg030.asm:4374-4377) and `Player_Suit` is not touched. `Pipe_Transit` (prg029) moves within an area without a
  reload.
- **Request:** `tickPipeEntering` publishes `PortalTransitRequestedEvent(portalId, inputHandlerId)` once.
  `TestSessionEventListener` hands it to `TesterSession.onPortalTransitRequested`, which passes it to
  its `game.level.portal.PortalTransit` (`@Prototype`, created on the first request with the engine, both services,
  the `FadingEngine` and the session as `LevelSceneHost`).
- **Resolve:** `portalService.findById(entered)`, then `findById(entered.linksToId)`, then
  `PortalLinkRulesAware.destinationOf`. The database decides, so an unsaved scene's portals lead nowhere. Without
  a destination (unlinked, linked to an `IN`, not saved, lookup failed) the host restarts the level, with no fade. A
  request during a trip is ignored (`AtomicBoolean`, until the fade-in's callback).
- **Trip:** `fadeOut(STANDARD, ...)`; its callback, inside `FadingEngine.tick()`, only `enqueue`s the arrival, so the
  swap never runs in the middle of a simulation tick. The arrival:
  - **Same scene** (`destination.levelSceneId` equals the running scene's id): nothing is rebuilt, so enemies,
    rewards and blocks keep their state; the current player comes out of the exit.
  - **Another scene:** `levelSceneService.findById`; the host's `swapLevelScene(scene, LevelRunStart.carryOver(mode))`
    detaches the run (`detachLevelRun`), `GameEngine.useLevelScene(scene)`, `buildLevel(start)`. The new player then
    comes out of the exit. A scene that is not saved fades back in and restarts the level.
  - In both: `beginPipeExit(exit)`, `centreVerticalScrollOn(exit)`, `GameEngine.showActiveObjectsInViewThisFrame()`,
    `fadeIn(STANDARD, ...)`.
- **Objects show during the exit** (SMB3-120): the fade-in and the exit halt gameplay, and the halted ticks skip the
  spawn pass, so the enemies, platforms and card of the exit's screen used to appear only once the player was out.
  The arrival now flags the engine, and on that same frame, right after `CameraState.placeOnTarget()` has put the
  camera on the exit, `GameEngine` spawns every unspawned placement in the view (`BaseSpawner.spawnPlacementsInView`,
  the opening-screen pass, which also restarts the look-ahead from the new view; the card through
  `spawnCardComingIntoView`) and calls `MotionManager.bringSpawnedIntoScene()`, which builds and places their sprites
  without a tick. They stand still until the halt ends; that frame is their init frame, so they move on the first
  running tick. The same pass covers same-scene trips and warp arrivals, where the spawner had already spawned its
  opening screen elsewhere. Placements already live are not spawned again.
- **Exit waits for the fade-in:** the player does nothing while the scene fades in (`GameEngine.isLevelSceneFadingIn`),
  and every sprite, the player and the objects shown above included, is hidden until the fade is over
  (`kb/screen-fades.md`, "Sprites during a level's fade-in"). The exit then plays with them all in view.
- **`LevelRunStart`** (`game.engine`): `FRESH` (`SHRUNK`, timer restarted, P-meter emptied by
  `PlayerData.resetPowerMeter()`) is what `buildLevel()` uses; `carryOver(mode)` keeps the suit, the P-meter charge
  and leaves the timer running. Score, coins, lives and cards live on the shared `PlayerData` and carry over anyway.
  Before the P-meter reset, a death at full power respawned with a full meter (the meter does not drain while
  dying), so the new player had the power top speed and the `POWER_ON` loop until it drained.
- **One HUD viewport at a time:** every `buildLevel` builds a new `HeadsUpDisplay`, whose `@PostConstruct` adds a
  `"HUD"` main view. `buildLevel` calls `dispose()` (`RenderManager.removeMainView`) on the HUD it replaces first;
  before that, each death, R or pipe trip left one more stale HUD viewport rendering underneath every frame.
- **Restart goes home:** the session remembers the scene the engine held before its first swap
  (`originalLevelScene`); a death or R does `useLevelScene(original)` and `buildLevel()` (fresh). A restart that lands
  during a trip calls `PortalTransit.cancel()`, which drops the trip and `reset()`s the fade so the screen is not
  left black.
- **Camera:**
  - X follows the player node, which `beginPipeExit` has put inside the exit pipe; `CameraState`'s clipping keeps the
    view inside the level on both sides (the ROM's `Horz_Scroll = Player_X - $80` is clamped on the left only).
  - Y: `LevelSceneVerticalScroll.snapTo(centreY, playerY)` sets the camera, previous and interpolated values at once.
    `centreY` is the pipe's middle, `rows - (topRow + rows / 2)`. It is first moved just enough to keep the player's
    top **once out of the pipe** inside the dead-zone band (`[1.6, 3.6]` tiles above the centre), then clamped to
    the level. Without that, the band would jump the view on the first tick after the exit (about 1.9 tiles after
    a downward exit). A player standing on an upright pipe is 2.5 tiles above a one-row lip's middle, inside the
    band, so the common case is exactly centred; a downward exit puts the pipe about 1.9 tiles above the centre, a
    side exit about 0.6. Above the bottom lock the scroll stays free until it is back down, as after any free scroll.
- **Loading cost:** loading a scene resolves every cell of all six layers through `TileService.findById`. Before
  SMB3-41's fix, each empty cell (`NULL_TILE`, id 0, which has no record) and each virtual or unknown id missed the
  cache and went to the database, which against the remote Mongo meant tens of thousands of round trips for a full
  level and a long black screen. Those ids are now answered from memory; an id that once missed is remembered until a
  tile is created with it. The swap logs `Pipe trip into scene ...: loaded in N ms, built in M ms`.
- **The pad carries over:** every `buildLevel` (pipe trip, R, death) spawns a new player with a new
  `PlayerInputHandler`. jME reports only press and release edges, so the new handler would read a key held through
  the rebuild as up. `buildLevel` therefore detaches the old listener and calls `carryOverFrom(previous)` on the new
  handler, which copies the held keys and the presses already acted on. Input is dispatched on the engine thread
  between frames, so no event lands mid-swap.
- **Known limits:** destination scenes are read from the database, so unsaved edits in their tabs are ignored, and
  coming back to the tested scene through a link loads its saved version. Loading runs on the engine thread while the
  screen is black. A carried object is lost when the scene changes, because the new run starts with no objects. No
  pipe sound.
