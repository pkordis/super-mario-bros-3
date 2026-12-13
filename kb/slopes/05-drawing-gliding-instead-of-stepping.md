<!-- Slopes (ramps) and sliding - Knowledge Base -->
## 5. Drawing: gliding instead of stepping

The physics keeps dasm's whole-pixel surface: Y snaps to the surface depth of the pixel column under the centre
(`Player_Y = (Y & $F0) + height`, prg008:5942), so Y moves a whole pixel at a time. dasm also draws X at whole pixels
on a 256 px wide screen, so there the motion reads as smooth. This project draws X with its fraction and each pixel
several screen pixels tall, so drawn at the physics Y an object climbs in visible stairs.

So only the drawing follows the **straight ramp behind the tile's pixels** (`SlopeProfile.idealSurfaceDepthAt`): a
line of 1 px per pixel across (steep) or 1 px per 2 (gentle), from the depth where the ramp meets the ground at its low
end (16, or 8 for the upper half of a gentle ramp) to where it meets the next tile (0, or 8). The line comes with the shape,
so the art does not show in the motion, and the lines of neighbouring ramp tiles, the floor
before them and the top after them all join. This is dasm's own table without its rounding to whole pixels.

`StaticEnvironmentCollisionGrid.findSlopeDrawOffset(centreX, feetY)` returns line minus physics surface when the feet
are exactly on a ramp's surface under the centre, and 0 otherwise.

- Enemies: `GroundWalkingEnemy.pixelToWorldOffset`, through `SlopeFollowingCapable.slopeDrawOffsetPixels` (0 for a
  carried shell, which is drawn with its carrier). The mushroom's `positionSprite` uses the same method, except while
  rising.
- Player: `PlayerPosition.slopeDrawOffset`, set each tick after the collision pass (`findSlopeDrawOffset(player)`, 0
  in the air, cleared on death), snapshotted and interpolated with the position, and read through `getDrawY()`.
- A first attempt interpolated between the pixel columns of the tile's surface. It made things worse: every pixel
  irregularity, and the gentle slope's two-column steps, showed up as bends in the drawn path.
