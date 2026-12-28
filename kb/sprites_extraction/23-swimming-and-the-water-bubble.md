<!-- Sprite Extraction - Knowledge Base -->
## 23. Swimming frames and the water bubble (SMB3-133)

**Swimming:** `dev-toolbox/image/extract_swim_frames.py` (run from `dev-toolbox`, no arguments) writes every suit's
swim frames, rendered like `extract_player_frame.py` (24 x 32, facing left, Mario's `$16 $36 $0F`).

| Files | Frames and patterns (`SPPF_Table`, prg029) |
|---|---|
| `level/normal/swimming_1..3.png` | `$34` `29 2B - 0D 0F 27`, `$35` `29 2B - 09 0B 25`, `$36` `29 2B - 01 03 3F`, bank 87 (root `$54` + page 3) |
| `level/normal/swimming_idle_1..2.png` | `$3C` `29 2B - 0D 1F 25`, `$3D` `29 2B - 0D 2D 2F`, bank 87 |
| `level/fire/swimming_*.png` | the Super frames recoloured as in section 17; `swimming_1..3` equal `throw_air_3..1` |
| `level/raccoon/swimming_*.png` | the same patterns from bank 3 (root `$00` + page 3); the tail is in the third lower sprite |
| `level/shrunk/swimming_1..3.png`, `swimming_idle.png` | `$46` `25 27`, `$47` `29 2B`, `$48` `29 2F`, `$49` `25 2D` (lower row only), bank 83 (root `$50` + page 3), cut to 16 x 16 |

**The bubble:** `sprites/effect/bubble/bubble.png`, 8 x 16, pattern `$17` of CHR bank 0 (the bank of the splash's
`$11`-`$15`) in sprite palette 1, with `extract_chr_sprite.py --bank 0 --first-pattern 00 --layout "17" --colours 0F
30 16`. Only white is used, so it has no fortress version. The splash pictures are the Podoboo's
(`sprites/effect/splash/`, section 21).

`mesen_recolour.py --check` passes on all of them.
