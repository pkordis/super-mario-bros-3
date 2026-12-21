<!-- World map runtime -->
## 2. Walking the paths

The original's map movement (dasm `prg010.asm`: `MO_NormalMoveEnter`, `Map_CheckDoMove`, `MapTile_Get_By_Offset`,
the `Map_MoveRepeat` count in `Map_DoMap` around `PRG010_C3F2`) ported to `WorldMapWalk`:

- **A step is two cells.** Holding exactly one direction, the step is taken when the cell next to the player in that
  direction can be walked (section 2, "What can be walked"). The player then moves 32 pixels at 2 pixels a tick
  (16 ticks) and lands two cells on. Only the crossed cell is checked, as in the original (`Map_CheckDoMove` looks
  at the adjacent tile only); the landing cell must only be on the map. Two directions held at once move nowhere.
- **The start of a step plays `MOVE_CURSOR`** (the original's `SND_MAPPATHMOVE`). A direction **pressed** where no
  step can be taken plays `BLOCK` (`SND_PLAYERBUMP`); holding it on does not repeat the bump.
- **Holding a direction**: while the player stands, a hold count goes up by one each tick up to 24
  (`HOLD_REPEAT_TICKS`), and goes to "released" (-1) when no direction is held. A step may start only at 0 (the tick
  of a new press) or at 24. So a held direction takes the first step at once, waits 23 ticks after it ends, then
  steps again with no pause for as long as it is held. The count does not move during a step.
- **A Level not cleared yet holds the player.** On a cell that blocks passage (`WorldMapRun.blocksPassage`: a Level
  there with a scene, not yet cleared in this run), a held direction other than the way back (the reverse of the last
  step) moves nothing; a press there still bumps. This is the original's rule for an uncleared panel (the
  `Map_PrevMoveDir` / `Map_RevDir` check), minus the Judgem's cloud, which is not ported. At the start there is no
  last step, so a Start tile with a Level on it would hold the player in every direction; a Start tile is not a level
  tile, so it does not happen.
- **After a level** `stand()` forgets the hold (the original sets `Map_MoveRepeat` to `$FF` when the map comes back).
- The player is drawn on the cell (the original draws map sprites one line lower, a hardware detail not copied).

### What can be walked

`WorldMapRun.isWalkable(cell)`: on the map, a `MAP_PATH` or `MAP_BRIDGE` tile on Paths and Levels, and no
`MAP_LOCK_GATE` on Active Map Objects, and no closed lock NPC (section 16). The original has horizontal and vertical path tiles
(`Map_Object_Valid_Left` .. `_Up`: only horizontal ones for left and right, vertical ones for up and down); this
project has one Path type, so a path cell can be crossed in any direction. Two paths side by side would therefore
connect; keep a cell between parallel paths. A MAP_LOCK_GATE tile always blocks; a lock NPC blocks until its fortress
is cleared (section 16).
