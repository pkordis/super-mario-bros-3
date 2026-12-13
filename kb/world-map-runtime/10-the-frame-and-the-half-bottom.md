<!-- World map runtime -->
## 10. The frame and the half bottom row (SMB3-110)

The same on every map, so nothing is set in the editor.

- **What the original shows.** The map screen is 256 x 192 above the status bar (the split is at line 192). The map's
  rows sit at y = 32 + 16r; the row of the tile memory above them is the top border (`$4E`: black over a frame line),
  the one under them is the bottom border, `Map_Bottom_Tiles` (prg012: `TILE_BORDER1` = `$4F` on most worlds,
  `TILE_BORDER2` on World 5, `TILE_BORDER3` on World 8). `$4F` is plain land in its upper half (pattern `$FE`, colour
  3 of the land palette) and the frame line in its lower half (`$CE`), so the land seems to end in a half row 8 pixels
  high. The map's own columns 0 and 15 are black (`$02`), and `Scroll_Map_SpriteBorder` / `Map_BorderSprites`
  (prg010) draw the frame's sides and rounded corners as sprites (patterns `$01`, `$03`, `$05`, `$07`, `$09`, `$0B`,
  sprite palette 1). So the map shows through a window from x 16 to 239 and y 32 to 183.
- **This project.** The half row is the map's own last row: a map is drawn 10 rows for the 9 of the original, and the
  frame's bottom edge covers the lower half of row 10. `sprites/map/border/frame.png` (256 x 192, section 12 of
  `kb/sprites_extraction.md`) is black with the window transparent and a 2 pixel line (255, 204, 197) 3 pixels out of
  it, at x 11-12 and 243-244 and y 27-28 and 187-188, rounded at the corners. `WorldMapScreen` holds it at its z of
  0.4, over everything on the map but the player: the player's sprite (`WorldMapPlayer.PLAYER_Z`) sits a layer step above
  the frame, so a large player on the window's top row, whose upper half reaches into the frame, is not cut. The
  original's sprite border covers the player there; this project shows the whole sprite on purpose.
- **The camera.** `CameraState.setFramedBounds(columns, rows, margins)` with `GameEngine.WORLD_MAP_MARGINS` (left and
  right one cell, top two, from `WorldMapScreen.WINDOW_*`): the camera may look that far past the map's left, right
  and top, and no further than its bottom. A 14 x 10 map fills the window exactly and does not scroll; a larger one
  scrolls inside it; a smaller one is held at the window's top left corner rather than centred.
- **Fixed to the screen.** `WorldMapScreen`'s node is a child of the map node, moved every render frame to the
  camera's snapped position (`CameraState.getPosition`, the camera's centre, less half the view), so its children are
  placed in screen pixels (`place`, y down). `toScreen` turns a point of the map into screen pixels the same way.
