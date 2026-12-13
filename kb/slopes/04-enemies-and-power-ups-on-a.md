<!-- Slopes (ramps) and sliding - Knowledge Base -->
## 4. Enemies and power-ups on a slope

The ground probes live in `SlopeFollowingCapable` (`findLandingY`, `isGroundBelow`, `isWallAhead`), shared by
`GroundWalkingEnemy` (Goomba, Para-Goomba, Koopa Troopa, Koopa Paratroopa and the shell) and `SuperMushroom` (Super
and 1-Up). In dasm all of them move through the same `Object_Move` / `Object_WorldDetect4` (prg000:3371; the mushroom
via `ObjNorm_PUpMush` -> `Object_InteractWithWorld`, prg001:1947), so they follow slopes alike. A new object that
walks the ground implements `SlopeFollowingCapable` and lands through `findLandingY`.

- **Landing** (`findLandingY`): `StaticEnvironmentCollisionGrid.findRampSurfaceNear` looks under the centre column in
  the feet row and the rows either side for a ramp surface, or the top of flat ground beside a ramp. It lands an object
  whose feet have reached the surface, up to 8 px below it (climbing, `WALKER_SLOPE_CLIMB_LIMIT_PIXELS`). Otherwise the
  flat landing runs, which skips ramp cells. dasm lands an object on a slope only once its feet are into the slope
  height (`PRG000_C5EC`-`PRG000_C606`), never from above it.
- **Following a ramp** (`followSlope`, SMB3-95, from `Objects_Slope`, `PRG000_C61E`-`PRG000_C635` and
  `PRG000_C65D`-`PRG000_C67E`): each landing records, in the object's `slopeFollowPixels`, how far to follow the
  ground it landed on. That is its whole-pixel X speed, rounded down (a rightward speed under 1 px counts as 1, a
  leftward one is never 0), positive (down) on a ramp it is walking down and negative (up) on one it is walking up, and
  0 on flat ground. On the next descending move that would not land, the object is moved by that much, once, the value
  is cleared, and the landing is tried again. A walker at speed 8 so follows a ramp by 1 px. The value survives a hop:
  the first falling move after jumping off a ramp uses it, mid-air too. Rising moves leave it alone.
  - Before SMB3-95 the port pulled any descending object onto the ground from 2 px above it (at least 2, or the
    whole-pixel speed plus 1), in the air too. A hopping Para-Goomba landed early on every hop near a ramp, its little
    hops were 2 to 3 ticks short, and its hop cycle drifted. Replayed against a Mesen trace of World 1-2, the port now
    launches every hop on the same frame as the original.
  - An object that does not keep the field (the `ActiveLevelObject` defaults) never follows a ramp down. Every ground
    walker and walking power-up keeps one.
- **Walls** (`isWallAhead`): `isClimbableFromTheSide` as for the player.
- **Speed** (`GroundWalkingEnemy.walkSpeedFixedPoint`, enemies only): 8 on the flat and downhill, 6 uphill on a
  gentle slope, 5 on a steep one (`ObjNorm_GroundTroop` / `GroundTroop_XVel`, prg004:4000-4070). The mushroom keeps
  its 16 everywhere: its routine sets no slope speed. Neither does the Para-Goomba's, in either variant: it walks at
  8 on slopes too (`ObjNorm_ParaGoomba`, `PRG004_AE9A`; `ObjNorm_ParaGoombaBomber`, `PRG004_AFAC`), confirmed by a
  Mesen trace of World 1-2 (SMB3-95).
  - The red Koopa Troopa also keeps 8 on slopes (SMB3-95): `ObjNorm_RedTroopa` sets its X velocity to ±8 every tick
    (prg004:3788-3820, before `PRG004_B275`). Only the green one, through `ObjNorm_GroundTroop`, slows uphill.
- A red Koopa Troopa stays grounded walking down, so its ledge guard does not turn it at the top of a slope.
- Shells follow the surface only; their speed is not changed.

### Walk animation (SMB3-85)

Walkers step through their walk cycle faster uphill and slower downhill. `WalkAnimationClock` adds a **rate** in 256ths
of a step each tick; a full step advances its step count (wrapping at 256), and every 4 steps the walk frame changes.
`GroundWalkingEnemy.walkAnimationRate(facingRight)` gives the rate, read after the tick's move:

| Ground under the centre of the feet | Rate (`SlopeProfile.enemyWalkAnimationRate`) | Ticks per walk frame |
|-------------------------------------|----------------------------------------------|----------------------|
| steep, uphill                       | 255                                          | about 4              |
| gentle, uphill                      | 192                                          | 5.3 (5, 5, 6)        |
| flat, or in the air                 | 128 (`FLAT_WALK_ANIMATION_RATE`)             | 8, as before         |
| gentle, downhill                    | 96                                           | 10.7 (10, 11, 11)    |
| steep, downhill                     | 64                                           | 16                   |

dasm (`ObjNorm_GroundTroop`, prg004:4001-4120): after `Object_Move`, `Var7 += PRG004_B353[LRBounce_Vel + 2]` with
`PRG004_B353` = 255, 192, 128, 96, 64; the carry bumps `Var5`, and the frame is `(Var5 >> 2) & 1`. `LRBounce_Vel` is
`Slope_ObjectVel_Effect` of the slope the object landed on (-2/2 steep, -1/1 gentle), negated when moving left, so -2
is steep uphill and +2 steep downhill; `Object_WorldDetect` clears it every move and sets it only on sloped ground
(prg000:944, 1105-1146).

- Goomba and green Koopa Troopa use the rate (`advanceWalkFrame`). The green Koopa Paratroopa's clock uses it too, wings
  included, although it is on the ground for one tick per hop. The red flying Paratroopa takes a full step every tick.
- A red Koopa Troopa keeps the flat rate: dasm's `ObjNorm_RedTroopa` bumps `Var5` every tick and shows
  `(Var5 >> 3) & 1`. A Para-Goomba keeps its fixed 8 ticks too (`ObjNorm_ParaGoomba`, prg004:3011, frames from the
  global `Counter_1 >> 3`).
- dasm uses the same routine for Buzzy Beetle, Spiny and the giant Goomba and green Troopa (prg004:64-87), not yet in
  the project.
