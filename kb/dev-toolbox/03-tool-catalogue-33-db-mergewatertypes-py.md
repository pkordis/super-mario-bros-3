<!-- Dev-Toolbox / Tool catalogue -->
### db/merge_water_types.py

Retypes the stored tiles typed `WATER_SURFACE` or `WATER_BODY` to `WATER`, and moves their cells in every stored level
scene from the `STATIC_ENVIRONMENT` layer to the same cell of `DECORATIONS_LAND` (SMB3-133). It stops, writing
nothing, if one of those Land Decorations cells already holds a tile. Run once per database.

```
python db/merge_water_types.py                                  # lists the changes
python db/merge_water_types.py --apply                          # backs up the scenes and tiles, then writes
python db/merge_water_types.py --restore SCENES_FILE TILES_FILE  # puts both backups back
```

Backups go to `~/smb3-db-backups` (`--backup-dir` to change). See `kb/water.md`, "What is water".
