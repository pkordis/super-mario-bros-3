<!-- Sprite Extraction - Knowledge Base -->
## 20. The spade game (SMB3-126)

`dev-toolbox/level/export_spade_game.py` writes every picture from the game's data, and
`dev-toolbox/emulator/capture_spade_game.lua` captures the real thing in headless Mesen (captures under
`captures/output/spade/<suit>[_luigi]/`). Every exported picture, put together as below, matches the captures pixel
for pixel (room for small, big and raccoon, Mario and Luigi; ten roulette positions; the 2, 3 and 5 UP). All numbers
are screen pixels of the 256 x 192 play area, y = NES scanline; a sprite shows one line below its Y byte.

| Output (`src/main/resources/`) | What |
|---|---|
| `sprites/bonus/spade/room/room_{small,big,raccoon}.png`, `room_*_luigi.png` | The room, 256 x 192, no box, no sprites |
| `sprites/bonus/spade/room/toad.png` (32 x 48) | The host, transparent background |
| `sprites/bonus/spade/room/instruction_box.png` (208 x 40) | The empty box, opaque |
| `sprites/bonus/spade/roulette/strip.png` (512 x 158) | Both name tables at scroll 0 (`$2000` then `$2400`), screen lines 34-191 |
| `sprites/bonus/spade/roulette/frame.png` (256 x 192) | What does not scroll; transparent where the bands show |
| `font/dialog/{upper_l,upper_y,lower_d,lower_g,lower_z,exclamation}.png` | The instruction's letters the font lacked |

### The room

- The screen shows the scene's pixel rows 239-430 (`Vert_Scroll` `$EF`): line 0 is the last line of scene row 14,
  and the lower name table (`$2800`, scene rows 15-26) starts on line 1. Name-table row r is on screen line 8r + 1.
- Luigi has his own colours (`BonusGame_PlayerPal`, prg027: BG palette 1 `$1A` for `$16`, palette 2 `$1A $30 $31`
  for `$16 $30 $21`), hence the `_luigi` pictures. Fire, frog, tanooki and the rest show the big picture.
- The box (`$28A4`, 26 x 5 tiles) is at (32, 41). The text starts at `$28C5`: the first character's top-left is
  (40, 49); line pitch 8, column pitch 8 (a line break goes back to column 5, x 40).
- Toad's top-left is (192, 97): sprites X `$C0`-`$D8`, Y `$60`-`$80`; the bottom row has three sprites, so the
  bottom-right 8 x 16 of `toad.png` is empty.
- The font: the room's glyphs (BG pages `$24` / `$5E`) are the same patterns as the Toad House font for every letter
  both use. `!` is pattern `$EA`, `z` is `$8F`, `y` is `$8C`.

### The roulette

- Bands (prg031 `IntIRQ_SpadeGame`): band 1 lines 34-86 (strip rows 0-52), band 2 lines 87-139 (rows 53-105),
  band 3 lines 140-191 (rows 106-157; it goes on to line 192, under the play area). Lines 0-33 are name table
  `$2000` at scroll 0 (the white top rows and two pink lines). Lines 87 and 140 are seen in captures; line 34 with a
  capture where `$2400`'s first pink row was swapped for another tile. Strip row = screen line - 34.
- With band value s (0-511, `PosHi & 1 : Pos`), screen x shows strip column (x + s) mod 512, so screen x 0 shows
  column s. The pictures are centred at strip x 128 (mushroom), 256 (flower), 384 (mushroom) and 0 (star, split over
  the two ends). Locked on slot k (s = 128k), slot k's picture is centred at screen x 128.
- The last line of bands 1 and 2 (86, 139) takes the next band's fine scroll (`s & 7`) part-way along the line,
  from about x 40-70 (the interrupt writes `PPU_SCROLL` mid-line). It shows only when the two bands' `s & 7` differ.
  The pictures leave it out.
- `frame.png`: x 0-7 is the backdrop black on every line (`PPU_CTL2` `$18` hides the left column), lines 0-33 are
  opaque, and the side sprites of `Roulette_DrawBorderSprites` (X 8, 240, 248, Y `$0F`-`$AF`) are opaque. The black
  border row (name-table row 23, lines 184-191) is in both name tables, so it is part of the strip.
- Colours: `PalSel_Tile_Colors` 1, `PalSel_Obj_Colors` 9 of tileset 16, BG pages `$2C` / `$2E`.

### The n UP

- `Roulette_DrawXUpReward`: digit at X 112, U at 124, P at 132, all at screen line `Roulette_xUpY` + 1 to + 16. The
  Y starts at 240, goes up 4 a frame and stops at 92, so the n UP rests on lines 93-108.
- The sprites (`$F3` / `$F5` / `$F7`, `$AB`, `$AD`, palette 3, banks `$32` / `$55`) are the same pixels as
  `sprites/object/card/lives_bonus/digit_{2,3,5}.png` and `up.png` (16 x 16, U and P), so those are reused.

### Colours

All exported PNGs are in Mesen's palette with white `FFFFFF`; `python image/mesen_recolour.py --check` finds none
off the palette.
