# Dev-Toolbox — Knowledge Base

**Before writing a new script for any analysis or automation task, read this file
and check `dev-toolbox/` first.** A ready-made tool may already exist. If it does
not, build it in that directory so it is reusable by the next agent.

---

## Directory layout

```
dev-toolbox/
├── video/          # AVI / video file utilities
├── image/          # PNG / strip / frame-sequence utilities
├── animation/      # Sprite trajectory & offset extraction
├── audio/          # Waveform analysis, lossless Ogg trimming, loudness matching, square-note rendering
├── db/             # One-off database clean-ups (pymongo)
├── emulator/       # Mesen Lua scripts that trace the original game's RAM
├── level/          # Original level export (layout + objects to PNG)
└── misc/           # Everything else
```

All tools are self-contained Python scripts. Each one accepts `--help` and documents
its own options. They have no shared dependencies beyond the standard library and
`Pillow` (plus `opencv-python` where noted, and `pymongo` for `db/`). Install once:

```
pip install pillow opencv-python
```

---

## Running tools — MANDATORY conventions on Windows

**Always use the PowerShell trampoline pattern.** The `execute_cmd` tool is
unreliable when Python is invoked directly with quoted paths that contain
hyphens. The safe pattern is:

1. Write a short `.ps1` trampoline to the `dev-toolbox/` directory:

```powershell
Set-Location "C:/Users/pkordis/Projects/super-mario-bros-3/dev-toolbox"
python video/extract_frames.py --start 00:10 --end 00:20
```

2. Run it with forward slashes and `-File`:

```
powershell -File C:/Users/pkordis/Projects/super-mario-bros-3/dev-toolbox/run_tool.ps1
```

3. Use a new trampoline filename for each invocation — reusing a previously-run
   filename can cause the tool execution to be silently skipped.

---

## Tool catalogue

### video/extract_frames.py

Splits any AVI (or other OpenCV-supported video) into sequentially numbered PNG
frames. The primary input for all animation capture work.

```
python video/extract_frames.py [--input PATH] [--output DIR] [--start MM:SS] [--end MM:SS]
```

| Option | Default | Notes |
|--------|---------|-------|
| `--input` | only `.avi` in `captures/input/` | Aborts if 0 or >1 found |
| `--output` | `captures/output/<stem>/` | Numbered `cap_0000000000.png`, `cap_0000000001.png`, … |
| `--start` | beginning of file | Time-code window start |
| `--end` | end of file | Time-code window end |

Output counter always starts at 0 regardless of `--start`. Requires `opencv-python`.

Typical workflow:

1. Copy the emulator recording to `captures/input/<name>.avi`.
2. Run with `--start`/`--end` to isolate the relevant action.
3. Rename the output folder to something descriptive, e.g.
   `captures/output/single_coin_reward_q_block_bounce/`.
4. Use the frames with the image tool or feed them to an analysis script.

---

### image/stitch_strip.py

Takes a folder of per-frame PNG captures and stitches them side-by-side into a
single horizontal strip PNG. The strip is the canonical input for trajectory
and colour analysis scripts.

```
python image/stitch_strip.py --input DIR [--output PATH] [--scale N] [--frames A B]
```

| Option | Default | Notes |
|--------|---------|-------|
| `--input` | required | Directory of `cap_XXXXXXXXXX.png` files |
| `--output` | `../captures/our_impl.png` | Output strip path |
| `--scale` | 1 | Downsample factor (e.g. `4` → NES native resolution) |
| `--frames` | all | Inclusive range, e.g. `--frames 209 286` |

The strip is `N_frames × frame_width` pixels wide and `frame_height` pixels tall.
Frame 0 of the strip = first selected frame. Frame index in the strip is therefore
relative to the selection, not to the original video.

---

### animation/measure_trajectory.py

Reads a strip PNG and, for each strip frame, finds the topmost pixel of a target
colour within an optional X window. Reports per-frame Y coordinates and offsets
relative to a reference row. Produces Java array literals ready to paste into code.

```
python animation/measure_trajectory.py \
    --strip PATH \
    --color R G B [--tolerance N] \
    --reference-row Y \
    [--x-center X --x-radius R] \
    [--scale N] \
    [--output-java]
```

