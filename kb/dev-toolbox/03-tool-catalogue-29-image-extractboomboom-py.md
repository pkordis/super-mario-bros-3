<!-- Dev-Toolbox / Tool catalogue -->
### image/extract_boom_boom.py

Extracts Boom Boom's 22 frames (32 x 32), his squashed frame in the four sprite palettes, the ? ball and the explosion
star from the CHR banks, in the plain and the fortress sprite palettes, into
`src/main/resources/sprites/enemy/boomboom/normal/0/` (color variant 0) and `normal/1/` (color variant 1). No options; it
reuses `extract_chr_sprite.py`'s readers. The layout is in `kb/boom-boom.md`, "The sprites".

```
python image/extract_boom_boom.py
```
