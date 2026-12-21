<!-- Note block (SMB3-82) -->
## 9. Warp note block (SMB3-116)

`BlockType.NOTE_BLOCK_WARP` (`LevelObjectTypeSingleTiled.NOTE_BLOCK_WARP`). A note block hidden until the player
finds it; launched off it with a boosted jump, the player flies up out of the screen and through the block's warp
portal (`VirtualObjectType.PORTAL_WARP`) to wherever that portal links, the original's coin heaven.

### Behaviour

- **Hidden at the start**, whatever the record says: `Block.configure` sets `invisible` itself, with no warning (the
  other note blocks still refuse the flag and log it). Hidden, it is air for the player and every object, and it is not
  drawn: the hidden-object path of `kb/invisible-block.md` (`isHidden()`, `isCollidable()` false,
  `eraseHiddenObjects`, no animator registration).
- **Revealed** only by the player's head while rising (`isHeadInHiddenObject` → `onCollisionFromBelow`) and by the
  tail (`resolveTailAttack` → `onTailAttack` → `strikeFromTheSide`). A kicked shell never reveals it
  (`onKickedObjectStrike` returns early while hidden, and a shell only strikes solid tiles anyway); landing on it,
  walking or falling through it does nothing.
- **On reveal** (`Block.revealIfHidden`): `invisible` is cleared, the block is registered with `WarpNoteBlockAnimator`
  (its own look, see section 3) and the animator's current frame (`SingleTiledObjectAnimator.getCurrentFramePixels`) is
  baked into its INTERACTIVE_OBJECTS cell, all before the bounce starts: the bounce saves the cell's pixels when it
  starts and puts them back when it ends, so the cell has to show the note block by then. The bounce is then the one
  of a note block struck from below or by the tail: up, `BLOCK` (`onCollisionFromBelow`'s, or `strikeFromTheSide`'s for the
  tail), the push (`bounceOffBumpedBlock`). Never a reward.
- **Revealed**, it is a note block in every respect (bounce from below and from the side, the ride, the plain launch of
  -3.5, P-Switch, animator), except the boosted launch.

### The launch

- `Block.onCollisionFromAbove` passes `blockType == NOTE_BLOCK_WARP` to
  `NoteBlockBounceMotionManager.spawnBounceDown(..., warp)`, which keeps it in the `Bounce` record.
- At the end of the ride, `launch` reads the boost: plain is -3.5 as on any note block; boosted off a warp block calls
  `LevelScenePlayer.beginWarpAscent(cell)` instead of the -7 launch. Every later boosted launch off it warps again.
- The portal: the running scene's portal (`LevelScene.getPortals()`) of type `PORTAL_WARP` whose `coordinates` are the
  block's cell. Missing (scene not saved, or authored without one): the request carries a null portal id, and
  `PortalTransit` restarts the level, as for an unlinked pipe.

### The ascent

`LevelScenePlayerWarpCapabilities`, state on `PlayerRuntimeState` (`warpAscending`, `warpPortal`, `warpYVelocity` in
sixteenths of a pixel a tick). It owns `LevelScenePlayer.updateFrame` like going into a pipe, but does not halt
gameplay: the timer and the enemies go on.

- Start (`beginWarpAscent`): `VINE`, the carried object is let go of (`releaseCarriedObject`), standing up, airborne,
  DX 0, DY -127/16; `CameraState.hold()`.
- Each tick (`tickWarpAscent`): Y moves by the velocity, which then rises by one sixteenth (-127, -126, ...). No
  gravity, steering, collision or input (jump and B presses are consumed and dropped), not hurtable
  (`isHurtable`), no pickups, not thrown by a bumped block, rewards give only their sound.
- The camera holds on both axes, flight time or not: X by `hold()`, Y because the vertical scroll's `hold()` runs every
  tick and its `update` is not called; an auto-scroll does not advance.
- When the feet (Y + 32) are above the view's top (`getViewTopPixels`: the vertical scroll's `getViewTop`, or the
  auto-scroll's top), `PortalTransitRequestedEvent(portal id, input handler id)` is published once
  (`warpTransitPublished`), and the player waits where it is for the fade.

### The arrival

- `PortalTransit.arrive` picks the arrival by the destination's virtual object type: a pipe portal (`isPipe()`, or no
  type, as saved before warp portals existed) keeps `beginPipeExit` + `centreVerticalScrollOn`; any other one
  `beginWarpArrival`. A pipe may lead to a warp portal and a warp block to a pipe: the destination decides.
