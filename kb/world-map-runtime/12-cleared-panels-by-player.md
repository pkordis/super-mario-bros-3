<!-- World map runtime -->
## 12. Cleared panels by player (SMB3-110)

- **The original** (`MO_DoLevelClear`, prg011): on a quadrant-0 tile (the numbered panels) `Map_ClearLevelFXCnt` is
  set to 7 and `SND_MAPINVENTORYFLIP` plays; every fourth tick (`Counter_1 & 3`) the count goes up, and while it is 7
  to 9 two sprites (the right one mirrored, sprite palette 3) draw `Map_ClearLevelFXPatterns` `$B5`, `$A1`, `$B5`
  over the panel: a card face-on, edge-on, face-on. At 10 the tile becomes `Map_CompleteTile` (`TILE_MARIOCOMP_P` for
  Mario, `TILE_LUIGICOMP_P` for Luigi; patterns `Map_PanelCompletePats` `$88-$8B` and `$DC-$DF`). Other tiles poof
  (Toad Houses, spade panels) or crumble (fortresses): section 15.
- **This project.** `WorldMapRun.returnFromLevel` makes a `WorldMapPanelFlip` when a TILE-anchored Level on a
  numbered level tile is cleared by a known player. The sequence after the level (section 14) plays it after a
  14-tick wait: frame 0 on its ticks 1-4, frame 1 on 5-8, frame 0 on 9-12 (the original's first frame lasts 1 to 4
  ticks, by the frame counter's phase), `INVENTORY_FLIP` on its tick 1; it is over on its tick 13, ticks 15-27 of the
  sequence.
- `WorldMapPanelFlipSprite` (built by `WorldMapScene` while a flip is pending, a quarter of a layer step above the top
  layer) shows `sprites/map/level/flip/frame_0..1.png`, then the panel's `ClearedPanel` picture,
  `sprites/map/level/cleared/<initial>.png` (`m.png`, `l.png`: the first letter of the clearer's `PlayerIdentityType`
  name). Once the flip is over, every later build draws that picture into Paths and Levels instead of the number
  (`WorldMapRun.findClearedPanelOf`, `WorldMapPicture`).
