<!-- Dev-Toolbox — Knowledge Base / Tool catalogue -->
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