| Option | Default | Notes |
|--------|---------|-------|
| `--strip` | required | Strip PNG path |
| `--color` | required | Target RGB (e.g. `234 158 34` for coin orange) |
| `--tolerance` | 15 | Per-channel tolerance for colour matching |
| `--reference-row` | required | NES Y of the reference object edge (block top etc.) |
| `--x-center` | full width | NES X of the sprite's expected horizontal centre |
| `--x-radius` | full width | Search window half-width in NES pixels |
| `--scale` | 4 | Pixel scale factor (strip pixels per NES pixel) |
| `--output-java` | off | Print result as a Java `int[]` literal |

Output columns: `frame | top_y_nes | offset_from_reference`.
Positive offset = sprite is above the reference row.

**Key caveat — occlusion by other sprites**: if a foreground sprite (bouncing
block, score popup) shares the same colour or overlaps the target, the measured
Y will be wrong for those frames. Always cross-check suspicious values visually
against the individual cap frames in `captures/output/` before trusting the table.
Occlusion is the most common cause of anomalous dips in a trajectory table.

---

### animation/measure_multi_object.py

Like `measure_trajectory.py` but tracks several independently-coloured objects
across the same strip simultaneously. Reports a separate column per object. Useful
when a bouncing block, a coin, and a score popup all appear in the same capture.

```
python animation/measure_multi_object.py \
    --strip PATH \
    --objects "coin:234,158,34" "score:255,254,255" \
    --reference-row Y \
    [--scale N] \
    [--output-java]
```

Each `--objects` entry is `label:R,G,B`. Separate X windows can be appended:
`"coin:234,158,34:xcenter=128:xradius=20"`.

---

### image/compare_frames.py

Diffs two PNG frames or two full strip files pixel-by-pixel and highlights
changed regions. Useful for confirming that a code change only affects the
intended pixels.

```
python image/compare_frames.py --a PATH --b PATH [--output PATH]
```

Writes a diff image where unchanged pixels are dimmed and changed pixels are
highlighted in red. Prints a summary of changed pixel count and bounding box.

---

### image/crop_region.py

Crops a fixed rectangular region out of every frame in a strip or a folder of
PNGs. Use this to isolate a single sprite or tile before colour analysis.

```
python image/crop_region.py \
    --input PATH \
    [--x X --y Y --w W --h H] \
    [--scale N] \
    --output PATH
```

Coordinates are in NES pixels; `--scale` converts to strip pixels.

---

### image/extract_chr_sprite.py

Composes a sprite from the original game's CHR banks (`~/Projects/smb3dasm/CHR/chrNNN.pcx`) and colours it with
Mesen's default palette, read from `level/export_level.py` (`NES_PALETTE`), so extracted sprites match Mesen
screenshots and the level exports. Index 0 is transparent.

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

Used for the Boomerang Brother and the boomerang (`kb/sprites_extraction.md`, section 13). The older image scripts
(`extract_player_frame.py`, `generate_mini_goomba_sprite.py`, `generate_star_sprites.py`) still hard-code their RGB
values.

---

### misc/dump_colors.py

Prints all distinct RGBA colours in a PNG (or in a region of it), sorted by
frequency. Essential first step when you don't know the exact RGB values of a
target sprite.

```
python misc/dump_colors.py --input PATH [--x X --y Y --w W --h H] [--top N]
```

---

### audio/analyze_waveform.py

Analyses a 16-bit PCM WAV. Needs `numpy`. For an `.ogg`, first decode it to WAV
with jME's own decoder (load it with an `AudioKey` that is not a stream, then
write `AudioBuffer.getData()` behind a 44-byte WAV header). That way the
analysis sees exactly what the game plays.

```
python audio/analyze_waveform.py --wav PATH [--ogg PATH] [--envelope-ms N] [--range START_MS END_MS]
python audio/analyze_waveform.py --wav PATH --segments [--gap-ms N] [--silence-db DB]
```

| Option | Default | Notes |
|--------|---------|-------|
| `--wav` | required | 16-bit PCM WAV |
| `--ogg` | none | The source Ogg. Compares the decoded length with the Ogg's own sample count |
| `--envelope-ms` | 2 | Window of the printed peak envelopes |
| `--range` | none | Also print the envelope and every left-channel sample between two times |
| `--segments` | off | One line per file: each sounding stretch with its start, end, peak and attack |
| `--gap-ms` | 20 | Silence that separates two segments |
| `--silence-db` | -70 | Level below which a sample counts as silent |

