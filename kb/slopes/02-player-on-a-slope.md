<!-- Slopes (ramps) and sliding - Knowledge Base -->
## 2. Player on a slope

All in `StaticEnvironmentCollisionGrid.handleCollision`. Values in px/frame.

- **When:** `isNearRamp` - a ramp in the feet columns (x+4..x+11) within 10 px above or 6 px below the feet. Otherwise
  the flat, tile-based resolution runs exactly as before.
- **Surface:** one probe under the centre of the feet, (8, 32) (`SLOPE_FEET_PROBE`), as dasm's sloped probe table
  `TileAttrAndQuad_OffsSloped` (prg008:4170) does. Ground is pixel-precise: a ramp pixel is solid at or below its
  surface depth (`SlopeProfile.isSolidAt`).
  - Feet inside the ground: the player is pulled up to the surface, at most 10 px (`SLOPE_CLIMB_LIMIT_PIXELS`), and at
    most 5 px onto flat ground (`FLAT_SNAP_LIMIT_PIXELS`, the flat resolution's own limit).
  - Feet in the air while grounded: the player is pulled down onto ground up to 6 px below (`SLOPE_STICK_PIXELS`),
    which is how a downhill walk stays on the surface. dasm does it by stepping a row down (`Slope_CorrectL` = {-1, 16},
    prg008:5554).
  - Nothing within reach: the flat resolution decides (a foot on a flat ledge holds the player up; otherwise they fall).
    Near a ramp, its feet probes ignore ramps, so a foot over a ramp never lands the player on the ramp tile's top.
  - A player can land on a slope while still rising slowly: Y velocity >= -1.75 (dasm: `>= -$1C`).
- **In-front probes:** near a ramp they sit higher, at Y+24 and Y+12 (Y+24 and Y+23 small), from dasm's sloped table,
  so the rise ahead is not a wall. A ramp is never a wall, and neither is solid ground that a ramp on that side leads
  up onto (`isClimbableFromTheSide`): a walker climbing fast sinks into the slope for a frame and would otherwise meet
  that ground from the side. A solid tile with a ramp *on top of it* stays a wall from both sides. It is a step reached
  from the flat, and treating it as climbable let the player walk into it, where the ramp above the head started the
  emexit push.
- **Pull:** while grounded on a ramp, `PlayerRuntimeState.slopePull` is set to the slope's pull in sixteenths, signed
  by the downhill side: 3 steep, 2 gentle (`Slope_PlayerVel_Effect`, prg000:91). The next position step adds it while
  the player moves (`LevelScenePlayer.updateFrame`), without changing the stored velocity (dasm `PRG008_A8F9`,
  prg008:1830). A still player does not slip.
- **Uphill:** moving against the pull (`isWalkingUphill`). The top speed becomes 13/16 walking and 22/16 with B
  (`PLAYER_TOP_UPHILL_*`; dasm `Player_UphillSpeedVals`, prg008:2317), whatever the P-meter. Acceleration is
  unchanged, so a faster player slows at the normal deceleration. The run flag is not set, so the P-meter drains
  (prg008:2353). The walk animation ticks once more per frame (`renderWalkRun`).
- Jumping is unchanged; the jump force is picked from |X velocity|, so uphill jumps are lower.
