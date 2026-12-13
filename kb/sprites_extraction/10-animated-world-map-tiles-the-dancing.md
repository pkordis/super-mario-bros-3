<!-- Sprite Extraction — Knowledge Base -->
## 10. Animated world map tiles - the Dancing Bush (SMB3-108)

While the map shows, the background pattern table's first half (PPU `$0000`-`$07FF`, patterns `$00`-`$7F`) is
`PatTable_BankSel[0]`: `$14` when the map loads (prg030, "Load world map graphics"), then cycled by
`Map_DoAnimations` (prg011) through `Map_AnimCHRROM` = `$14, $70, $72, $74`. It is a 2 KB window, so pattern `P` of
frame `f` is `chr<page>` tile `P` for `$00`-`$3F` and `chr<page + 1>` tile `P - $40` for `$40`-`$7F`, with
page = 20, 112, 114, 116. The timing is in `kb/world-map-runtime.md`, section 8.

- **The map tile layout** is `Tile_Layout_TS0` (prg012), four tables of 256 bytes in the column-major order of
  section 8: upper left, lower left, upper right, lower right.
- **Dancing Bush**, `TILE_DANCINGBUSH = $B4`: patterns UL `$00`, LL `$01`, UR `$02`, LR `$03`, so tiles 0-3 of
  `chr020`, `chr112`, `chr114` and `chr116`. The four frames all differ.
- **Colours**: a map tile's palette is its tile number's top 2 bits, so `$B4` is background palette 2. World 1's
  (`PalSet_Maps`, prg027, first row) is `$0F, $21, $2A, $37`: black outline, light blue rim, green body, the tan
  ground. RGB from the 2C02 palette (the same one as the map player sprites): `$0F` (0, 0, 0), `$21` (100, 176, 255),
  `$2A` (92, 228, 48), `$37` (247, 216, 165). The tile is fully opaque (index 0 is the black outline, not a hole), like
  an imported map tile.
- **Output**: `sprites/map/bush/dancing/frame_0..3.png`, 16 x 16, frame `f` from page `f`. The script lived in the
  temp folder (Python + Pillow, the `get_tile` reader of section 2); nothing was written to the dasm project.