The default report covers:
- where the signal first and last crosses -70 to -30 dBFS (the lead-in and the tail)
- the DC offset
- the first and last frames
- the largest sample-to-sample jump near the end, which is where a click would show
- peak envelopes of the start and of the end

`--segments` is how the recorded pop after the jump was found: it shows up as a
second, 13 ms segment.

---

### audio/trim_ogg_end.py

Shortens an Ogg Vorbis file at a given time **without re-encoding** (no ffmpeg or
Vorbis encoder is needed, only the standard library). The packets past the cut are
dropped, and the last page is marked as the end of the stream with its granule
position (the total sample count) set to the cut. The audio that stays is bit for
bit what it was. Used in SMB3-73 to cut the silence after the level completion
jingles.

```
python audio/trim_ogg_end.py --ogg PATH --report
python audio/trim_ogg_end.py --ogg IN.ogg --out OUT.ogg --end-ms N
```

| Option | Default | Notes |
|--------|---------|-------|
| `--ogg` | required | Ogg Vorbis file to read |
| `--out` | none | Where to write the shortened file. Without it, only the report is printed |
| `--end-ms` | none | Where the shortened file ends |
| `--report` | off | List the pages and their granules |

- Each packet's sample count comes from the two block sizes and the packet's mode
  bit, assuming libvorbis's usual two modes (0 short, 1 long). The tool checks this
  against every page's own granule and refuses to write when they disagree.
- jME's non-streamed load stops exactly at the cut. Its streaming load plays every
  packet kept, so it may run up to one block (about 23 ms) past the cut.
