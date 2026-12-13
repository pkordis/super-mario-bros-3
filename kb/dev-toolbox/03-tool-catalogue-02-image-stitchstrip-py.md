<!-- Dev-Toolbox — Knowledge Base / Tool catalogue -->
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
