# Rendering

Rules for putting sprites on the screen.

## Screen-pixel grid

The camera and every moving sprite sit on the same grid of screen pixels (`ScreenPixelGrid`). One screen pixel is
`2 * FRUSTUM / viewportHeight` game units, the game
area's height in game units over its height in screen pixels. At x4 (a 768 px tall game area) that is a quarter of
a game pixel; at x1 it is one game pixel. At a window size that is not a whole multiple, a game pixel is not a whole
number of screen pixels, and the grid still holds.

- The grid is a prototype bean, and each `GameEngine` owns one instance (`GameEngine.getScreenPixelGrid()`). Nothing
  reaches it statically: a sprite takes it from its `GameEngine` reference. Classes built without one get it handed in
  by whoever builds them (`WorldMapScene.build` passes the engine's grid to the brothers, the poof and the panel flip,
  and `WorldMapScreen` gets it in its constructor), and `WorldOffset.applyTo(geometry, grid)` takes it as an argument.
  `CameraState` picks it up from the engine in `initialize`.
- `CameraState.update` fits the grid to the viewport every frame and snaps the camera's position with
  `ScreenPixelGrid.snap` (round to the nearest grid line).
- Every moving sprite is placed with `ScreenPixelGrid.place(spatial, x, y, z)`, which snaps X and Y the same way and
  keeps Z, a depth, exact. `WorldOffset.applyTo` and `LevelScenePlayerRenderer.placeNode` go through it, so most
  sprites get it for free.
- In tests the engine is usually a mock, so a fixture that draws sprites stubs
  `getScreenPixelGrid()` with a `new ScreenPixelGrid()`. With no viewport fitted, it leaves positions unchanged.
- Since the camera and the sprite are both on the grid, the gap between them is always a whole number of screen
  pixels. Without it, the camera moved in screen-pixel steps while sprites sat at their exact interpolated position,
  and on some frames the gap changed by up to half a screen pixel: sprites shimmered by quarter game pixels at x4
  against the background and the view's edges (a player pushed by an auto-scroll, raccoon flight with the camera
  following vertically).
- Only the **drawn** position is snapped. Logic positions (`PlayerPosition`, enemy pixel positions,
  `CameraState.getActiveObjectRegion`) stay exact, and motion is still interpolated between ticks, sub-pixel steps
  included.
- The screen shake is added after the camera's snap, in whole game pixels (see `kb/code-notes/CameraState.md`,
  "Screen shake").
- A sprite's parent must itself be on the grid. The root node, the fixed scene layers and the map's NPC node are at
  the origin. Offsets inside a placed node (the player's quads, the world map badge, the intro pieces inside
  `WorldMapScreen`'s node) are fixed whole pixels that move with their parent, so they need no snapping.
- Until a viewport is known (and in unit tests, where no camera runs) `snap` returns its input unchanged.

## The camera is placed last in the frame

The grid alone is not enough: the camera and the sprites must also come from the same render frame. jME runs the app
states (`CameraState.update`) before `GameEngine.simpleUpdate`, which runs the ticks and places the player between
them. When the camera was placed in `update`, it read the player node and the auto-scroll's interpolated X as the
previous frame left them, one render frame behind the sprites. On a screen faster than 60 Hz, a frame inside a tick
in which the view stepped a pixel saw the player moved and the camera not, so a player pushed along by an
auto-scroll (walking or skidding against the view's left side) shook against the view's edge by a fraction of a
pixel, though the logic kept it exactly 8 px in on every tick and every interpolated frame.

So `CameraState.update` only refreshes the frustum and fits the grid, and `GameEngine.simpleUpdate` calls
`CameraState.placeOnTarget` right after `interpolateVisualPosition`, before `WorldMapScreen.follow` reads the
camera's position. Logic that reads the camera during the ticks (the active-object region, the auto-scroll's view)
sees the position the previous frame ended on, as it did before.

### The guard

`SpritePlacementGuardTest` counts the `setLocalTranslation` calls in every main source file. Only `ScreenPixelGrid`
and a short list of fixed offsets (each with its count and reason) may hold one. A new sprite that sets its
translation directly fails the test: place it through the grid, or, if it really never moves, add it to the list.

### Source

SMB3-117.
