# Mini-goomba dispenser (SMB3-93)

A Para-Goomba whose enemy record (stamp) has `data.miniGoombaDispenser = true` (the boolean, or the text `true` the
editor's data table stores) flies above the player and drops mini-goombas on them. Stomps, tail hits, shells, stars
and bumps work as on any Para-Goomba: it loses its wings and becomes a Goomba.

## The dispenser (`ParaGoomba`)

Three phases in turn, in place of the hops. `dispenserTimer` counts down one a tick; `dispenserClock` and
`dispenserTurnClock` are 8-bit tick clocks.

| Phase | What it does | Leaves when |
|---|---|---|
| `FLUTTER_DOWN` | Moves sideways at 8 facing the player, falls with gravity 3 less a lift of 2 (net +1 a tick), collides with the level like a Goomba, turns at walls. Faces the player every 64 ticks it is grounded. Wings up in the air and in the last 32 ticks of the timer, down while grounded before that. | It is grounded and the timer is 0. The timer is 0 on a fresh one, so the first landing leaves at once. |
| `FLY_ABOVE_PLAYER` | Ignores the level. Y velocity -16 and it is moved **twice** a tick, so it climbs 2 px a tick. Once it is 56 px or more above the closest player it slows by 1 a tick instead. | The Y velocity reaches 0. |
| `DROP_MINI_GOOMBAS` | Bobs at Y velocity +-8, 16 ticks each way. Drops one mini-goomba every 32 ticks of `dispenserClock`, which is 4 in the 128 ticks of the phase. | The 128 tick timer runs out: back to `FLUTTER_DOWN` with a fresh 128 tick timer. |

Both flying phases chase the player sideways: X velocity accelerates by 1 a tick towards 20 in the facing direction,
and it faces the player again every 64 ticks. A mini-goomba is dropped 4 px right and 4 px below the dispenser.

**Budget.** The original has no limit besides its six special-object slots. This port limits the clinging ones to
`MiniGoombaMotionManager.MAX_CLINGING` = 4 per player, and a dropping phase may drop at most `4 - P`, P being what
the closest player has clinging when the phase starts. This is the rule from play testing.

**Not as the original.** In `FLY_ABOVE_PLAYER` the original keeps incrementing the Y velocity byte when the player is
more than 56 px *below* the dispenser as it lands, which wraps; here a velocity that is not rising simply counts as
stopped.

## The mini-goomba (`minigoomba` package)

`MiniGoomba` is one of three phases. Its position is the origin of the 8x16 cell the sprite fills; most of the figure
is in the cell's lower half.

- **Falling.** Moves, then Y velocity +1 up to 16, then X velocity +-1 flipping direction each time it reaches +-16:
  it sways side to side as it falls. It ignores the level. Gone when it falls out of the level or past the screen's
  deletion edges.
- **Contact.** `MiniGoombaMotionManager` tests every falling one against the players with the shared projectile window
  (`ThrownProjectile.overlaps`; `MiniGoomba` is a `ThrownProjectile`, as the piranha fireball and the boomerang are,
  all three the same special-object routine): Y within `[top + 2, top + 24)` of a large player and
  `[top + 10, top + 26)` of a small or ducking one (`LevelScenePlayer.isCompact`), X within `[left - 6, left + 10)`.
  A star-invincible player (`isPuffedBy`) turns it into a puff with the kick sound (`ThrownProjectile.puff`, the
  31-tick special-object puff, as the original's `SOBJ_POOF`; before SMB3-113 it just vanished). Otherwise it clings,
  unless four already do. The original tests every other tick. It does not take a `ProjectileSlots` slot: clinging,
  the budget and its removal rules stay in its own manager.
- **Clinging.** `X = player X - 3 + wave(ticks & 31)`, `Y = player Y + wave((ticks >> 2) & 31)`, or
  `8 + wave / 2` for a small or ducking player. `wave(n)` rises 0 to 15 for n below 16, then 16 down to 1: a
  triangle. Drawn in front of the player for 16 ticks and behind for 16, the ring's members out of step.
  Stickiness starts at 5, gains 1 each 16 ticks of the level frame counter while below 5, and loses 1 on each tick
  the player's `shakeInputs` changed. At 0 it is shaken off. The player's jump and tail attack presses count
  (`PlayerRuntimeState.registerShakeInput`); the original counts any newly pressed button.
- **Dead (shaken off).** Thrown at Y -32, X +-8 at random, gravity 2 a tick up to 110, drawn upside down (the whole 8x16 cell is flipped). No score.
- **Sprite.** `sprites/enemy/minigoomba/minigoomba.png`, 8x16, from `dev-toolbox/image/generate_mini_goomba_sprite.py`.
  `MiniGoombaAnimator` mirrors it for 8 ticks
  of every 16.

## The player

`MiniGoombaMotionManager` sets `PlayerRuntimeState.miniGoombasClinging` every tick.

- **Walking.** On the ground the top speed, walking or running, is `{22,21,20,19,18,17,16,15,14,13}[n - 1]` sixteenths
  of a pixel a tick (`LevelScenePlayerMoveCapable.clingingTopSpeed`).
- **Jumping.** After the air physics, a rising player whose speed is at or below `{48,50,52,54,54,54}[n >> 1]`
  sixteenths a tick is sent down at 2 px a tick (`cutJumpShortWhileClinging`). A jump launches at 56 to 64, so with
  one clinging it is cut after 8 frames of holding jump, and sooner with more or without holding it.
- Dying, a star, or the level restarting lets go of every one.
- Water is not covered: the port has none.

## Original game

- prg004 `ObjNorm_ParaGoombaBomber`, `Paragoomba_FlutterDown`, `Paragoomba_FlyAbovePlayer`,
  `Paragoomba_DropMicrogoombas`, `Paragoomba_SpawnMicroGoomba`; prg007 `SObj_Microgoomba`, `SObj_PlayerCollide`,
  `SObj_ApplyXYVelsWithGravity`, `SpecialObjs_UpdateAndDraw`; prg008 `Player_GroundHControl` and
  `Player_JumpFlyFlutter` with `Player_UphillSpeedVals` and `PRG008_AC22`.
- The stuck count and the uphill walking index are one variable, which is why walking and jumping change together.