- Workflow: find the end of the sound with `analyze_waveform.py` (the "-70 dBFS
  last at" line), cut a little after it, decode the result with jME again, and
  check that the kept samples equal the original's and the dropped part is silent.

### audio/amplify_to_ogg.py

Amplifies a WAV to the loudness of `level_start.ogg` (-17.6 LUFS integrated, ITU-R BS.1770, hardcoded as
`TARGET_LUFS`) and writes `<same name>.ogg` (Vorbis) next to it. Needs `pip install numpy soundfile pyloudnorm`.

```
python audio/amplify_to_ogg.py PATH.wav [--force]
```

| Option | Default | Notes |
|--------|---------|-------|
| `PATH.wav` | required | Any WAV libsndfile reads |
| `--force` | off | Overwrite an existing `.ogg` |

- Loudness, not peak, is matched: `level_start.ogg` is a dense tone (peak -12.85 dBFS, -17.6 LUFS), so a WAV with
  the same peak can be 14 dB quieter to the ear. `smb3_level_in.wav` (Desktop) peaks at -12.72 dBFS but measures
  -31.73 LUFS, so it needs +14.13 dB.
- If the gain takes peaks above -3 dBFS, a tanh soft knee squashes them under a -1 dBFS ceiling (headroom for the
  Vorbis encoder's overshoot). For `smb3_level_in.wav` that is 14.5 ms of samples; the result reads -17.63 LUFS,
  peak -0.52 dBFS.
- Sample rate and channel count are kept (the project's files are 44 100 Hz stereo; jME also plays 48 000 Hz).
- The Vorbis file is written in 4096-frame blocks: libsndfile 1.2.2 crashes on one large write and leaves an empty
  4333-byte file.
- A clip shorter than the meter's 400 ms block (pyloudnorm refuses it: "Audio must have length greater than the block
  size") is measured repeated end to end until it fills a block, which keeps its own loudness; padding with silence
  would read it quieter and over-amplify it. `boomerang.wav` (Desktop, 0.33 s, 48 000 Hz stereo) measures
  -27.48 LUFS, gets +9.88 dB, and its Ogg reads -18.01 LUFS: the amplified samples hit -17.6 exactly, and Vorbis
  loses about 0.4 dB on a clip this short and quiet.

### audio/render_square_notes.py

Renders a sequence of NES square-channel notes to an Ogg Vorbis file, levelled against a recording of another sound
made the same way. Written in SMB3-111 for the map's inventory flip, which the download lacks (`kb/sound.md`, "The
inventory flip"). Needs `pip install numpy soundfile`.

```
python audio/render_square_notes.py --notes 6A:5,5F:5,47:7 --out PATH.ogg `
    --reference-ogg ../src/main/resources/sound/effects/move_cursor.ogg --reference-notes 2A:5,23:10 `
    [--duty 0.5] [--force]
```

| Option | Default | Notes |
|--------|---------|-------|
| `--notes` | required | `PERIOD:FRAMES,...`: the timer period in hex, held for that many 60.0988 Hz frames |
| `--out` | required | The `.ogg` to write; refuses to overwrite without `--force` |
| `--reference-ogg` | required | A 44 100 Hz recording of a sound on the same channel, duty and volume |
| `--reference-notes` | required | That recording's notes |
| `--duty` | 0.5 | 0.125, 0.25, 0.5 or 0.75 |

- Frequency is `1789773 / (16 * (period + 1))`. Each note restarts the waveform at phase 0, as a write to `$4003` does.
- The square is band-limited (odd and even harmonics of the pulse below 14 kHz), then put through the NES output's two
  first-order high-pass filters, 90 Hz and 440 Hz, and followed by 30 ms of silence.
- The level: the reference notes are rendered and scaled until their RMS matches the recording's sounding part (from
  the first to the last sample above 5% of its peak); the output gets that gain, and the recording's lead-in. For
  `move_cursor.ogg` the gain is -16.26 dB, the lead-in 17.2 ms, and the rendered move reads -17.05 LUFS against the
  recording's -17.02, with the same frequencies frame for frame.
- Written as stereo Vorbis in 4096-frame blocks (see `amplify_to_ogg.py`).

### db/clear_npc_enemy_tiles.py

Backs up the stored level scenes, then clears the enemy part tiles from their NPC layer: every NPC cell holding a
tile of type `ENEMY_PART` becomes 0, the empty cell; other NPC tiles are kept. Since SMB3-84 an enemy is a placement
in the NPC layer's `enemyPlacements` list, and part tiles no longer spawn anything, so run this once per database on
the SMB3-84 code, then place the enemies again in the editor.

```
pip install pymongo
python db/clear_npc_enemy_tiles.py                          # lists what it would clear, per scene
python db/clear_npc_enemy_tiles.py --title W01-L02-S01      # only that scene (repeatable)
python db/clear_npc_enemy_tiles.py --apply                  # writes the backup, then clears
python db/clear_npc_enemy_tiles.py --restore <backup.json>  # puts the backed-up scenes back
```

- The connection comes from the same properties files as the other `db/` tools (`collection.level-scenes` and
  `collection.tiles` for the collection names).
- `--apply` writes the whole documents of the scenes it will change to `~/smb3-db-backups/levelScenes-<time>.json`
  (MongoDB extended JSON, every field kept; `--backup-dir` changes the folder) before it changes anything, and prints
  the restore command.
- It only rewrites `layers.NON_PLAYABLE_CHARACTERS.tileIds`; the rest of each scene is untouched.
- Nitrite is not covered, as for the other `db/` tools.
### db/merge_linked_tiles.py

Merges every tile linked to another tile's object into that tile, in the stored `levelScenes` and `worldMaps`: each
cell holding the linked tile, in any layer, gets the object's tile id (a link through several tiles goes to the
last). The editor does this itself when a link is made since SMB3-108 (`kb/editor.md`, "Linking merges the tile"); the
script is for the links made before. The tiles are not changed.

```
pip install pymongo
python db/merge_linked_tiles.py              # lists the merges and the cells it would change
python db/merge_linked_tiles.py --apply      # backs up the changed documents, then merges
python db/merge_linked_tiles.py --restore <backup.json>   # the file name says levelScenes or worldMaps
```

- The connection comes from the same properties files as the other `db/` tools. Backups go to `~/smb3-db-backups`
  (`<collection>-merge-<timestamp>.json`). Nitrite is not covered.
- Run once on 2026-12-06: tile 1132 into 1095 (no cell), tile 1170 into 1223 (47 cells of one world map).
### db/delete_virtual_tile_records.py

Deletes the stored Rendering Starter and Spawn Point tile records (type `RENDERING_STARTER` or `SPAWN_POINT`,
ids 1 and 2) from the Mongo `tiles` collection. SMB3-75 turned both into virtual objects and removed the tile
types, and a stored tile whose type no longer exists cannot be read back, so the editor does not start until
they are gone. Run it once per database, before starting the editor on the SMB3-75 code.

```
pip install pymongo
python db/delete_virtual_tile_records.py            # lists what it would delete
python db/delete_virtual_tile_records.py --delete   # deletes it
```

- The connection comes from `src/main/resources/application.properties`, overridden by the git-ignored
  `application-local.properties` (host, port, database, username, password, `collection.tiles`). The user is
  authenticated against the database itself, as `MongoDBConfig` does.
- It matches by type, not by id, and prints every record it finds first.
- Nitrite is not covered: there is no local `smb3.db` in use. A Nitrite store would need the same two records
  removed by hand.

### db/move_enemy_placement.py

Moves one enemy placement of a stored level scene from one pixel to another, after writing the whole scene to a
backup. Used in SMB3-95 to put the first red Para-Goomba of World 1-2 back on its cell.

```
pip install pymongo
python db/move_enemy_placement.py --title W01-L02-S01 --from 914 337 --to 912 336           # shows the move
python db/move_enemy_placement.py --title W01-L02-S01 --from 914 337 --to 912 336 --apply   # backs up, moves
python db/move_enemy_placement.py --restore <backup.json>                                   # puts the scene back
```

- The connection, the backup folder and the backup format are the same as for `db/clear_npc_enemy_tiles.py`.
- It refuses unless exactly one placement sits on the `--from` pixel, and the update only applies if that placement
  is still there.
- Nitrite is not covered, as for the other `db/` tools.

### emulator/trace_objects.lua

A Mesen (1 or 2) Lua script that traces every object slot holding one object id, frame by frame, from the
original game's RAM. Written in SMB3-95 to get the hopping red Para-Goomba's real behaviour in World 1-2 to compare
with the port.

- Open it in Mesen's script window (Debug > Script Window) and run it while playing. `OBJECT_ID` at the top picks
  the object (`$73` hopping Para-Goomba, `$74` mini-goomba dispenser).
- The script window log shows each spawn, deletion, facing change and grounded 64-tick re-face beat, with the
  player's X and the scroll.
- With "Allow access to I/O and OS functions" on in the script settings, it also writes one CSV row per frame per
  traced slot to `%USERPROFILE%/smb3-object-trace.csv`: the player's position, velocity and in-air flag, the scroll,
  and the object's state, spawn index, position, velocity, facing, `Var4`, `Var5`, timer, detection bits and the X
  and Y fraction accumulators.
- The RAM addresses are taken from `smb3dasm/smb3.asm` (the in-level context of `$75`-`$F3`).

### level/export_level.py

Exports one scene of an original level to PNG, straight from the disassembly: the environment alone, and the
environment with the starting position of every entry in the scene's object list (a red 16x16 box on the start
cell, labelled with the `OBJ_` name).

