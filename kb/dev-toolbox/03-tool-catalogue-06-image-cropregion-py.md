<!-- Dev-Toolbox — Knowledge Base / Tool catalogue -->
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
