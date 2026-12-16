<!-- Dev-Toolbox / Tool catalogue -->
### image/generate_coin_count_overlays.py

Draws 16x16 "(coin)xN" overlays from the original game's graphics, to compose coin brick tile stamps in the editor:
the popping coin sprite squashed to 8 rows on top, "xN" in the world map's level panel digits and the map font's
times sign underneath, white with a black outline. Assembles the ROM as `level/export_level.py` does. What each part
is made from: `kb/coin-brick.md`, "Editor overlays".

```
python image/generate_coin_count_overlays.py                  # coin_x1.png and coin_x10.png
python image/generate_coin_count_overlays.py --counts 1 5 10  # any counts that fit
```

| Option | Default | Notes |
|--------|---------|-------|
| `--counts` | `1 10` | Up to two digits fit with the outline |
| `--output` | `captures/output/coin_overlays/` | Also writes `coin_x<N>_on_brick.png`, the overlay on the brick's first frame |
| `--dasm` | `~/Projects/smb3dasm` | |
