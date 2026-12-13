<!-- Dev-Toolbox — Knowledge Base / Tool catalogue -->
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
