# Time-up death - Knowledge Base

What happens when the level's clock runs out (SMB3-125): the player dies whatever the suit, and once the body has
fallen off, TIME-UP rises into the view and holds before the level ends as a death.

---

## 1. What the original does [research]

- **The trigger** (`Player_Update`, prg008, `PRG008_A427`): when `Level_TimerMSD | Level_TimerMid | Level_TimerLSD`
  is 0, the clock is enabled (`Level_TimerEn & $7F`), the game is not halted and the player is not already dying, it
  calls `Player_Die` and sets `Player_IsDying = 3` (time up), `Event_Countdown = $50` (80 frames). It also sets
  `Pipe_PlayerX` and `Pipe_PlayerY` to `$FF`: they are reused as the text's line and speed.
- **`Player_Die`** (prg000) is every death's: `MUS1_PLAYERDEATH`, the star, the shoe, the statue, the flashing
  invincibility and the P-Switch cleared, `Player_QueueSuit = 1` (small on the next frame, whatever the suit, with no
  power-down), `Player_YVel = -$40`. The only frame drawn is `PF_DIE` (`$4B`), the frame of a death by an enemy.
- **Unlike a death by an enemy:** the body holds still for 80 frames instead of 48, and the main loop skips the
  objects, scores, effects and auto-scroll entirely (prg030), so the rest of the level is frozen.
- **The clock** (`StatusBar_Fill_Time`, prg026) steps every 41 frames (`Level_TimerTick` reloaded with `$28`); the
  hurry-up at 100 is `MUS1_TIMEWARNING`. Nothing else happens at 0.
- **The message** (`Player_Die_TimeUp`, prg029, `PRG029_D729`): once the body reaches the bottom band of the screen
  (`Player_SpriteY & $F0 == $B0`), the body is no longer drawn and seven 8 x 16 sprites spell **TIME-UP**, with a
  hyphen (`TIMEUP_Sprites`: T `$21`, I `$23`, M `$25`, E `$27`, - `$29`, U `$1D`, P `$1F`), sprite bank `$32`, sprite
  palette 1, at X `$60` to `$90`, 8 px apart (`TIMEUP_SpriteXs`). On each frame the speed goes down by 1 (from `$FF`,
  so the first step is -2), and while the line is `$60` or more it moves by the speed and `Event_Countdown = 112`.
  The line goes 255, 253, 250, 246 ... 103, 85: it stops on the 17th frame at 85. The countdown then runs out 112
  frames later, and the level exits to the map (`PRG029_D6FB`): the fade out, then a life is lost.
- The exit is timed by `Event_Countdown`, not by the death music.

## 2. The port

- **The death** (`LevelScenePlayerRuntimeStateAware.dieByTimeUp`): a player already dying is left alone. Otherwise
  the mode becomes `SHRUNK` at once (`setMode`, no transition), and the throe starts as `die()`'s does
  (`startTheThroe`), with `PlayerDeathKind.TIME_UP`, an 80-tick pause (`PLAYER_TIME_UP_DEATH_PAUSE_TICKS`), the
  flashing ended, the rise at -4 and the same gravity. `PlayerRuntimeState.isDeathPausing` covers both kinds, and the
  animators draw the dead frame for any death. A death halts gameplay, so everything else freezes.
- **The trigger** (`TimeUp`, one per engine, `game.player.level.death`): `PlayerTimer` publishes
  `PlayerTimerExpiredEvent` on the step that reaches 0, and only ticks while gameplay runs, so the player is never in a
  pipe, a transition or a death then. `TimeUp.onTimerExpired` kills every `LevelScenePlayer`.
- **The message:** the body falling off the level (`PlayerDeathFallEndedEvent`, as for the throe) starts it at line
  `START_Y` = 255 with speed -1. `TimeUp.tick`, called by the engine on every level tick, halted or not, follows the
  original's step above: the speed goes down first, the line moves while it is `STOP_LINE` (96) or more, and from then
  `HOLD_TICKS` (112) ticks count down. The last one publishes `TimeUpEndedEvent`. `reset()` runs with each `buildLevel`.
- **Drawing:** `TimeUpOverlayState` is a post view over the game area (like the level completion's messages, before
  the fade, so the fade darkens it) with one 56 x 16 quad, `sprites/effect/time_up/time_up.png`, at X 96 and the
  message's line. It hides while the message is not shown; below line 192 it is outside the game area.
- **The end:** `PlayerDeathSequence` ends a `TIME_UP` death on `TimeUpEndedEvent`, with `PlayerDiedEvent`, whatever the music
  and the body. In Run Level that restarts the level; in the World Map Tester it costs a life
  (`kb/world-map-runtime.md`, section 3).
- **Difference:** the message starts when the body is a tile below the level (`hasFallenOffLevel`), not at the
  screen's bottom band; on a level whose bottom is below the view that is a little later.
- **Tests:** `PlayerTimeUpDeathTest`, `TimeUpTest`, `PlayerDeathEventChainTest`.
