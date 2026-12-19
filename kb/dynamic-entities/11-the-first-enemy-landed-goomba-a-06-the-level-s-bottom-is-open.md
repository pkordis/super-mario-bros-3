<!-- Strategy: dynamic / self-driven entities (items, enemies, projectiles) / The first enemy landed: `Goomba` — a *placed* entity, not a dispensed one (added 2026-09) -->
### The level's bottom is open, and the player dies in pits (SMB3-14)
Nothing below the level is terrain. `collidesAtOffset` (the player) and `isGroundSolidTile` /
`isWallOrCeilingSolidTile` (objects) all answer "open" for a row at or past the level's bottom, as the
ROM's probes do: `Player_GetTileAndSlope` returns before fetching a tile (prg008 @ PRG008_B406-B414) and
the object probe jumps to "no tile" (prg000 @ PRG000_C7F1). The left and right edges keep their SMB3-1
rules: a wall to the player, open to objects.

- **Objects** that fall through are deleted by the existing `hasFallenBelowTheLevel()` (`Y >= 512`, or the
  level's bottom in a taller level). No new rule was added for them.
- **The player** dies once the sprite's top reaches `CameraState.isBelowVisibleBottom`: the lower of the
  level's bottom and the view's bottom. That is the ROM's `Player_SpriteY & $F0 = $C0` (prg008 @
  PRG008_A3FA), screen line 192, and the `max` keeps it from firing over solid ground while the camera is
  scrolled up. It runs on `updateFrame`'s normal path only (not while dying or halted).
- **Two lines on purpose.** The ROM measures the player against the screen and objects against
  `Objects_YHi`, so the player and the objects do not share one predicate. The gap between them is never
  visible.
- **No throe.** `dieByFallingOff()` sets `PlayerDeathKind.FELL_OFF` (`Player_IsDying = 2`), whatever the suit
  and even while flashing: it skips `isHurtable()`. Nothing moves and nothing is drawn
  (`isSpriteDrawnThisTick()` is false) while the game is halted.
- **Event-driven end.** The ROM waits `Event_Countdown = $C0` while the death music plays. Here the death ends
  when the real death music has played to its end (SMB3-68). `PlayerDeathSequence` publishes one `PlayerDiedEvent` once
  both have happened, in either order:
  - the music is over: `SoundPlayCompleteEvent(PLAYER_DOWN)`, published by `SoundPlayer` (the jingle is 4.238 s, longer
    than the ROM's 192 frames, so the pit death now lasts about 1 s more);
  - the body is gone: at once for `FELL_OFF`, and for a throe when `LevelScenePlayer.tickDeath` publishes
    `PlayerDeathFallEndedEvent` as the body clears the level. Before SMB3-68 the throe published `PlayerDiedEvent` itself at
    that moment, and the rebuild cut the death music short.

  The R reset (`LevelSceneResetRequestedEvent`) forgets a death in progress. The sequence is a singleton, so
  `GameEngine.simpleInitApp` subscribes it once per engine; `@PostConstruct` would be deaf after the first engine
  purges the bus. `LevelMusic` plays the `PLAYER_DOWN` jingle on `PlayerDeathStartedEvent` (`kb/sound.md`).

Pinned by `CollisionGridLevelBottomTest`, `PitFallTest`, `CameraStateVisibleBottomTest`,
`PlayerPitDeathTest`, `PlayerPitFallTest` and `PlayerDeathEventChainTest`.
