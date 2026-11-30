# Camera

`CameraState` places the level camera every render frame. X and Y are worked out separately, then clamped to the
level's bounds (`Clipping`) and snapped to a whole screen pixel. The screen shake is added after the snap.

- **Y** comes from `LevelSceneVerticalScroll` (bottom-locked, scrolls only while flying or climbing).
- **X** comes from `LevelSceneHorizontalScroll`, described below.
- With neither set, as on the world map, the camera follows the target node on both axes.

`LevelScenePlayer.updateInCameraState` installs both models when the player spawns, so each level build (a death
restart, a pipe into another scene) starts with a fresh pair.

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

Auto-scrolling levels (`Level_AScrlConfig`), the Big Question Block areas (`LevelJctBQ_Flag`) and vertical levels
(`Level_7Vertical`), which take other paths through `Player_DoScrolling`.

### Tests

`LevelSceneHorizontalScrollTest` (the first follow, stepping back inside the band, scrolling past either side of it,
the level's edges, the reset), `CameraStateHoldTest` (a new target resets the window).
