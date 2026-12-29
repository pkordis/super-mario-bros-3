# Boom Boom - Knowledge Base

The mini-fortress boss (SMB3-131). Research is in the Jira ticket SMB3-131, "dasm findings"; the port is below.

---

## Placing him

- Two enemy types share the level object type `BOOM_BOOM`: `BOOM_BOOM` ("Boom Boom - Bouncing", mode
  `BoomBoomMode.BOUNCING`, the default) and `BOOM_BOOM_FLYING` (mode `FLYING`). Make one stamp of each with Create
  Enemy from Image, from a 32 x 32 picture (`sprites/enemy/boomboom/normal/boomboom_7.png`, the crouch, works).
- Choose the **bottom-left tile** as the rendering starter: `BoomBoom.position` is a 16 x 16 box at the bottom centre
  of his picture, 8 pixels right of the starter (`init`), so the shared terrain probes (`isWallAhead`, `findLandingY`)
  work on his lower half.
- Removing what lies under him is left to the designer, as for every enemy.

## The sprites

`dev-toolbox/image/extract_boom_boom.py` writes everything into `sprites/enemy/boomboom/normal/` and its color variant 1, `1/`:

- `boomboom_0..21.png`, 32 x 32: the body (two 8 x 16 columns, the right one the left mirrored, 8 pixels in) from the
  original's per-frame pattern table, and one arm each side with its own drop per frame. Patterns `$40-$7F` come from
  CHR bank 4, `$80-$BF` from bank 77 (`$4D`, set by his own code), `$C0-$FF` from bank 51 (`$33`). Sprite palette 3:
  `0F 36 27` plain, `07 36 27` fortress.
- Frames: 0-5 walking, 6 and 10 getting up, 7 crouching / spikes, 8-9 squashed, 11 tensing, 12-17 flying, 18-19
  squashed with wings, 20-21 unused.
- `boomboom_flash_0..3.png`: frame 8 in each of the four sprite palettes, for the flashing before the explosion.
- `ball.png`, 16 x 16, patterns `$BD $BF` of bank 19, sprite palette 1; `star_0..3.png`, 8 x 16, pattern `$73` of
  bank 4, in each sprite palette.
- The original's body is drawn left-right symmetric whichever way he moves; the port never mirrors him.

## The fight (`BoomBoom`, `BoomBoomPhase`)

Values are the original's, in 1/16 pixel per tick; the ticks are the level's frame counter where the original uses
its frame counter.

- **WAITING.** Crouched (frame 7). He wakes when the camera's centre comes within 7 pixels of his centre, crosses it,
  or cannot come closer (clamped at the level's edge) with his whole picture in view. That works from either side;
  the original only waits for the camera to scroll left onto a room at the level's left edge.
- **The lock.** On waking the camera's X and Y are pinned (`CameraState.lockAt`; the next player spawn sets the scroll
  providers again). The scene is then narrowed to the view for the players, as if it had been resized:
  `StaticEnvironmentCollisionGrid.keepPlayersBetween(first, last)` makes every column outside the range a wall to a
  player, exactly like the cells beside the level, so the player stops flush against it and nothing pushes it. The
  range is every column the view shows, partly shown ones included (`floorDiv(left, 16)` to
  `ceilDiv(left + width, 16) - 1`), so the player can never end up inside the new wall; with a view not aligned to the
  tiles, it can go up to 15 px past the view's side. Enemies are not affected, and the grid is rebuilt with the next
  scene. The original instead stops the player at the screen edges in every scene (`Player_DoScrolling`, prg008).
  He turns at the walls and at the view's edges (picture left under 8 pixels moving left, past view width - 32
  moving right).
- **HOLDING.** Every tick the closest player's horizontal speed is 0, the barrier. When that player is on the ground:
  the P-switch window is reset, `BossBattleStartedEvent` (`LevelMusic` plays `KOOPA_KIDS`), and the fight starts with
  the get-up.
- **The get-up** (`getUpTicks` counting down, `GET_UP_FRAMES[ticks / 8]`): from 47 after a stomp or the start, from 63
  for the spike show. Frame 7 shows for 32 ticks; touching him then hurts, a stomp included. At 16 he hops (`-45`,
  `+/-16` at the player). Every other tick his speed across drops by 1.
- **PRIMARY_ATTACK.** `+/-16` at the player, re-aimed every 64 ticks; every 256 the spike show after a `+/-32` slide.
- **SECONDARY_ATTACK, bouncing.** On the ground he re-aims every 64 ticks and, when `(ticks + 31) & 127 == 0`, tenses
  24 ticks (48 in World 1, `PlayerData.world == 1`): frame 11, drawn 2 pixels lower, no move, slowing by 1 every 4
  ticks. Then `-96` up, `+/-16` across. In the air his speed across is applied twice a tick.
