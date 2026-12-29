## 22. The Buzzy Beetle (SMB3-132)

`sprites/enemy/buzzybeetle/normal/` and its color variant 1, `sprites/enemy/buzzybeetle/normal/1/`, all 16 x 16, art facing left.
The pattern table is `OPTS_SETPT5 | $0B` (prg004.asm:283), so patterns `$80`-`$BF` come from `chr011`. Palette 3:
`PalSet_Plains` sprite palette 3 `$0F $36 $27` (prg027.asm:1484), `PalSet_Fort` sprite palette 3 `$07 $36 $27`
(prg027.asm:1499).

```
python image/extract_chr_sprite.py --bank 11 --first-pattern 80 --layout "<layout>" --colours 0F 36 27
python image/extract_chr_sprite.py --bank 11 --first-pattern 80 --layout "<layout>" --colours 07 36 27
```

| File | Layout (`ObjP70`, prg004.asm:421) |
|---|---|
| `buzzy_beetle_walk_1.png` | `95 97` (frame 0) |
| `buzzy_beetle_walk_2.png` | `91 93` (frame 1) |
| `buzzy_beetle_shell.png` | `9B 9Bh` (frames 2, 3, 5) |
| `buzzy_beetle_shell_spin_1.png` | `A1 A1h` (frame 4) |
| `buzzy_beetle_shell_spin_2.png` | `A3 A5` (frame 6) |
| `buzzy_beetle_shell_spin_3.png` | `A5h A3h` (frame 6 mirrored) |

The roll's order in `assets.json` is spin 1, spin 2, shell, spin 3. The ceiling walker uses the walk frames flipped
vertically at draw time: the hardware flips each 8 x 16 sprite, which is the same as flipping the 16 x 16 picture.
`image/mesen_recolour.py --check` passes on them.
