<!-- Dev-Toolbox — Knowledge Base / Tool catalogue -->
### db/merge_linked_tiles.py

Merges every tile linked to another tile's object into that tile, in the stored `levelScenes` and `worldMaps`: each
cell holding the linked tile, in any layer, gets the object's tile id (a link through several tiles goes to the
last). The editor does this itself when a link is made since SMB3-108 (`kb/editor.md`, "Linking merges the tile"); the
script is for the links made before. The tiles are not changed.

```
pip install pymongo
python db/merge_linked_tiles.py              # lists the merges and the cells it would change
python db/merge_linked_tiles.py --apply      # backs up the changed documents, then merges
python db/merge_linked_tiles.py --restore <backup.json>   # the file name says levelScenes or worldMaps
```

- The connection comes from the same properties files as the other `db/` tools. Backups go to `~/smb3-db-backups`
  (`<collection>-merge-<timestamp>.json`). Nitrite is not covered.
- Run once on 2026-12-06: tile 1132 into 1095 (no cell), tile 1170 into 1223 (47 cells of one world map).
