<!-- Sprite Extraction - Knowledge Base -->
## 19. The TIME-UP message (SMB3-125)

| Output | How |
|---|---|
| `sprites/effect/time_up/time_up.png` (56 x 16) | `python image/extract_chr_sprite.py --bank 50 --first-pattern 0 --layout "21 23 25 27 29 1D 1F" --colours 0F 30 16` |

- `TIMEUP_Sprites` (prg029): T `$21`, I `$23`, M `$25`, E `$27`, - `$29`, U `$1D`, P `$1F`, 8 x 16 sprites, drawn with
  `PatTable_BankSel+2 = $32` (the window for patterns `$00`-`$3F`, `chr050.pcx`) in sprite palette 1.
- Sprite palette 1 of the land levels (`PalSet_Plains`, prg027, `SPR Pal 0` row) is `$0F $30 $16`: black and white;
  the letters use no red. The behaviour is in `kb/time-up.md`.
