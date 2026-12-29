## 21. Fortress sprites, lava and the fortress enemies (SMB3-127)

- **Fortress versions**, color variant 1 since SMB3-135 (the `1/` subfolder beside each `0/` folder; until then
  `sprites/fortress/`, same relative paths as below `sprites/`): tiles rendered by the game's own
  loader with tileset 2, its BG CHR pages and the fortress BG palette; sprites recoloured from the existing PNGs with
  `PalSet_Fort` sprite set 0 (prg027.asm:1499), each file's palette taken from its object attributes. The same
  renderer with plains settings reproduces the plains PNGs, apart from one stray `$38` pixel in the plains ? block
  frames 1 and 2. What changes and why: `kb/fortress.md`, "The fortress sprites"; how variants are used: `kb/color-variants.md`.
- **Lava** (`sprites/object/lava/lava_surface_1..4.png`): tile `$94` in the four CHR banks of the level's cycle
  (`$60`, `$62`, `$64`, `$66`), BG palette 4 group 2. The body (`$95`) is the same in every bank, so it is not
  animated.
- **Podoboo** (`sprites/enemy/podoboo/{fortress,castle,hand_trap}/`): bank 18, patterns `$8D`, `$8F`, `$B5`, each drawn
  with its mirror; `podoboo_falling_*` are flipped vertically as the hardware flips them.
- **Roto-Disc** (`sprites/enemy/rotodisc/normal/`): bank 18, `$99 $9B` and `$9D $9F`, in palette 0 (default, fire,
  hammer and statue suits) and palettes 1-3. `hub/` holds tile `$9E` in the grey and red fortress BG palettes.
- **Dry Bones** (`sprites/enemy/drybones/normal/`): bank 19, palette `$0F $30 $2C`. The 16 x 32 walk frames and the
  24 x 16 heap frames are placed on 32 x 32 canvases: walk at x 8, heap at the bottom from x 0, so the body sits at
  x 8-23 in all of them.
- All in Mesen's palette with white `FFFFFF`; `image/mesen_recolour.py --check` passes on them.
