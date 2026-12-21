<!-- Dev-Toolbox — Knowledge Base / Tool catalogue -->
### level/export_level.py

Exports one scene of an original level to PNG, straight from the disassembly: the environment alone, the
environment with the starting position of every entry in the scene's object list (a red 16x16 box on the start
cell, labelled with the `OBJ_` name), and the environment with every reward-dispensing block, hidden ones included.

```
python level/export_level.py --level 1-3                  # main scene of 1-3
python level/export_level.py --level 1-3 --scene alt      # the scene its header links to (1-3's coin heaven)
python level/export_level.py --level 1-FA                 # an alternate scene by its own name (1-F's scene 2)
python level/export_level.py --level Plains/1-3           # Theme/name form when a name is ambiguous
python level/export_level.py --layout W103L --objects W103O --tileset 1
python level/export_level.py --list                       # every level file, which scene it is, objects, tileset
```

| Option | Default | Notes |
|--------|---------|-------|
| `--level` / `--layout` / `--list` | (one required) | `--level` is a file name under `smb3dasm/PRG/levels/` |
| `--objects`, `--tileset` | from the world map tables, or the scene linking to it | Required only for layouts nothing reaches (Vs, empties, unused) |
| `--scene` | `main` | `alt` follows the layout header's alternate layout, objects and tileset |
| `--scale` | 1 | Integer upscale; labels grow with it |
| `--palette` | built-in Mesen default (2C02) palette | 192-byte `.pal` file, e.g. exported from Mesen or FCEUX, for other NES colors |
| `--random-frames` | 13 | Frames of `Randomize` after the title screen seeds `Random_Pool`; moves the random decorations |
| `--random-pool` | (from `--random-frames`) | Exact `Random_Pool` bytes in hex (RAM `$0781-$078A`) to reproduce one load |
| `--output` | `captures/output/levels/<name>/` | |
| `--dasm` | `~/Projects/smb3dasm` | |

**Finding a scene (SMB3-129).** The script builds the ROM first, then indexes every layout: those in a world map's tables (`Wn_LevelLayout`, `_S2`, `_S3`, `_S4`, one line per map screen, read as one table) are scene 1, and each one's header link (alternate layout, objects and tileset) is followed to scene 2, 3, ... A link counts only when its address is a level file's label in the banks its tileset maps, so a header that links nowhere is not followed. `--list` prints `scene 1 (on a map)` or `scene N, alternate of <level>` with the objects address and tileset; `--level` takes any indexed scene by its own name (`1-FA`), with no `--objects` or `--tileset`. `--scene alt` on a level with no real link stops with a message instead of running the loader on garbage, and a loader failure (wrong tileset passed by hand) is reported in one line. Object tables given as a literal address (`$0700` for Toad houses) are read as that address.

Writes `<name>_environment.png`, `<name>_objects.png`, `<name>_reward_blocks.png` and `<name>_objects.json`. The
JSON holds the header fields, the tile grid (one row of hex tile ids per string), every object with its id, name,
column, row and pixel position, every reward block (below), plus the random pool the load used.

**Reward blocks.** Every tile of the loaded grid is classified with the game's own bump tables in prg008, so the
list matches what bumping the block does in play. `Level_ActionTiles` gives one base tile per group,
`Level_ActionTiles_Range` the group's size and `Level_ActionTiles_OffFix` the group's start in `LATP_PowerUps` (the
reward code) and `LATR_BlockResult` (the tile left behind). The groups are 0 green note, 1 coin-heaven launcher
note, 2 note blocks (`$2E-$31`), 3 wood blocks (`$72-$75`), 4 ? blocks and bricks (`$60-$70`), 5 invisible blocks
(`$44` coin, `$45` 1-up, `$46` coin-heaven note) and 6 the invisible plain note (`$03`). Groups 0-3 react to any
hit, groups 4-6 only to a hit from below. Groups 5 and 6 are the hidden blocks. Each JSON entry has `tile`, `name`
(`TILEA_*`), `reward`, `hidden`, `upward_hit_only`, `column`, `row`, `x` and `y`. Reward codes map to
`mushroom_or_flower` (1), `mushroom_or_leaf` (2), `star` (3), `coin` (4), `coin_or_star` (5, a star only while the
player is invincible), `vine` (7), `ten_coins` (8), `one_up` (9) and `p_switch` (10). Tiles with code 0 (nothing,
e.g. plain note or wood blocks and the muncher `$66`) or 6 (plain brick) are left out. The one exception is the
invisible coin-heaven note `$46`: its code is 0, but its result tile is `$10` (the launcher note), so it is listed as
`coin_heaven_note`. The visible launcher `$71` is not listed. The overlay draws visible blocks in orange and hidden
ones in magenta. The loader already replaces a collected 1-up brick with an empty block (`LoadLevel_PowerBlock`,
prg014), so a fresh load shows every 1-up. The desert-only pipeworks group is skipped, since it never gives
anything. Checked: 1-1 lists 10 visible blocks, 1-2 a hidden 1-up at column 75 row 13, 1-5 a hidden coin-heaven
note at column 57 row 12, 2-2 a hidden 1-up at column 77 row 17.