```
python level/export_level.py --level 1-3                  # main scene of 1-3
python level/export_level.py --level 1-3 --scene alt      # the scene its header links to (1-3's coin heaven)
python level/export_level.py --level Plains/1-3           # Theme/name form when a name is ambiguous
python level/export_level.py --layout W103L --objects W103O --tileset 1
python level/export_level.py --list                       # every level file, its label, objects and tileset
```

| Option | Default | Notes |
|--------|---------|-------|
| `--level` / `--layout` / `--list` | (one required) | `--level` is a file name under `smb3dasm/PRG/levels/` |
| `--objects`, `--tileset` | from the world map tables | Required for layouts not on a world map (bonus rooms, exits, Vs) |
| `--scene` | `main` | `alt` follows the layout header's alternate layout, objects and tileset |
| `--scale` | 1 | Integer upscale; labels grow with it |
| `--palette` | built-in Mesen default (2C02) palette | 192-byte `.pal` file, e.g. exported from Mesen or FCEUX, for other NES colors |
| `--random-frames` | 600 | Frames of `Randomize` after the title screen seeds `Random_Pool`; moves the random decorations |
| `--random-pool` | (from `--random-frames`) | Exact `Random_Pool` bytes in hex (RAM `$0781-$078A`) to reproduce one load |
| `--output` | `captures/output/levels/<name>/` | |
| `--dasm` | `~/Projects/smb3dasm` | |

