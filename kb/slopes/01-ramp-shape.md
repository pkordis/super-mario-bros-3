<!-- Slopes (ramps) and sliding - Knowledge Base -->
## 1. Ramp shape

A ramp is one of six tile types, one per slope shape. Each type maps to a `RampProfile` constant
(`TileType.findRampProfile()`):

| Tile type                        | `RampProfile`         | Surface depth per column (left to right)               | dasm shape |
|----------------------------------|------------------------|--------------------------------------------------------|------------|
| `SOLID_RAMP_STEEP_RISING`        | `STEEP_RISING`         | 15, 14, 13, ..., 1, 0                                  | `$01`      |
| `SOLID_RAMP_STEEP_FALLING`       | `STEEP_FALLING`        | 0, 1, 2, ..., 14, 15                                   | `$02`      |
| `SOLID_RAMP_GENTLE_RISING_LOW`   | `GENTLE_RISING_LOW`    | 15, 14, 14, 13, 13, 13, 12, 12, 11, 11, 10, 10, 9, 9, 8, 8 | `$0C`  |
| `SOLID_RAMP_GENTLE_RISING_HIGH`  | `GENTLE_RISING_HIGH`   | 7, 6, 6, 5, 5, 5, 4, 4, 3, 3, 2, 2, 1, 1, 0, 0         | `$0D`      |
| `SOLID_RAMP_GENTLE_FALLING_HIGH` | `GENTLE_FALLING_HIGH`  | 0, 0, 1, 1, 2, 2, 3, 3, 4, 4, 5, 5, 5, 6, 6, 7         | `$0E`      |
| `SOLID_RAMP_GENTLE_FALLING_LOW`  | `GENTLE_FALLING_LOW`   | 8, 8, 9, 9, 10, 10, 11, 11, 12, 12, 13, 13, 13, 14, 14, 15 | `$0F`  |

- The **surface depth** of a column is how many pixels below the tile's top the ground starts. A pixel is solid at or
  below it (`RampProfile.isSolidAt`).
- The depths are dasm's `Slope_LUT` floor heights (prg000:62-88, low nibble), copied as they are. The gentle shapes
  are not an even 2 px per step: each has one 3-column step (columns 3-5 rising, 10-12 falling).
- Each constant also gives its **straight line**: the depth at the tile's left and right edge (16 to 0 steep rising,
  16 to 8 and 8 to 0 for the gentle halves, mirrored falling). Drawing follows it (section 5), and direction and
  steepness come from it: rising to the right when the left edge is deeper, steep when the edges are 16 apart.
- The tile's pixels play no part. A gentle slope takes two tiles per row (low half, then high half, read in the
  direction it rises). The fill under a slope stays `SOLID`. Ceiling slopes are their own six types (section 7).
- `StaticEnvironmentCollisionGridCapabilities.toLevelObjects` turns a ramp tile into a `RampLevelObject` holding the
  shape. `LevelObject.findSlopeProfile()` is how the rest of the code asks whether a cell is a ramp.

dasm maps tiles to shapes the same way, through a table: `Level_SlopeSetByQuad` / `Level_SlopeQuad00..C0`
(prg000:28-60). The shapes floors use are 1 and 2 (45 degrees), `$0C-$0F` (the 22.5 degree halves), 3 (solid) and 7
(flat ground). Ceilings use 5 and 6 and `$11-$14` (section 7).

History: the first version read the shape from the tile's transparency (first pixel with alpha >= 128 per column) with
a single ramp type. It was replaced by the six types so a shape no longer depends on how the art was cut, the depths
are dasm's own, and a tile whose sky was never cleared cannot silently turn into a plain solid.
dasm enables slopes per tileset (`LevelInit_EnableSlopes`, prg008:659, Hills and Underground only); here a ramp works
wherever it is placed.