- `beginWarpArrival(portal)`: the pipe and warp states are dropped (both transit flags too); the box's left edge on
  the portal's, Y = row × 16 + 48 (the feet 4 cells below the portal's bottom edge); at rest, airborne, in front;
  `CameraState.setTarget(node)`; unless a camera timeline drives Y, the vertical scroll is snapped (`snapTo`) on the middle of
  the rise, with the peak kept in the dead-zone band.
- `tickWarpArrival`: only a snapshot while `FadingEngine.isHaltingGameplay()`. Then 47 ticks of DY -47/16 easing by a
  sixteenth to 0 (70.5 px in all), so the feet peak 6.5 px above the portal's bottom edge, inside its cell. No input,
  DX 0, no collision, not hurtable, gameplay not halted; an auto-scroll advances. Then normal physics, falling from
  rest. The timer carries over (`LevelRunStart.carryOver`).

### Implementation map

| Concern | Where |
|---|---|
| Hidden at the start, reveal, bake, ride flag | `game/object/level/block/Block` (`configure`, `revealIfHidden`, `onCollisionFromAbove`) |
| Animator | `WarpNoteBlockAnimator`, `WarpNoteBlockBounceAnimation` (picked by `NoteBlockBounceMotionManager` from the `warp` flag of both spawns), `SingleTiledObjectAnimator.getCurrentFramePixels` |
| Launch choice | `NoteBlockBounceMotionManager.launch`, `Bounce.warp` |
| Ascent, request, arrival, rise | `game/player/level/LevelScenePlayerWarpCapabilities`; routed from `LevelScenePlayer.updateFrame` |
| State | `PlayerRuntimeState` (`startWarpAscent`, `startWarpArrival`, `stopWarping`, `isWarping`) |
| Guards | `isHurtable`, `canPickUpCarriable`, `onRewardConsumption`, `bumpThePlayersOnBumpedBlocks` |
| Arrival by portal type | `game/level/portal/PortalTransit.arrive` |

### Research (dasm)

- The hidden note tile sits below the solid threshold of its quadrant in the tile attribute tables, so every solidity
  check reads it as air (smb3.asm tiles 3641-3687).
- `Level_DoBumpBlocks` (prg008.asm:4936): it answers only to hit-enable %0010 (the head while rising) or to the tail's
  all-bits slot; nothing comes out of it.
- After the bounce it becomes the visible "coin heaven launcher" note block, with the note block's patterns, which
  reacts on all four sides (%1111) where a plain note reacts top and bottom (%0011).
- `ObjNorm_BounceDU` (prg001.asm:1032-1109): the end of a sinking bounce sets the plain -$38 launch, the boosted -$70,
  and for the launcher note block out of water `Level_CoinHeav` = $80 and the vine sound.
- `Level_CoinHeav` (prg029.asm:995-1032): every frame the held object is let go of, X velocity 0, the flag is
  incremented and becomes the Y velocity. Once the player is above the level's top, junction 3 (`LevelJct_General`,
  prg026.asm:1763) with the timer kept.
- Arrival: the junction start Y $180 (`LevelJct_YLHStarts`, prg026.asm:1757: row 24's top, the feet on the bottom
  row's top edge) and X column 8 (1-3) or 7 (1-5); the flag is $D0 there, carrying on as a soft rise from -47 easing
  to 0.
- The project has no water, so the "out of water" condition always holds.

Project choices: no collision during the ascent and the rise (the original still runs the player's control code after
forcing the velocity); the arrival is placed relative to a portal instead of a junction start; the trip starts when
the player leaves the top of the screen instead of the top of the level.

### Tests

`WarpNoteBlockTest` (hidden, revealed by head and tail, not by a shell or a landing, animator and bake before the
bounce, no reward, a revealed block's ride knows it warps), `NoteBlockBounceMotionManagerTest` (plain and boosted
launch on a warp and a plain note block), `PlayerWarpTripTest` (the start, the velocity sequence, input ignored, the
carried object, the camera hold with fly time, one request above the view, a missing portal, the arrival placement,
the 47-tick rise after the fade-in, the auto-scroll during the rise), `PortalTransitTest` (pipe or warp arrival by the
destination).
