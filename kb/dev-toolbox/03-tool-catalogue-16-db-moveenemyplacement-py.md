<!-- Dev-Toolbox — Knowledge Base / Tool catalogue -->
### db/move_enemy_placement.py

Moves one enemy placement of a stored level scene from one pixel to another, after writing the whole scene to a
backup. Used in SMB3-95 to put the first red Para-Goomba of World 1-2 back on its cell, and in 2026-12 to put two
World 1-2 Goombas on their cells before `db/snap_enemy_placements.py` ran.

```
pip install pymongo
python db/move_enemy_placement.py --title W01-L02-S01 --from 914 337 --to 912 336           # shows the move
python db/move_enemy_placement.py --title W01-L02-S01 --from 914 337 --to 912 336 --apply   # backs up, moves
python db/move_enemy_placement.py --restore <backup.json>                                   # puts the scene back
```

- The connection, the backup folder and the backup format are the same as for `db/clear_npc_enemy_tiles.py`.
- It refuses unless exactly one placement sits on the `--from` pixel, and the update only applies if that placement
  is still there.
- Nitrite is not covered, as for the other `db/` tools.
