# CameraState: implementation notes

The reasoning behind `CameraState.java`, moved out of its Javadoc and comments so the class stays
short. Each section is named after the member it explains.

## Camera axes

`final float targetY = verticalScrollProvider != null`

X follows the target node, inside the level's scroll window when one is set. Y may be driven independently
by a vertical-scroll provider (see setVerticalScrollProvider) so that
horizontal levels follow the scene's vertical scroll mode (kb/camera.md,
"Vertical scroll modes") instead of tracking the player node on every jump. When neither is set the camera follows the target on
both axes, as the world map does.

## Screen-pixel grid

`screenPixelGrid.fitViewportHeight(viewportHeight);`

`update` refreshes the frustum and fits `ScreenPixelGrid` to the viewport's height every frame. The camera itself is
placed by `placeOnTarget`, which `GameEngine.simpleUpdate` calls after the frame's sprites are placed, so the camera
never lags a render frame behind them. The clamped position is snapped to the nearest screen pixel through the grid. Every moving sprite is placed on the same grid, so the gap between a sprite and the
camera is always a whole number of screen pixels and nothing shimmers by a fraction of one. The rule, the sites that
follow it and the guard test are in `kb/rendering.md`, "Screen-pixel grid".

## Screen shake

`final float vibrationOffset = (float) vibrationProvider.getAsDouble();`

The screen shake is applied here, OUTSIDE the level-bounds clamp above and after the
pixel snap, because it is a raw per-frame scroll offset, applied downstream of the
camera's scrolling and its limits.
Folding it into the vertical-scroll provider instead would let clipping.clamp swallow it
in a horizontal level, whose view is pinned to the bottom of the clamp range. The offset
is a whole number of pixels, so it keeps the snapped position pixel-exact. It is
deliberately kept out of `position`, so the active-object region and anything else reading
the camera's logical location do not jitter with it.

## setLevelSceneBounds

`public void setLevelSceneBounds(`

Constrains the camera so it can never scroll beyond the level
boundaries. The viewport edges are clamped to [0, levelWidth] on X
and [0, levelHeight] on Y, meaning the level's lower-left corner
always aligns with (0,0) and no black area is ever visible.

<p>When the level is smaller than the viewport in a given axis, the
camera is locked to the center of that axis so the level content is
centered and no scrolling is allowed.

@param columns level width in game-units (tile columns)
@param rows    level height in game-units (tile rows)

## getActiveObjectRegion

`public AxisAlignedBoundingBox getActiveObjectRegion(final int marginPixels)`

The region of the level currently worth simulating for dynamic objects — the visible camera
frustum expanded by {@code marginPixels} on every side — expressed in sprite-pixel space.
Objects whose bounds fall outside this window can skip their per-tick update and collision
work, so off-screen objects lie dormant.
The margin keeps objects live slightly beyond the edge so they are already moving when they
scroll into view.

<p>The camera lives in game-units with Y up; this converts its half-extents to sprite-pixel
space (Y down, one tile = {@code TILE_SPRITE_SIZE} px) using the same
{@code pixelY = (rows - gameY) * 16} mapping as {@code PlayerPosition.toTileUnitBased}. Level
height comes from {@code pendingRows}, set by {@link #setLevelSceneBounds(int, int)}.

@param marginPixels activation margin added to each edge, in sprite-pixels
@return the activation window as an {@link AxisAlignedBoundingBox}, or an empty box at the origin before the
        camera is initialized
