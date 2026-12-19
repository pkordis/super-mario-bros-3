<!-- Level Completion -->
## The time bonus and the level end (SMB3-46)

- **ROM**, the non-triple-match path of `ObjNorm_EndLevelCard` (prg002.asm:5367-5385):
  - **State 4**, `EndLevelCard_WaitFlyAway` (prg002.asm:5630-5649): the card rises at `YVel = -$28` (3, 2, 3, 2 px a
    frame from a zero 4.4 fraction) until `Objects_SprVVis` says it is off the top of the screen: its bottom (Y + 16)
    above `Level_VertScroll` (`Object_DetermineVertVisY`, prg000.asm:5132-5180). The flags are worked out before the
    frame's move, so the state changes one frame after the card has gone. State 5 then starts with
    `Objects_Timer = $60`.
  - **State 5**, `EndLevelCard_MsgAndCard` (prg002.asm:5676-5755): `DoTimeBonus` (prg000.asm:603-651) every frame.
    While music plays (`SndCur_Music1`, here `MUS1_COURSECLEAR` from the touch) it does nothing and reports "not
    done". Otherwise a step takes 10 off and scores 500 while the hundreds or tens digit is non-zero, else 1 off and
    50 (`TimeBonus_Score`), and plays `SND_LEVELBLIP`; at 000 it reports "done". The state ends when the bonus is
    done, the timer is 0, and `Player_SpriteX / 2 == $10`. Then state 7 with `Objects_Timer = $80`, or with three
    mixed cards state 6, the 1UP display (SMB3-48, since done).
  - **State 7**, `EndLevelCard_Exit` (prg002.asm:5808-5829): at timer 0 the level is left, and three held cards are
    cleared.
  - `Objects_Timer` goes down once per frame that is not halted, before the object runs (prg000.asm:1849-1855).
  - **The halt at the exit.** In states 4 and 5, `EndLevelCard_PlayerRunOff` (prg002.asm:5651-5671) sets
    `Player_HaltTick` when `Player_SpriteX / 2 == $10`, and that skips the player's whole update (prg008.asm:834-836).
    The 8-bit sprite X has wrapped round by then: the player has walked off the right of the screen and stops 32 px
    past it, out of sight. The check does not know about the wrap, so a player touching the card in the screen's
    leftmost 32 px would stop on screen at X 32. The port keeps that.
- **Port:**
  - `LevelCompletion` runs the states as `Phase` (`CARD_FLYING_OFF`, `COURSE_CLEAR`, `EXITING`, `COMPLETED`), from
    `tick()` on each un-halted tick after the players move, with `phaseTimer` as `Objects_Timer`.
  - `CardFlight` times state 4 from the card's cell (the spawner's, read before it is retired). The card itself is
    detached at the touch, and SMB3-64's spin-away draws the flight along the same `CardFlight`.
  - `TimeBonus.convertStep` is one `DoTimeBonus` step. `PlayerTimer.takeOff` takes the time off without expiring
    the timer, so the paused clock shows 000.
  - The time bonus waits for the course-clear jingle to play to its end. The touch sets `courseClearPlaying`, and
    `SoundPlayCompleteEvent(COURSE_CLEAR)` clears it (`LevelCompletion.subscribe()`, called by `GameEngine.simpleInitApp`
    once per engine; SMB3-68 replaced a 255-tick stand-in). `LevelMusic` plays the jingle itself on
    `LevelCardCollectedEvent`. Each bonus step plays `CASINO_BEEP`. Tests call the package-private
    `onSoundPlayComplete` to end the jingle on the tick they choose.
  - **How long the wait is (SMB3-73).** The ROM's wait is exactly the jingle: `SndCur_Music1` clears when Square 2
    reaches the segment's `$00` (`Music_EndSegment` → `Music_StopAll`, prg031.asm). `MUS1_COURSECLEAR` is
    `MS1_20SegHedr` (rest base `$30`, `M12ASegData16`, prg028.asm). Its Square 2 notes, with lengths from
    `Music_RestH_LUT` row `$30`, are 3 × 12, 24, 3 × 12, 24 + a 24 rest and 48 frames: **192 frames**.
    `MUS1_BOSSVICTORY` (the triple-match fanfare, `MS1_04SegHedr`, `M12ASegData15`) is 12, 24, 3 × 12, 36, 3 × 12 and
    96: **240 frames**. The port waits for the end of the Ogg file, and both files carried 1 s of silence after the
    tune (`course_clear.ogg` 4237.6 ms, sound until 3237.9 ms; `victory_fanfare.ogg` 5027.1 ms, sound until
    4024.8 ms), so the time bonus started about 60 ticks late after either. Both files are now cut at the end of their
    sound, 3240 ms and 4030 ms (see `kb/sound.md`): 194 and 242 ticks, the 15 ms lead-in and the last note's release
    over the tune. `LevelCompletionJingleLengthTest` keeps them within 4 ticks of 192 and 240.
  - The player's sprite X is `floor(X - screen left) & $FF`. `haltRunOff()` sets `PlayerRuntimeState.runOffHalted`,
    and `LevelScenePlayer.updateFrame` then only snapshots the position.
  - Three mixed cards go to the lives payout (SMB3-48, below) when state 5 ends, and a triple match plays the
    fanfare instead of the run-off.
- **Not ported:** `SND_LEVELBLIP` and the music (sound). The messages are SMB3-49, below.
