<!-- Dev-Toolbox — Knowledge Base / Tool catalogue -->
### image/extract_chr_sprite.py

Composes a sprite from the original game's CHR banks (`~/Projects/smb3dasm/CHR/chrNNN.pcx`) and colours it with
Mesen's default palette, read from `level/export_level.py` (`NES_PALETTE`) through `image/nes_colours.py`, so
extracted sprites match Mesen screenshots and the level exports, except white, written `FFFFFF`. Index 0 is
transparent.

```
python image/extract_chr_sprite.py --bank 78 --first-pattern 80 --layout "B1 B3 / B5 B7" \
    --colours 0F 30 2A --canvas 16x32 --at 0,8 --output ../src/main/resources/sprites/enemy/brother/boomerang/green/boomerang_brother_walk_1.png
```

| Option | Default | Notes |
|--------|---------|-------|
| `--bank` | required | CHR bank number (`78` reads `chr078.pcx`) |
| `--first-pattern` | `0` | Pattern number, in hex, of the bank's first tile in its PPU window (`80` for `$80`-`$BF`) |
| `--layout` | required | Rows separated by `/`; each sprite a hex pattern with optional `h`/`v`/`hv` flips, or `-` for blank |
| `--colours` | required | The NES colours (hex) of palette indices 1, 2 and 3 |
| `--short` | off | 8x8 sprites instead of 8x16 (even tile over odd tile) |
| `--canvas`, `--at` | the composite's size, `0,0` | Paste the composite on a larger transparent canvas |
| `--dasm` | `~/Projects/smb3dasm` | |

Used for the Boomerang Brother and the boomerang (`kb/sprites_extraction.md`, section 13) and the TIME-UP message
(section 19). The older image scripts colour through `nes_colours.py` too (SMB3-125).

---