**Random decorations.** Plains fixed-size generator 3, `LoadLevel_RandomPUpClouds` (prg014), places 60 power-up
clouds (`TILE1_PUPCLOUD_M/F/S`) on rows 0-9. Each cloud calls `Randomize` and takes its row and column from
`RandomN` and `RandomN+1`. 1-3's layout starts with this generator (`00 00 03`). The game seeds `Random_Pool` once on
the title screen (`$88`, prg024) and calls `Randomize` every frame in the NMI (prg031), so the clouds land in a
different place on every play. An all-zero pool never changes, which is why the script used to put all 60 clouds on
the top-left cell. The script now seeds the pool as the title screen does and shuffles it `--random-frames` times (13 by default since SMB3-129, 600 before).
Terrain and other generators drawn later cover some of the clouds, so fewer than 60 show (37 in 1-3 with the
default). To match one load seen in Mesen, break on `LevelLoad_ByTileset`, read RAM `$0781-$078A`, and pass those
bytes as `--random-pool`.

**Colors.** A tile pixel's color is an NES color index ($00-$3F) from the level's BG palette, turned into RGB through
a 64-entry table. The built-in table is Mesen's default 2C02 palette (`_ppuPaletteArgb[0]` in Mesen2's
`Core/NES/NesDefaultVideoFilter.cpp`), so exports match Mesen screenshots taken with its default video settings: the
Plains sky, index $3C, is `#B5EBF2`. The FCEUX palette the script used before gave `#00FCFC` for the same index.

How it works:

1. Copies the disassembly to `%TEMP%/smb3-level-export`, assembles it with the bundled `nesasm.exe` and reads
   label addresses from the generated `smb3.fns`. The dasm checkout itself is not touched.
2. Resolves `--level` through the `Label: .include "PRG/levels/..."` lines, then finds the label in the
   `Wn_LevelLayout` table of `PRG/maps/World*S.asm`. The same index in `Wn_ObjSets` gives the object list and the
   low nibble of `Wn_ByRowType` gives the tileset.
3. Runs the game's own `LevelLoad_ByTileset` in a small 6502 emulator, with `$A000`/`$C000` mapped per
   `PAGE_A000_ByTileset`/`PAGE_C000_ByTileset`, so `Tile_Mem` comes out exactly as the game builds it. A horizontal
   scene is 27 rows by 16 columns per screen (`$1B0` bytes per screen), a vertical scene 15 rows per screen
   (`$F0` bytes per screen).
4. Draws each tile from `TileLayout_ByTileset` (upper-left, lower-left, upper-right, lower-right pattern tables),
   the BG CHR pages picked by header byte 7 through `Level_BG_Pages1/2` (the first animation frame of the second
   page), and the BG palette picked by header byte 5 from `Palette_By_Tileset`. The top two bits of a tile id pick
   its palette.
5. Reads the object list from bank 6: one unused byte, then `id, column, row` triples up to `$FF`.

Caveats: object positions in vertical scenes are assumed to be `row >> 4` screens of 15 rows plus `row & 15` rows,
which has not been checked against a vertical level. Objects are drawn as boxes, not as their sprites. Special
entries in the object list (end-of-level card, warp triggers, auto-scroll, cannon fire) are marked like enemies.
