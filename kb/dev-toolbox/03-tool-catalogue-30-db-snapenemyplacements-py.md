<!-- Dev-Toolbox - Knowledge Base / Tool catalogue -->
### db/snap_enemy_placements.py

Moves every enemy placement that sits inside a cell onto that cell's top-left pixel (x and y rounded down to a
multiple of 16), in every layer of every stored level scene and world map, after backing the changed documents up.
Written when enemy placement went back on the grid (`kb/dynamic-entities.md`, "Enemy placements on the grid"), and
run once on 2026-12-27.

```
pip install pymongo
python db/snap_enemy_placements.py                        # lists what it would move
python db/snap_enemy_placements.py --apply                # backs up, then moves
python db/snap_enemy_placements.py --restore <backup.json>
```

- The connection and backup folder are the same as for `db/clear_npc_enemy_tiles.py`. The backup is one file per
  collection, `<collection>-snap-<time>.json`, and `--restore` puts it back into the collection its name gives.
- Rounding down is right for a placement nudged a little inside its cell. One placed where an enemy had walked to
  needs `db/move_enemy_placement.py` to its real cell first.
- Nitrite is not covered, as for the other `db/` tools.