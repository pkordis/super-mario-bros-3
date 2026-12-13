<!-- Sprite Extraction — Knowledge Base -->
## 2. CHR data — where sprites live

### Location
All CHR banks are PCX files in `~/Projects/smb3dasm/CHR/`:
`chr000.pcx` … `chr127.pcx`. Each PCX is **1 KB = 64 tiles** laid out in a
128×32 pixel grid (16 columns × 4 rows of 8×8 tiles).

### Reading a tile from a PCX
```python
from PIL import Image

def get_tile(img, local_index):
    col = local_index % 16
    row = local_index // 16
    x0, y0 = col * 8, row * 8
    return [[img.getpixel((x0 + x, y0 + y)) for x in range(8)]
            for y in range(8)]

img = Image.open('chr004.pcx')   # palette-mode image
pixels = get_tile(img, 9)        # 8×8 list-of-lists of palette indices 0-3
```

Palette indices: `0` = transparent, `1`/`2`/`3` = colour shades (white/grey/dark
in-game depending on the active palette). For extraction purposes colour is
irrelevant — only index `0` (transparent) vs non-zero (opaque) matters for
shape fidelity.

---
