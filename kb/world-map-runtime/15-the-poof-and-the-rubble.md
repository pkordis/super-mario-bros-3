<!-- World map runtime -->
## 15. The poof and the rubble (SMB3-111)

### The original

`MO_DoLevelClear` (prg011, operation 7 of section 14) picks the effect from the tile the player stands on:

- A quadrant-0 tile (`$00-$3F`, the numbered panels) flips (section 12), unless it is one of `Map_ForcePoofTiles`
  (`TILE_TOADHOUSE`, `TILE_SPADEBONUS`, `TILE_HANDTRAP`, `TILE_DANCINGFLOWER`, `TILE_ALTTOADHOUSE`).
- Any other enterable tile, and the forced ones, poof: on the first tick `Map_ClearLevelFXCnt` goes from 0 to 1 and
  `SND_LEVELPOOF` (Level 1 queue) plays, except for a fortress (`TILE_FORT`, `TILE_LARGEFORT`, `TILE_ALTFORT`), which
  is silent. Then the count goes up on every tick with `Counter_1 & 3 == 0`; at 7 the effect ends.
- While the count is 1 to 6, `Map_DrawClearLevelPoof` draws eight 8x16 sprites, sprite palette 3, over a 32 x 32
  square centred on the cell (top row 8 pixels above it, left column 8 pixels left of it): patterns
  `Map_ClearLevelFXPatterns[(count - 1) * 2]` (A) and `+1` (B), top row A, B, B mirrored, A mirrored, bottom row the
  same flipped vertically. Counts 1 and 2 are both `$45 $47`, then `$49 $31`, `$49 $35`, `$49 $39`, `$49 $41`.
- On the tick the count reaches 7 the tile becomes `Map_CompleteTile[quadrant * 2 + player]`:
  `TILE_MARIOCOMP_P/_O/_G/_R` or `TILE_LUIGICOMP_*` for quadrants 0-3, the clearer's initial (`Map_PanelCompletePats`
  `$88-$8B`, `$DC-$DF`) in the tile's own background palette (a map tile's palette is its quadrant). A fortress becomes
  `TILE_FORTRUBBLE` (`$60`, from `TILE_FORT`) or `TILE_ALTRUBBLE` (`$E3`, from `TILE_ALTFORT`) whoever cleared it,
  patterns `$68 $BB $69 $BD`, and `SND_LEVELCRUMBLE` (Level 2 queue) plays on that tick.
- Quadrants: `TILE_TOADHOUSE` `$50` is 1 (orange in World 1), `TILE_FORT` `$67` 1, `TILE_DANCINGFLOWER` `$BD` 2
  (green), `TILE_ALTTOADHOUSE` `$E0`, `TILE_HANDTRAP` `$E6`, `TILE_SPADEBONUS` `$E8` and `TILE_ALTFORT` `$EB` 3 (red).
- World 1's background palettes (`PalSet_Maps`, prg027): 1 `$0F $36 $27 $37`, 2 `$0F $21 $2A $37`, 3 `$0F $30 $16 $37`.
  Only the last entry changes much from world to world.
- Poofing a map object (an N-Spade or White Toad House the player stood on, `PRG011_AB61`) works the same way, with
  the object removed at 7; not built here.

### This project

- **Which effect** (`WorldMapRun.returnFromLevel`, `clearEffectOf`): for a TILE-anchored Level, a `MAP_LEVEL` tile
  flips (section 12), a `MAP_TOAD_HOUSE` or `MAP_SPADE_PANEL` tile poofs (`WorldMapPoof`, not crumbling), a
  `MAP_FORTRESS` tile crumbles (`WorldMapPoof`, crumbling). Castles and pipes play nothing (a castle ends the world in
  the original; a pipe is a way through, not a clear). The flip and the poof need a known clearer for the initial; the
  rubble plays without one. A spade panel cannot be entered yet (`kb/world-map-editor.md`, section 14), so only the Toad
  House and the fortress are reached in a run.
- **The timeline** (`WorldMapPoof`): frame 0 on ticks 1-8, frames 1, 2, 3, 4 on 9-12, 13-16, 17-20, 21-24 (the
  original's first step lasts 1 to 4 ticks by the frame counter's phase; four here, as the flip). It is over on tick 25.
  A poof asks for `TANOOKI` on tick 1 (the project's file of the original's poof); a crumbling one asks for
  `BREAKING_BLOCK` on tick 25 (the brick crumble) and nothing before. In the sequence after the level that is ticks
  15-39.
- **The picture** (`ClearedPanel(clearer, colour, rubble)`): `sprites/map/level/cleared/<colour>/<m|l|rubble>.png`; the
  numbered panel's stays `sprites/map/level/cleared/<m|l>.png` (`ClearedPanelColour.PANEL`). The project's tiles carry
  no palette, so `WorldMapRun.colourOf` reads the tile's pixels: each of `ORANGE`, `GREEN`, `RED` counts the opaque
  pixels within 40 (RGB distance) of its two own colours, palette entries 1 and 2 of World 1 (`$36 $27`, `$21 $2A`,
  `$30 $16`; `$37`, shared by all three, and black do not count), and the most wins, orange on a tie or when nothing
  matches. On the imported World 1 tiles: the Toad House (orange, peach) is orange, the fortresses (white, red) red.
  The pictures use World 1's colours whatever the world.
- **Drawn** by `WorldMapPoofSprite` (built by `WorldMapScene` like the flip's sprite): the puff,
  `sprites/map/level/poof/frame_0..4.png` (32 x 32), centred on the cell at `WorldMapScene.PUFF_Z`, two layer steps over
  the frame, so it covers the badge as the original's earlier sprites do (the badge shows through its gaps; the
  original's frame sprites would cover a puff at the window's edge, here the puff covers the frame there). The tile
  under it shows until the puff is gone; then the picture shows at the flip's z, and later builds draw it into Paths
  and Levels (`WorldMapRun.findClearedPanelOf`, `WorldMapPicture`), as for a flipped panel.
- **The same puff over the player** when a power-up is used from the inventory (`WorldMapPowerUpPoof`,
  `kb/inventory.md`, "Using an item"): the same five frames, on the player's cell, for 20 frames.
