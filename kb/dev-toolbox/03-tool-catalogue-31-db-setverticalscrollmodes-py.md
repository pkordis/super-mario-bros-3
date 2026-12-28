<!-- Dev-Toolbox - Knowledge Base / Tool catalogue -->
### db/set_vertical_scroll_modes.py

Gives every stored level scene the vertical scroll mode of the original level part it is ported from, and drops the
retired `viewportTop` (and the short-lived `freeVerticalScroll`) fields, after backing the changed scenes up. Written
when `VerticalScrollMode` replaced the viewport top (`kb/camera.md`, "Vertical scroll modes"), and run once on
2026-12-28.

```
pip install pymongo
python db/set_vertical_scroll_modes.py                    # lists what it would change
python db/set_vertical_scroll_modes.py --apply            # backs up, then changes
python db/set_vertical_scroll_modes.py --restore <backup.json>
```

- The modes come from the `MODES` table, scene title to mode, read off each original level's header
  (`LEVEL3_VSCROLL_*`). A scene not in the table is listed and left alone; it opens `FREE`. A newly ported scene
  gets its mode in the Save Scene window instead.
- The connection and backup folder are the same as for `db/clear_npc_enemy_tiles.py`. The backup is
  `levelScenes-vscroll-<time>.json`.
- Nitrite is not covered, as for the other `db/` tools.