Writes `<name>_environment.png`, `<name>_objects.png` and `<name>_objects.json`. The JSON holds the header
fields, the tile grid (one row of hex tile ids per string) and every object with its id, name, column, row and
pixel position, plus the random pool the load used.

**Random decorations.** Plains fixed-size generator 3, `LoadLevel_RandomPUpClouds` (prg014), places 60 power-up
clouds (`TILE1_PUPCLOUD_M/F/S`) on rows 0-9. Each cloud calls `Randomize` and takes its row and column from
`RandomN` and `RandomN+1`. 1-3's layout starts with this generator (`00 00 03`). The game seeds `Random_Pool` once on
the title screen (`$88`, prg024) and calls `Randomize` every frame in the NMI (prg031), so the clouds land in a
different place on every play. An all-zero pool never changes, which is why the script used to put all 60 clouds on
the top-left cell. The script now seeds the pool as the title screen does and shuffles it `--random-frames` times.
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

---

## How to add a new tool

1. Place the script in the appropriate subdirectory (`video/`, `image/`,
   `animation/`, or `misc/`). Create a new subdirectory if needed.
2. Add `--help` support (use `argparse`).
3. Follow the path conventions below.
4. Add a section to this file under the **Tool catalogue** heading.

### Path conventions for scripts

All scripts resolve project paths relative to their own location. The
`dev-toolbox/` directory is one level below the project root:

```python
import os

TOOLBOX_DIR  = os.path.dirname(os.path.abspath(__file__))      # dev-toolbox/<sub>
TOOLBOX_ROOT = os.path.dirname(TOOLBOX_DIR)                    # dev-toolbox/
PROJECT_ROOT = os.path.dirname(TOOLBOX_ROOT)                   # super-mario-bros-3/
CAPTURES_DIR = os.path.join(PROJECT_ROOT, 'captures')
RESOURCES_DIR = os.path.join(PROJECT_ROOT, 'src', 'main', 'resources')
```

Never hardcode absolute paths. Never write output files into the dasm project
(`~/Projects/smb3dasm`); that project is read-only reference material.

---

## Worked example — coin pop trajectory

This is exactly the kind of task these tools exist for. The full workflow:

```
# 1. Extract frames from the AVI around the block-hit event
python video/extract_frames.py --start 00:03 --end 00:06

# 2. Rename the output folder
# captures/output/single_coin_reward_q_block_bounce/

# 3. Stitch only the relevant frames into a strip (scale 4 → NES pixels)
python image/stitch_strip.py \
    --input captures/output/single_coin_reward_q_block_bounce \
    --output captures/strip.png \
    --scale 4 \
    --frames 209 286

# 4. Find the exact coin colour first
python misc/dump_colors.py --input captures/strip.png --top 20

# 5. Measure the coin's Y trajectory, reference = block top row
python animation/measure_trajectory.py \
    --strip captures/strip.png \
    --color 234 158 34 \
    --tolerance 15 \
    --reference-row 112 \
    --x-center 128 --x-radius 20 \
    --scale 4 \
    --output-java
```

The `--output-java` flag prints the offsets ready to paste into `Y_OFFSETS`.

**When offset values look wrong for a cluster of frames** (sudden dip, then
recovery — like frames 2–5 in the coin pop), the cause is almost always
occlusion: another sprite (the bouncing block top, a score popup) is in front
of the coin and the detected topmost pixel belongs to that sprite instead.
Verify by opening the corresponding individual cap frames from
`captures/output/<name>/` and inspecting visually. Use `image/crop_region.py`
to isolate the exact pixel region if needed.

---

## Relationship to other KB documents

- `kb/sprites_extraction.md` — CHR data extraction, palette mapping, tile
  pairing rules. Read this when you need to extract sprite artwork rather than
  measure animation data.
- `AGENTS.md` — overall project conventions, dasm index, code style rules.
  Always read before making structural changes.
