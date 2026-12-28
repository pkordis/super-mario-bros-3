<!-- Slopes (ramps) and sliding - Knowledge Base -->
## 7. Ceiling ramps

A ceiling ramp is a solid tile whose underside slopes. There are six types, one per shape, mirroring the floor ramps
(`TileType.findCeilingSlopeProfile()`). `StaticEnvironmentCollisionGridCapabilities.toLevelObjects` turns one into a
`CeilingRampLevelObject`. `LevelObject.findCeilingSlopeProfile()` and `StaticEnvironmentCollisionGrid.isCeilingRampAt`
are how the code asks. A ceiling ramp is not a floor ramp: `findSlopeProfile()` is empty for it, so nothing that walks
ramps (pull, sliding, landing on a slope, drawing offsets) sees it.

| Tile type                                | `RampProfile`        | dasm shape |
|------------------------------------------|-----------------------|------------|
| `SOLID_CEILING_RAMP_STEEP_RISING`        | `STEEP_RISING`        | `$06`      |
| `SOLID_CEILING_RAMP_STEEP_FALLING`       | `STEEP_FALLING`       | `$05`      |
| `SOLID_CEILING_RAMP_GENTLE_RISING_LOW`   | `GENTLE_RISING_LOW`   | `$13`      |
| `SOLID_CEILING_RAMP_GENTLE_RISING_HIGH`  | `GENTLE_RISING_HIGH`  | `$14`      |
| `SOLID_CEILING_RAMP_GENTLE_FALLING_HIGH` | `GENTLE_FALLING_HIGH` | `$11`      |
| `SOLID_CEILING_RAMP_GENTLE_FALLING_LOW`  | `GENTLE_FALLING_LOW`  | `$12`      |

- **Shape:** the depths are the high nibble of dasm's `Slope_LUT` (prg000:62-88), the ceiling height. Each ceiling
  shape has exactly the depths of the floor shape of the same name, so the types reuse the floor's `RampProfile`
  constants. The depth of a column is the underside's lowest solid pixel: a pixel is solid at or above it
  (`RampProfile.isCeilingSolidAt`), so the tile's top row is always solid. A floor ramp and the ceiling ramp of the
  same name, two rows apart, make a diagonal tunnel 31 px high.
- **Where dasm has them:** the Hills and Underground tilesets, tiles `$A0-$A5` and `$E9-$EE`
  (`Level_SlopeQuad80` / `Level_SlopeQuadC0`). Both are at or above the floor-solid start of their quad (`$99`, `$E2`)
  and below the wall/ceiling-solid start (`$A6`, `$F0`, `Tile_Attributes_TS3` / `_TS14`), and that decides how
  everything but the player's head treats them.

### The player

- **Head in the air** (`StaticEnvironmentCollisionGrid.resolveCeilingRamp`, first thing in `handleCollision`): while
  the player is airborne, one probe at (8, 5), or (8, 18) small or ducking (dasm's sloped head probe,
  `TileAttrAndQuad_OffsSloped`, prg008:4170). If it is inside a ceiling ramp, the player is moved down by the depth
  minus the probe's row in the tile, which leaves the head on the underside's lowest solid pixel, the rise stops
  (Y velocity 0 if it was negative) and `hitCeiling` is set. No bump sound and no block hit. While falling the same
  push keeps a head that drifts sideways under a lowering ceiling following it down. dasm: `PRG008_BB1B`
  (prg008:5846-5911), run when the feet probe's shape is not a floor shape (`Slope_IsNotFloorShape`); the port asks
  `isInAir` instead. dasm also adds the vertical auto-scroll's speed to a stopped rise; there is no vertical auto-scroll
  here.
- **The rising head probe** of the flat resolution ignores ceiling ramps (`collidesAtOffset(..., headProbe)`), so a
  ceiling ramp is never a flat ceiling hit with its slow-gravity bounce.
- **Not a wall:** the in-front probes ignore ceiling ramps (`isWallInFront`), as dasm's wall test against the
  wall/ceiling-solid start does. A grounded player walking under a ceiling that comes down low enough walks into it,
  as in the original: the head push only runs in the air.
- **Top:** feet treat the top row as solid, so a ceiling ramp in the open is flat ground from above. In dasm the feet
  on a ceiling shape take the ceiling path and never land; the original only ever puts solid ground over a ceiling
  ramp, so the difference never shows there.
- Every pixel test the player makes goes through `isSolidPixelForPlayer`, so low clearance (duck slides, emexit) sees
  the underside pixel by pixel.

### Enemies, power-ups and projectiles

dasm gives objects no real part in ceiling slopes (`Slope_ObjectVel_Effect` stops at `$0F`, `$05` and `$06` are `$80`).

- **Walls:** a ceiling ramp is not a wall (`ActiveLevelObject.isWallAhead`), as for the player: dasm tests walls
  against the wall/ceiling-solid start.
- **Ceilings:** it stays a whole-tile ceiling (`isWallOrCeilingSolidTile`). dasm's ceiling impact for a rising object
  in a sloped level tests the floor-solid start (`PRG000_C584`), which a ceiling ramp passes. A Buzzy Beetle walking a
  ceiling walks along the bottom of the tile, through the slope's art, as in the original.
- **Ground:** its top is flat ground (`isGroundSolidTile`). In dasm a falling object on `$05` / `$06` meets `$80` and
  falls on (`PRG000_C5D3`); unreachable in the original's levels, as for the player.
- **Player fireball:** absorbed on its first tick in the tile, anywhere in it (`PlayerFireball.isAbsorbedByTheWorld`).
  dasm's `Fireball_DetectWorld` (prg007:1195-1230) sends a tile that is not wall-solid in a sloped level through
  `Slope_ObjectVel_Effect`, and `$80` poofs it at once.
