# Camera

`CameraState` places the level camera every render frame. X and Y are worked out separately, then clamped to the
level's bounds (`Clipping`) and snapped to a whole screen pixel, on the grid every moving sprite shares (see
`rendering.md`, "Screen-pixel grid"). The screen shake is added after the snap.

- **Y** comes from `LevelSceneVerticalScroll`, by the scene's vertical scroll mode (see "Vertical scroll modes").
- **Starting view:** a scene's rendering starter puts the view's bottom row on the starter's row at the start
  (`LevelSceneVerticalScroll`, kept inside the level). Without one the view starts at the bottom. X is not taken from
  the starter: the first frame puts the player at the screen's centre (`setTarget`, below).
- **X** comes from `LevelSceneHorizontalScroll`, described below.
- With neither set, as on the world map, the camera follows the target node on both axes.
- In a scene that scrolls by itself, X comes from `LevelSceneAutoScroll` instead, and Y too under a camera timeline
  (see "Scroll modes").

`LevelScenePlayer.updateInCameraState` installs both models when the player spawns, so each level build (a death
restart, a pipe into another scene) starts with a fresh pair.

## Vertical scroll modes

Every level scene has a `VerticalScrollMode` (`LevelScene.getVerticalScrollMode()`), chosen in the Save Scene
window's "Vertical scroll" drop-down. A scene stored without one, a new scene and an imported one are `FREE`.

- **`FREE`**: `LevelSceneVerticalScroll.update` keeps the player in the band on every tick, flying or not. Walking up
  a hill pulls the view up (3 px a frame at most) and walking down brings it back.
- **`BOTTOM_LOCKED`**: the view stays at the bottom while the player walks and jumps. A flight or a vine
  (`freeScrollOverride`) frees it, and it then keeps the player in the band until it has eased all the way back down,
  where it locks again. A view that starts above the bottom (a rendering starter) scrolls freely the same way until
  it is down.
