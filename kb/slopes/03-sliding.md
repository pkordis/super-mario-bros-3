<!-- Slopes (ramps) and sliding - Knowledge Base -->
## 3. Sliding

`LevelScenePlayerActionCapable.handleSliding`, run right after the collision pass. Velocities in sixteenths.

- **Start:** grounded on a ramp, Down held with neither Left nor Right, not carrying. All modes slide (dasm:
  `PowerUp_Ability` bit 1, prg000:558, rules out only Frog and Hammer). On flat ground Down still ducks; on a slope Down
  never ducks (`handleDucking`).
- **Spawned on a slope:** a player built at the scene's spawn point starts with `PlayerRuntimeState.spawnSlidePending`
  set (`initializePosition`). While it is set, the start above does not need Down: the first grounded frame on a ramp
  starts the slide, even after a short drop from the spawn cell onto the surface. Landing on flat ground, holding
  Left, Right or Up, or anything that stops a slide (`stopSliding`: a pipe exit, a warp arrival, a death) clears it.
  Once started it is an ordinary slide, so Down is never needed and Left, Right, Up or a jump end it for good.
  - dasm does it per level, not per spawn point: the header's `LEVEL4_INITACT_SLIDE` makes `LevelInit_StartSliding`
    (prg008:583-589) set `Player_Slide` to 1 at the level's start, if the suit can slide. The floor code then runs
    it like any slide (prg008:5979-6046), and `PRG008_AEA2` (prg008:3079-3097) ends it in the air or on Left, Right
    or Up. World 1-5 (`PRG/levels/Under/1-5.asm`) is the level that uses it, with its start on a slope. The project
    keys it to the spawn point being on a slope instead (the developer's rule), which needs no scene setting, and
    waits through the drop the original's start never has.
- **Each grounded frame** (`PlayerRuntimeState.advanceSlide`): slide += pull, clamp to +-64, one toward zero, X
  velocity = slide (dasm prg008:5985-6056). The slide starts from 0, not from the player's speed. Net +2 a frame on a
  steep slope, +1 on a gentle one, -1 on the flat: a slide coasts to a stop.
- **Ends** (`stopSliding`) when the player is airborne (jumping is allowed), holds Left, Right or Up (prg008:3079), is
  stopped by a wall (prg008:5756), enters a pipe or dies, or the slide reaches 0.
- **Against a wall the slide goes on in place** (SMB3-89). A wall that stops a slide while Down is held
  (`slideAgainstAWall`) leaves the player sliding against it: `PlayerRuntimeState.slidingAgainstAWall` keeps
  `isSliding` true, so the player is drawn sliding and a contact still counts as a slide, but X velocity stays 0, so
  nothing moves (a still player does not slip). It ends like any slide, and also when Down is let go, which stands the
  player up; pressing Down again starts a new slide. Without Down held, the wall ends the slide as before.
  - Why: the first version stopped the slide and let it restart. With Down held, it restarted from 0 every other
    frame: the pull stepped the player up to 5/16 px into the wall, the wall pushed them back and stopped the slide,
    so X saw-toothed over a pixel and the pose flipped between sliding and standing each frame.
  - dasm restarts the slide the same way (the wall clears `Player_Slide`, prg008:5752-5757, and a slide starts on any
    frame with only Down held on a slope, prg008:5979-6046, setting the slide frame each time). The wall push comes in
    the same frame as the move and X is drawn in whole pixels, so the player shows the slide frame and stays still.
    The wall check (`PRG008_BAB1`) runs before the floor code that restarts the slide (`PRG008_BBE0`), so by the
    end of the frame the player is sliding again, and objects meet a sliding player.
- **While sliding:** no tail attack (dasm masks B, prg008:1353), no duck, no run flag.
- **Drawing:** the movement is `SLIDING`, drawn with each mode's `sliding.png` (`renderSlide`). The art in the repo is a
  placeholder (a copy of the duck frame, the still frame for small).

### Sliding into enemies

`ActiveObjectGrid.dispatchDirectionalPlayerCollision` sends every contact of a player sliding on a slope
(`isSlidingOnASlope`: sliding, and the ground under the player has a pull) to `onSlidInto` instead of the stomp test.
A slide that has coasted onto flat ground is still drawn sliding, but its contacts go through the ordinary dispatch
(SMB3-94): a grounded enemy hurts the player, a still shell is kicked. `EnemyLevelObject.onSlidInto`:

- Stompable enemies, shells included (still or kicked), are killed with `onStruckByKickedObject`, knocked with their
  own X velocity plus half the player's (dasm prg000:3682-3729), for 100 points, with the kick sound. No bounce, and
  the slide goes on.
- A winged enemy (`isWinged`: Para-Goomba, Koopa Paratroopa) is killed only if `isGrounded`; in the air it hurts the
  player.
- An enemy that cannot be stomped (the piranha family) gets its usual `onPlayerOverlap`, which hurts.
- Getting hurt does not end the slide (dasm never touches `Player_Slide` on a hit).

This follows the ticket, not dasm. In dasm the slide runs the stomp test first (`PRG000_D218`) and kills only when
that changes the enemy's state: a flyer loses its wings instead (`OCSPECIAL_KILLCHANGETO`, prg004:114), and on flat
ground the test usually fails, so the player is hurt. dasm's slide kills pay `Score_Get100PlusPts(Kill_Tally)`, but
the tally resets on every grounded frame (prg008:5944), so 100 each.

The flat-ground rule (SMB3-94) is the port's stand-in for that stomp test. dasm keeps `Player_Slide` running on the
flat (the floor code adds the slope's effect, 0 there, and takes 1 off, prg008:5979-6046), and the contact still goes
through `PRG000_D218` (prg000:3688-3700). The stomp needs the player's top at least 19 px above the enemy's
(prg000:3790-3810): going downhill the enemy is lower and it passes, on the flat it fails and
`Object_HoldKickOrHurtPlayer` hurts the player.
