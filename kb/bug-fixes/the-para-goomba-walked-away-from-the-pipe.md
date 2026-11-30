# The Para-Goomba walked away from the pipe for good (SMB3-95)

**Reported as:** the Para-Goomba turns towards the closest player less often than in the original game.

**Reproduction:** the first red Para-Goomba of World 1-2 (dasm placement column 57, row 21). With the player
standing on the pipe at columns 60-61, the original keeps coming back to jump at the pipe. The port bounced off the
pipe once and walked away for good.

## How it was found

The turning rule was never the problem. The turn compares X only (`Level_ObjCalcXDiffs`, prg000 $DD2C), once every 64
ticks and only on a tick that touches the ground, and `ParaGoomba.faceClosestPlayer` does the same.

Reading dasm and probing the port did not show the difference, so the original was recorded instead: a Mesen trace of
the original game (`dev-toolbox/emulator/trace_objects.lua`), 612 frames with the player standing on the pipe at
X 965. The trace was replayed through the port's `ParaGoomba` on the stored 1-2 terrain, seeded from its first frame,
and compared frame by frame.

In the original, the Para-Goomba runs a 128-frame loop between X 912 and 945: a grounded beat at X 912 turns it
right, it reaches the pipe 65 frames later and turns off it, and it walks back to X 912 in time for the next grounded
beat. The 64-tick beat between, at the pipe, falls while it is in the air and changes nothing. Turns at frames 44 R,
109 L, 172 R, 235 L, 300 R, 365 L, 428 R, 491 L, 556 R.

## What was actually wrong

Two deviations in the port, both on the slope left of the pipe:

- **Walk speed on slopes.** The port slowed the Para-Goomba to 6 uphill on a gentle slope and 5 on a steep one, the
  ground Goomba's rule (`ObjNorm_GroundTroop`). `ObjNorm_ParaGoomba` sets the X velocity to ±8 every tick whatever
  the ground (`PRG004_AE9A`), and so does the mini-goomba dispenser (`PRG004_AFAC`); the trace shows 8 on the slope.
  The port fell 2 px behind within 4 ticks of walking up it.
- **Landing in the air near a ramp.** `findLandingY` pulled a falling object down onto a ramp, or the flat ground
  beside one, from 2 px above it, the stick distance meant for walking down a slope. dasm lands an object only once its
  feet reach the surface. The port's little hops near the slope were 15 ticks instead of 18, so its big hop came 5
  ticks early and its hop cycle no longer lined up with the grounded beats. Fixed in two steps: first by applying the
  pull only to an object that was on the ground, then by porting the original's rule itself, the remembered
  `Objects_Slope` (see `kb/slopes.md`, "Following a ramp"). With the second, every hop in the replay launches on the
  same frame as in the original.

With both fixed, the replay turns on the same frames as the original, to within 1 frame (the trace had no sub-pixel
positions to seed from), over the whole trace. Before, it went over the pipe at frame 145 and the loop was gone.

Also changed on the way, matching the original but not the cause:

- The first red Para-Goomba's stored placement was moved from (914, 337) to its cell, (912, 336), with
  `dev-toolbox/db/move_enemy_placement.py` (backup `~/smb3-db-backups/levelScenes-20261129-194605.json`).
- The wall turn now comes after the grounded re-face in the same tick (`PRG004_AED4` before `PRG004_AF11`;
  `PRG004_AFE5` for the dispenser): `moveHorizontally` only records `wallContact`, and `turnAroundAtAWall()` turns it
  at the end of the tick.
- The camera's horizontal scroll window (`LevelSceneHorizontalScroll`, see `kb/camera.md`).

## Still open

The loop drifts. The hop cycle is 131 ticks and the loop 128, so the grounded beat at X 912 comes 3 ticks later into
the big hop's cooldown each loop, and about 900 frames into the trace it falls during the big hop instead. Run on
past the trace, the port then leaves the loop and walks down the hill, where the camera deletes it. The recording
ends before that point, so whether the original leaves the loop there too is not yet known. A longer trace answers it.

## Tests

`EnemySlopeTest.aParaGoombaWalksUphillAtItsFlatSpeed`, `EnemySlopeTest.aFallingGoombaIsNotPulledDownOntoTheGround`,
`EnemySlopeTest.landingKeepsHowFarToFollowTheRamp`, `EnemySlopeTest.aFallingGoombaFollowsTheRampItLastLandedOnOnce`,
`ParaGoombaHopTest.theWallTurnComesAfterTheGroundedReface`,
`ParaGoombaDispenserTest.theWallTurnComesAfterTheGroundedReface`, `LevelSceneHorizontalScrollTest`,
`CameraStateHoldTest.aNewTargetResetsTheHorizontalScroll`. `EnemySlopeWalkAnimationTest` now starts its troopas as
walkers that have already landed on the ramp (`slopeFollowPixels` of 1 down, -1 up).
