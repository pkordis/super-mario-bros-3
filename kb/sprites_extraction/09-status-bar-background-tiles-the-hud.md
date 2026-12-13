<!-- Sprite Extraction — Knowledge Base -->
## 9. Status-bar background tiles — the HUD cards (SMB3-43)

The status bar is drawn with its own CHR banks. Partway down the screen the IRQ switches the BG pattern table to
`StatusBarCHR_0000 = $5C` (2 KB: `$5C`/`$5D`) and `StatusBarCHR_0800 = $5E` (2 KB: `$5E`/`$5F`)
(prg031.asm:1963-1964, 2079-2089). So a status-bar pattern resolves to:

| Pattern range | chr file  | Local tile index |
|---------------|-----------|------------------|
| `$00`–`$3F`   | `chr092`  | `pattern`        |
| `$40`–`$7F`   | `chr093`  | `pattern - $40`  |
| `$80`–`$BF`   | `chr094`  | `pattern - $80`  |
| `$C0`–`$FF`   | `chr095`  | `pattern - $C0`  |

The HUD glyphs (`hud/*.png`) and the status-bar cards come from these banks, not from the level's.

**Lining CHR up with `hud_base.png`.** `hud_base.png` is the 240 × 48 bar from nametable column 1, row 23: a tile at
column `c`, row `r` sits at `x = (c - 1) * 8`, `y = (r - 23) * 8`. The bar's tiles are listed in the `StatusBar`
macro (prg030.asm:117-162).

**Colours.** Match the macro's frame tiles against `hud_base.png` (the method of §8). For the card area it gives
index 1 → black `(0, 0, 0)`, index 2 → white `(255, 255, 255)`, index 3 → the bar's cyan `(181, 235, 242)`; index 0
is not used. `hud_base.png` has a little noise in its black and white (`(4, 4, 4)`, `(251, 251, 251)` and similar),
so take the dominant colour per index rather than requiring a perfect bijection.

**The cards** (`hud/card/{mushroom,flower,star}.png`, 16 × 16, opaque) are the 2 × 2 blocks of `CardUL`,
`CardUR` (top row) and `CardLL`, `CardLR` (bottom row), prg031.asm:2761-2764 — row-major, top left first. The
empty box is four `$FE` tiles, all index 3; `hud_base.png`'s three boxes match it pixel for pixel, which is a good
check that the alignment and colours are right.

**The level-end messages** (SMB3-49) use the same two banks: the level's second background window is switched to
`$5E` for state 5 of the end-level card. "COURSE CLEAR!", "YOU GOT A CARD" and the box's borders are `$80-$A8` in
chr094, the blank `$FC` and the box's inside `$FE` in chr095. They are drawn with background sub-palette 0, which
has the status bar's colours (`$0F $30 $3C`): index 1 black, 2 white, 3 cyan. None uses index 0, so in the game
the cells are opaque, the letters on black. This project's pictures make that black background transparent so the
level shows through: the font cells keep only the white, and `box.png` keeps its black inner outline but is
transparent outside its white border. The letters, "!" and the blank are the bold font, `font/bold/*.png`
(`BoldFontGlyph`), one cell each; the messages are written with it from their text. The box is one composed
picture, `sprites/object/card/message/box.png`. Fonts go under `src/main/resources/font/<font>/`, one folder per
font, named by their look. See `level-completion.md`.

**The lives bonus and the fanfare** (SMB3-48). The "nUP" is three 8 x 16 sprites in palette 1: the digit from chr085
(local `$30-$37`, two tiles each for 1, 2, 3, 5) and "U", "P" from chr050 (local `$2A-$2D`), saved as
`sprites/object/card/lives_bonus/digit_{1,2,3,5}.png` and `up.png` with the in-level card's sprite colours. The card's
twinkle is chr006 local `$10-$17` (two 16 x 16 frames, colour index 2 only), `sprites/object/card/twinkle/`. The
fireworks' dot is the animated background tile local `$29` of chr096, chr098, chr100 and chr102 (one per animation frame),
saved twice: `sprites/object/card/fireworks/bright/` and `dim/`, index 1 clear. See `level-completion.md`.