- **SECONDARY_ATTACK, flying.** No gravity. Across: accelerates by 1 towards the player up to `+/-32`, turning at the
  view's edges only. Heights are measured from the top of his room, 112 pixels above where he stood waiting
  (`heightInTheRoom`; the original's arena floor puts his top at 112). Hovering: above 16 he heads down at `+16`,
  below it up at `-16`, changing by 1 a tick; while above 32, every 256 ticks he plans a dive: still for 24 ticks
  (frame 12), then straight at the player at speed 32 until 80, and then a 1 in 4 chance of the spike show, which falls
  under gravity. Flight frames 12-17 every 4 ticks hovering, every 2 diving. The dive's direction is the normalised
  line to the player; the original's path routine was not ported.
- **FINAL_ATTACK.** The walk frames twice as fast; on the ground `+/-32` (24 in World 1) at the player every 32 ticks.
- **Not ported:** the ice behaviour (accelerating instead of setting speeds, tileset 11), bumping blocks with his head
  (he bounces off ceilings at `+1`), the original's bounding box.

## Stomps, hurts and weapons

- A stomp needs the player at least 8 pixels above his picture (`getStompReferenceTop` is the top + 11, against the
  grid's 19) and not rising. On frame 7 it hurts instead. Otherwise `ENEMY_STOMP`, the player bounces at `-3`, and
  1000, 2000 or 4000 points; after the first two he stops and lies squashed 48 ticks (frames 8/9 every 4 ticks,
  winged for the flyer), harmless and not hittable, then gets up from 47. The third starts `DYING` for 128 ticks.
- Side contact hurts, as for any enemy. Five fireballs start `DYING` for 80 ticks. The tail, shells and a star do
  nothing (`isKilledByRammedObject` is false).
- `DYING`: frame 8 drawn in sprite palette `ticks % 4` (`boomboom_flash_*`).

## The explosion

When `DYING` ends (`explode`): `CANNONBALL` (the project's file for the original's explosion sound), the level timer
pauses, the backdrop cycles for 16 ticks, the switch-block puff plays at the ball's spot, and `BoomBoomExplosion`
throws 8 stars from his picture's left + 4, top + 16: speeds `-32, -23, 0, 23, 32, 23, 0, -23` down, the same turned
two places across. They move on every tick for the first 16 of their 63 ticks, then every 2nd, 4th and 8th, and
change palette every 4 ticks.

## The ball

- He becomes the ball in place (`BALL`): a 16 x 16 box at his body's top, thrown up at `-56` under gravity, bouncing
  at a quarter of its landing speed until that is under 3.
- The ball cannot be hit (`isHittable` is false) but stays in the collision pass (`EnemyLevelObject.isTouchable`, which
  `EnemyMotionManager` checks before inserting an enemy into the broad phase).
- It is drawn in sprite palette 1, as the original sets it: in the World 1 fortress's object palettes that is dark
  red, white and red (`06 30 16`), so it is red with a white question mark.
- Touching it while it is not rising starts `BossVictory` (`game.level.completion`): `BossVictoryEvent`
  (`LevelMusic` plays `VICTORY_FANFARE` as a jingle), the player stands still, the backdrop cycles 30 ticks, the time
  turns into score once the jingle is over (`TimeBonus`, `CASINO_BEEP`), 64 ticks later `LevelCompletedEvent`.
- Once taken, the ball is hidden (the original deletes the object); Boom Boom stays alive to run the victory.
- The touch holds the player still (`holdStill`, `PlayerRuntimeState.heldStill`): input is ignored and the X speed
  is zeroed every tick, but the rest of the update goes on, so gravity, collision, the flight countdown and the
  P-meter carry on. With B released the meter drains a step every 24 ticks from the touch. Every suit is drawn with
  its standing picture, in the air too (`BaseLevelScenePlayerAnimator.renderHeldStill`). The original does the same:
  `ObjNorm_BoomBoomQBall` (prg003.asm) sets `Player_VibeDisable` each tick, `Player_Control` (prg008.asm) clears the
  pad and `Player_XVel`, `Player_PowerUpdate` still runs, and `Player_SetSpecialFrames` forces
  `Player_VibeDisableFrame`, the suit's standing frame. The card's fanfare uses `standStill` instead, which freezes
  the player and the meter.
- `BackgroundColourRotation` cycles `$26 $2A $22 $36` (orange, green, purple, pink in Mesen's palette) a tick each.
  The original changes the backdrop colour, which every air pixel uses. The project's air is a baked layer drawn
  over the view port, so the rotation swaps the `AIR` layer's material (and its moving part's, if any) for a clone
  without the texture, filled with the colour, sets the view port's background too, and puts both back at the end.
- The original's slower fade-out on the way to the map is not ported; the level ends as after a card.
- Back on the map the fortress crumbles and opens its lock: `kb/world-map-runtime.md`, section 16.

## Tests

`BoomBoomTest` (waking from either side and at the level's edge, the barrier, the spikes, the stomps and scores, the
bounce and the World 1 tense, the flight and dive, the explosion, five fireballs, the ball), `BoomBoomExplosionTest`,
`BackgroundColourRotationTest`, `BossVictoryTest`, `LevelMusicTest.theBossMusic`.
