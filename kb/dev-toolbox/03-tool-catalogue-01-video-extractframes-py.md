<!-- Dev-Toolbox — Knowledge Base / Tool catalogue -->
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
