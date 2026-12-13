<!-- Sprite Extraction — Knowledge Base -->
## 14. The wood block (SMB3-114)

Both images with `dev-toolbox/image/extract_chr_sprite.py`, colours `$0F $36 $27`: black, (254, 204, 197),
(234, 158, 34), index 0 transparent.

| Output | Command arguments | What it is |
|---|---|---|
| `sprites/object/block/wood/frame_1.png` | `--bank 97 --first-pattern C0 --layout "C0 C2"` | the tile, BG sub-palette 1 |
| `sprites/object/block/wood/bump.png` | `--bank 4 --first-pattern 40 --layout "7F 7Fh"` | the bump sprite, sprite palette 3 |

- **The tile** is a background tile in the animated window (§8), patterns `$C0 $C2 / $C1 $C3` (prg029:2557), so its
  local tiles 0-3 of the `page + 1` bank: UL 0, LL 1, UR 2, LR 3. In 8x16 mode `C0` reads tile 0 over tile 1, which is
  exactly the left column. chr097, chr099, chr101 and chr103 hold the same four tiles, so it does not animate.
- **Checked against a capture:** the 16 x 16 cell (60, 23) of `captures/output/levels/1-3_main/1-3_main_environment.png`
  (the leaf wood block of 1-3) matches the extracted tile on every opaque pixel, and holds exactly the three colours.
- **The bump sprite** is `BounceBlock_Tile[5]` = `$7F $7F` (prg001:1240), the right half the mirror of the left, with
  `BounceBlock_Pal[5]` = `SPR_PAL3` (prg001:1255). `PalSet_Plains`' first sprite row gives palette 3 the same
  `$0F $36 $27` as the tile's BG sub-palette 1 (prg027:1474-1485). It is a plain bevelled block with no grain: 88 of
  its 256 pixels differ from the tile. The original draws it during the bump, and so does the port.