- **`LOCKED`**: the view holds where it started (the rendering starter's row, or the bottom) for the whole scene,
  whatever the player does, flight included. `scrollUp` (the fanfare) and `snapTo` (a level junction) still move it,
  and it then holds there.
- The band: the player's top between 48 and 88 px below the view's top (screen lines of the 240-line screen), up at
  most 3 px a frame, down unclamped, both kept inside the level.
- A `XY_TO_TIME_FUNCTION` timeline drives Y itself; the mode only drives the player-driven vertical scroll, the
  horizontal auto-scrolls included.

The mode replaced the viewport top virtual object, an invisible marker whose row capped how high a bottom-locked view
could go. Its only use was the World 1 fortress, to stop a flight from scrolling up there, which `LOCKED` does as the
original does. `dev-toolbox/db/set_vertical_scroll_modes.py` dropped the stored `viewportTop` and gave every stored
scene the mode of the original level part it is ported from.

### Research (dasm)

The header's bits 5-6 of byte 6 (`LEVEL3_VSCROLL_LOCKLOW` 0, `_FREE` 1, `_LOCKED` 2) set `Level_FreeVertScroll`
(prg030.asm:4282-4290), which `Player_DoScrolling` reads (prg008.asm:3845-3852):

- 0, bottom-locked: at `Vert_Scroll = $EF` (the bottom) it stays unless `Player_FlyTime` or `Player_IsClimbing`;
  anywhere else it runs the band code (`PRG008_B246`).
- 1, free: always the band code (`PRG008_B258`): `Player_Y - Vert_Scroll` below 48 scrolls up by the difference, at
  most 3 px a frame; at 88 or more scrolls down by the difference, stopping at the bottom.
- 2, locked: `Vert_Scroll` is kept as it is (`PRG008_B2A0`). A level started in mode 2 picks the top (0) when its
  start scroll is below `$B0`, else the bottom (`$EF`) (prg030.asm:4292-4300); any other value also works. The
  project holds the starting view the rendering starter gives instead of picking.
- Boom Boom (`BoomBoom_Init`, prg003.asm:2194-2196) and Bowser (prg001.asm:5064-5066) switch to mode 2 when their
  fight starts, with `LevelJctBQ_Flag` locking the horizontal scroll too. Not ported yet.

World 1 by header: 1-1, 1-2, 1-3, 1-4 and the fortress's spike room (1-FA) bottom-locked; 1-5, the 1-2 bonus area,
the 1-3 and 1-5 coin heavens and the 1-4 end free; the fortress (1-F), the 1-1 bonus room, the King's room and the
Toad Houses locked.

### Tests

`LevelSceneVerticalScrollTest` (each mode; no mode is free), `VerticalScrollModeTest` (the editor's order),
`ScrollModeStorageTest` (every mode through save and reload; a record without one, and an import, are free).
## Horizontal scroll window

The screen holds still while the player's left edge stays between the screen's centre and 16 px left of it, and
scrolls only by what is needed to keep it there (`LevelSceneHorizontalScroll.follow`):

- Walking right, the screen starts to scroll once the player passes the centre, and then keeps the player there.
- Walking left, the screen holds until the player is 16 px left of the centre, then keeps the player there.
- Turning round inside the band moves nothing. A player who steps back on a pipe or a ledge by up to 16 px leaves
  the screen where it was.
- The level's bounds win over the window: at either end of the level the screen stays put whatever the window asks.

`setTarget` resets the window, so the first frame after it puts the player at the centre (clamped to the level).
That covers the spawn and a pipe exit. `hold()` (pipe entry) keeps the target's last position, and the window keeps
working from it, so the camera does not move while the player walks into a side pipe.

### Source

`Player_DoScrolling` (prg008, `PRG008_B150` to `PRG008_B1CE`): the screen scrolls right only by
`Player_X - (Horz_Scroll + $80)` when that is positive, and left only by `Player_X - (Horz_Scroll + $70)` when that
is negative. With the screen centre at `Horz_Scroll + 128`, that keeps `Player_X` within `[centre - 16, centre]`.
`Scroll_LastDir` is set only on a frame that scrolls, so stepping back inside the window leaves it at "right".

### Why it matters to enemies

The enemy spawner and the off-screen deletion work from the camera (see `kb/dynamic-entities.md`, "Off-screen
lifecycle"). Before the window, the camera followed the player exactly, so a player who stepped left pulled the right
edge, and with it the deletion edge and the look-ahead column, to the left. It was ported during SMB3-95, which turned
out to have another cause (`kb/bug-fixes/the-para-goomba-walked-away-from-the-pipe.md`).

### Not ported

Auto-scrolling levels (`Level_AScrlConfig`) beyond what "Scroll modes" below covers: the horizontal auto-scroll and
any scripted camera path (the camera timeline) are covered since SMB3-116, while the diagonal and floating
auto-scrolls, the spike ceiling and the Boo room remain. Also the Big Question Block areas (`LevelJctBQ_Flag`) and
vertical levels (`Level_7Vertical`), which take other paths through `Player_DoScrolling`.

### Tests

`LevelSceneHorizontalScrollTest` (the first follow, stepping back inside the band, scrolling past either side of it,
the level's edges, the reset), `CameraStateHoldTest` (a new target resets the window).

## Scroll modes (SMB3-116)

Every level scene has a `ScrollMode` (`LevelScene.getScrollMode()`, `PLAYER_DRIVEN` when unset).

- **`PLAYER_DRIVEN`**: the camera above, unchanged.
- **`X_AXIS_AUTO_SLOW` / `_NORMAL` / `_FAST`**: the view starts at the scene's left end and scrolls right by itself,
  cruising at 4, 8 or 15 sixteenths of a pixel a tick (`ScrollMode.getCruiseSpeed()`). On every tick t, counted from
  0: `position16 += velocity`, then `if (t % 4 == 0 && velocity < cruise) velocity++`, with the velocity starting at
  0; the view's left is `floor(position16 / 16)`. After ticks 0 to 12, `position16` reads 0, 1, 2, 3, 4, 6, 8, 10,
  12, 15, 18, 21, 24, and the normal mode reaches its cruise of 8 on tick 28, at 112. It stops for good once the
  view's right edge reaches the scene's right end (left = max(0, scene width - view width)). Y is the player's, as in
  `PLAYER_DRIVEN`: `LevelSceneVerticalScroll` drives it (bottom-locked, following a flight or a vine), and
  `LevelSceneAutoScroll.getTop()` reads its `getViewTop()` (`drivesTheVerticalAxis()` is false). Only
  `XY_TO_TIME_FUNCTION` keeps the player from moving the view vertically.
- **`XY_TO_TIME_FUNCTION`**: the view's top-left follows the scene's `CameraTimeline`: on the tick an entry's `tick`
  matches, the view goes to its (x, y) (level pixels, row 0 at the top), and after the last entry it stays. The first
  entry is at tick 0, so the view starts on it. A missing or empty timeline logs a warning and holds the view at the
  left end, bottom-locked. The corner is kept inside the scene, as the camera's clipping keeps the picture.

The view is 192 px high (12 rows) and as wide as the camera shows (`CameraState.getViewWidthPixels()`: twice the
frustum's half width in game units, 16 px each; 256 px in the default window).

### How the camera is driven

- `game.camera.LevelSceneAutoScroll` (`@Prototype`, created by `LevelScenePlayer` with the scene and the
  `CameraState`, one per run, only for an automatic mode) keeps the view's top-left in whole level pixels for the
  game's logic (`getLeft`, `getTop`, `getRight`, `getBottom`) and the previous tick's for the render frames between
  ticks.
- `CameraState` has a `horizontalScrollProvider` next to the `verticalScrollProvider`. When it is set, camera X comes
  from it and the target node is not followed at all. `LevelScenePlayer.updateInCameraState` installs
  `autoScroll::getInterpolatedCameraX` (left / 16 + half the view's width) for an automatic mode, with
  `autoScroll::getInterpolatedCameraY` (rows - (top + 96) / 16) for a timeline and the vertical scroll's for a
  horizontal mode, and clears the horizontal provider (and installs the vertical
  scroll's) for `PLAYER_DRIVEN`. The world map clears both. `LevelSceneAutoScroll.interpolate(alpha)` runs from
  `LevelScenePlayer.interpolateVisualPosition` with the player's alpha. Clipping still applies.
- **When it ticks:** `LevelSceneAutoScroll.tick()` runs from `LevelScenePlayer.updateFrame` only on the path that runs
  the player's physics, at the end of the player's move (`advanceAutoScroll`, after the collision pass and the movement
  state), and from the warp arrival's rise (`tickWarpArrival`). Never while gameplay is halted (fades, pipes, size
  changes, death), nor during the warp ascent or the end-level run-off's stops. `hold()` runs at the top of every
  tick, as the vertical scroll's does. The view moving after the player, not before, is what lets the stop and the
  push below work from where the tick started.
- Everything else reading the camera (`getActiveObjectRegion`, the enemy spawner, the off-screen deletion) reads
  `CameraState.getPosition()`, which is placed every render frame from the providers, so it follows the auto-scroll
  with no change.

### What it does to the player

`LevelScenePlayerAutoScrollCapabilities`, a no-op in a player-driven scene:

- **The sides stop the player** (`confineToTheView`, after the move, before the collision pass), judged from the X the
  tick started at, in the view (`viewX = floor(prevX - left)`), and only on the side the player moves into: moving
  left (DX < 0) with viewX <= 8, X = left + 8; otherwise with viewX >= view width - 24 (232 in a 256 px view),
  X = left + view width - 24. So the box stops 8 px in from either side, and a raccoon's tail reaches the side. The
  original stops at 16 on a screen whose leftmost 8 px are hidden, so the gap it shows is 8 px too; the project
  draws the whole view, so its left stop is 8. A stopped player keeps only its speed below a pixel a tick, in
  sixteenths: v & 15 for v >= 0, (v & 15) - 16 below 0 (-1.5 becomes -0.5, -2 becomes -1, 1.75 becomes 0.75). It
  returns the viewX the push uses: the stop's, or the tick's start's.
- **Pushed and carried by the view** (`advanceAutoScroll` → `moveWithTheView`, right after the view's tick). With v
  the view's speed (`getHorizontalVelocity16()`, sixteenths a tick) and p the player's DX in sixteenths:
  - viewX <= 8 (left side, the stop included) and v > p, or else viewX >= view width - 32 (right side) and v <= p:
    pushed. X drops its
    part within the pixel (`floor`) and DX = v / 16. Dropping it is what keeps the push going: the player's own speed
    never moves it within the tick, so the view keeps catching it at the same viewX, and it walks with the view
    without a break (`WALKING` from DX), instead of creeping ahead, stopping and being caught again.
  - then, when DX is not 0 and has v's sign, X += the view's whole-pixel step of the tick (`getHorizontalStep()`).
  - A player pressing against a view that pushes it skids for as long as it presses: the push gives it the view's
    speed again every tick, the opposite press only brakes it by the skid rate within the tick (2 sixteenths, less
    than the slowest X mode's 4), so it is always moving with the view while pressing the other way. Counting the
    stop line (viewX 8) as the side is what brings a player that walked into the side into this too; the original
    counts only viewX < 16, one pixel past its stop, so a player walking into its left side walks in place there,
    while one pushed first and then pressing back skids (project choice: both skid). A player running into the right
    side of a view scrolling right is slowed to the view's speed.
  - A timeline's v is the slope from the entry it last reached to the next one ((next x - x) * 16 / (next tick -
    tick), rounded), 0 after the last entry and 0 across a gap of more than 16 ticks (slower than the slowest speed,
    1/16 px a tick, so the view is held, not moving): a still view pushes nobody, and a player touching its side
    stands still. A horizontal mode's is its ramp's velocity, 0 once it has stopped.
- **Squeeze:** after the collision pass, a box outside the view (X < left or X + 16 > right) means a side moving in has
  carried the view past a player the terrain held back: the stops keep a free player 8 px in. The player dies
  at once (`die()`), whatever the suit, the star or the hurt flash. Both sides count, since a timeline can move the
  view left.
- **Airborne follow (timeline only):** on each tick in the air, Y += top - previous top (`advanceAutoScroll`). A
  grounded player is not moved. Under a horizontal mode the view follows the player instead, so the player is never
  carried (carrying it would feed the camera's move back into the player's).
- **Off-screen death:** the fell-off death once the box's top (Y) reaches the view's bottom (top + 192); never for
  being above the view. `PLAYER_DRIVEN` keeps `CameraState.isBelowVisibleBottom`.

### Research (dasm)

- The auto-scroll's velocity is 4.4 fixed point and applied every frame (`AutoScroll_ApplyHVel`, prg009.asm:6029);
  the movement tables accelerate by 1 every 4 frames.
- The player is pushed at sprite X < 16 or >= 224 (`AScroll_MovePlayer`, prg009.asm:5515); the project uses the same lines,
  in view pixels (16, view width - 32). The push test is (`Level_AScrlHVel` - `Player_XVel` - 1) EOR `Player_SpriteX`, pushed
  when the sign bit is clear; the push sets `Player_XVel = Level_AScrlHVel` and `Player_XVelFrac = 0`. Then, for any
  `Player_XVel` that is not 0 and has the scroll's sign, `Player_X += Level_AScrlHVelCarry` (PRG009_BCF1). It runs
  after the player's update each frame (`AutoScroll_Do` from prg030.asm:2479, after `Player_DoGameplay`).
- Order in a frame: the player is drawn first (`Player_SpriteX = Player_X - Horz_Scroll`), then moves, then
  `Player_DoScrolling` stops it, judging on that drawn sprite X, then `AutoScroll_Do` moves the view and pushes,
  still judging on the drawn (or stopped) sprite X. The push's `Player_XVelFrac = 0` zeroes the position's fraction
  too, so a pushed player's own speed moves it no pixel; frame by frame it stays at sprite X 15 and is pushed again.
- The screen edges stop the player only in the direction it moves: sprite X capped at 232 when `Player_XVel` >= 0,
  at 16 when it is negative, and the velocity cut to its signed low nibble (`AND #$0F`, `ORA #$F0` when negative;
  `Player_DoScrolling`, prg008.asm:3790-3843). The project stops at 8 and view width - 24.
- An airborne player's Y follows the vertical scroll (`AutoScroll_CalcPlayerY`, prg008.asm:3863).
- Pit death when the sprite Y & $F0 is $C0 and the player is not above the top (prg008.asm:844-857), relative to the
  view in every level.
- Crush death when sprite X >= $F8, i.e. more than 8 px past the left edge (prg008.asm:907-920). The project's
  squeeze kills at once and on both edges (project choice).

### Tests

`LevelSceneAutoScrollTest` (the speeds by mode and by timeline slope, the step, the ramp's numbers, the cruise on tick 28, each mode's cruise, the stop at the right end,
the timeline by tick and the hold after it, a missing timeline, the interpolated centre), `PlayerAutoScrollTest` (the
providers for automatic and player-driven scenes, no tick while halted, the confinement, the squeeze on either edge and
none for an edge that did not move, the push at either edge, the carry, the speed kept below a pixel at an edge, the airborne follow, the pit relative to the view), `PlayerWarpTripTest` (the
auto-scroll holds during the ascent and moves on during the rise).
