<!-- Dev-Toolbox / Tool catalogue -->
### level/export_cable_cog.py

Writes the four animation frames of the cable cog (16 x 16, `frame_0.png` to `frame_3.png`) from the game's own data
(SMB3-137): tile $D0 of 1-6's tileset, drawn with `level/export_level.py`'s renderer once per CHR bank of the
background animation cycle ($60, $62, $64, $66), palette index 0 transparent.

```
python level/export_cable_cog.py --output ../src/main/resources/sprites/object/cable/cog/0
```

| Option | Default | Notes |
|--------|---------|-------|
| `--output` | `captures/output/cable_cog` | |
| `--dasm` | `~/Projects/smb3dasm` | |
