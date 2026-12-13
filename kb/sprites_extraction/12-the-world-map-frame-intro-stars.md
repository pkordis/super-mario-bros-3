<!-- Sprite Extraction — Knowledge Base -->
## 12. The world map frame, intro, stars and cleared panels (SMB3-110)

Background patterns `$80`-`$FF` are `PatTable_BankSel[1]` = `$16` while the map shows and do not animate: `$80`-`$BF`
is `chr022`, `$C0`-`$FF` `chr023` (`$00`-`$7F` as in section 10, page 20). Sprites as in section 11 (`chr032` to
`chr035`). An 8x16 sprite of pattern P is tile `P & $FE` over `P | 1`. The colours, from `PalSet_Maps` (prg027, the
World 1 row) and the 2C02 values already used: BG palette 0 `$0F $0F $30 $3C` = black, black, white, cyan
(181, 235, 242); map sprite palette 0 `$16 $36 $0F` (red (181, 49, 32), peach (255, 204, 197), black; colour 1 `$17`
(153, 78, 0) for Tanooki); map sprite palette 3 `$30 $16 $0F` (white, red, black).

| Output | Source |
|---|---|
| `sprites/map/border/frame.png` | Drawn, not copied: 256 x 192 black, the window (16, 32)-(239, 183) transparent, the line (255, 204, 197) of BG pattern `$CE` (rows 3-4) and the corners of sprites `$03`, `$05`, `$07`, `$09` (`Map_BorderSprites`), aligned to the background (the sprites are a line lower in the original). |
| `sprites/map/intro/card.png` | `Video_DoWXMario00`: `$A0`, `$A1` x 14, `$A2` on top, `$E6` / `$E7` on the sides, `$FE` inside, `$E3`, `$E4` x 14, `$E5` below; "WORLD" (`$D8 $F0 $E9 $EC $EE`) at cell (4, 2) and the times sign `$FB` at (11, 5); BG palette 0. |
| `font/outlined/<glyph>.png` | One 8 x 8 cell each, opaque, BG palette 0: `w $D8`, `o $F0`, `r $E9`, `l $EC`, `d $EE`, `m $BA`, `a $BC`, `i $FC`, `u $DA`, `g $EB`, digits `$F0`-`$F9` (the "0" is the "O"), `space $FE`. White letters with a black outline on the card's cyan. |
| `sprites/player/mario/map/icon/normal.png`, `tanooki.png` | `Map_WorldIntro_PSPat`: `$2D` + `$2F` (small to Raccoon), `$79` + `$7B` (Tanooki), sprite palette 0. |
| `sprites/map/intro/star/frame_0..1.png` | `MapStarsIntro_Patterns` `$67`, `$69`: the left sprite as is, the right one flipped both ways (`MSI_DrawStar`), sprite palette 3. |
| `sprites/map/level/flip/frame_0..1.png` | `Map_ClearLevelFXPatterns` `$B5` (face-on) and `$A1` (edge-on): the left sprite and its mirror, sprite palette 3. |
| `sprites/map/level/cleared/m.png`, `l.png` | `Map_PanelCompletePats` `$88 $89 $8A $8B` and `$DC $DD $DE $DF` (UL, LL, UR, LR), BG palette 0: an opaque panel, white with a cyan letter. |
| `sprites/map/badge/m.png`, `l.png` (SMB3-112) | `Map_Marker_MorL` `$63` (Mario) and `$4F` (Luigi), one 8x16 sprite each: `chr033` tiles 34 over 35, and 14 over 15. Sprite palette 3; only indices 1 (white) and 3 (black) are used: a white circle with a black outline and letter, rows 2-12 of the 16, the rest transparent. 8 x 16. |

The script (`extract_map_runtime.py`, Python + Pillow) lived in the temp folder; nothing was written to the dasm
project. The badges were cut the same way (`extract_map_badge.py`, temp folder). A per-player initial beyond M and L,
or the card's font beyond the two names, needs new cells from the same banks.
