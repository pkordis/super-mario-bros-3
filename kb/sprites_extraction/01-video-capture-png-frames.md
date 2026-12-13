<!-- Sprite Extraction — Knowledge Base -->
## 1. Video capture → PNG frames

### Tool
`dev-toolbox/extract_frames.py` — extracts every frame of an AVI to numbered PNGs.

### Usage
```
# Full video
python dev-toolbox/extract_frames.py

# Time-windowed
python dev-toolbox/extract_frames.py --start MM:SS --end MM:SS
```

### Conventions
- **Input**: exactly one `.avi` file in `captures/input/`. The script aborts if zero
  or more than one is present.
- **Output**: `captures/output/<capture_name>/cap_0000000000.png`, `cap_0000000001.png`, …
  The counter always starts at 0 regardless of `--start`.
- **Dependency**: `pip install opencv-python`
- Output frames are NES resolution (256×240) scaled up by the emulator capture.
  Each NES frame is ~16.67 ms at 60 fps; the AVI is captured at the same rate.

### Workflow for sprite research
1. Record gameplay with the emulator, save as `captures/input/<name>.avi`.
2. Run `extract_frames.py --start`/`--end` to isolate the relevant action.
3. Move the output folder from `captures/output/` to
   `captures/output/<descriptive_name>/` so it is easy to find later.
4. Load representative frames into the agent image tool to visually confirm
   which animation frames exist and in what order.

---
