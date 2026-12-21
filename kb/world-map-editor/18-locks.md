<!-- World map editor -->
## 18. Locks (SMB3-131)

A lock (gate) is placed as a world map NPC of type `LOCK` ("Lock / Gate"): made with Map > NPCs > Create from
Image... from the lock's tile picture, and placed on Active Map Objects as any NPC (section 12). The `MAP_LOCK_GATE`
tile type stays for maps that use it; it blocks for good.

- **The window.** A double click on a lock NPC with Active Map Objects active opens `ui.editor.map.level.LockWindow`
  ("Lock / Gate") instead of the Level window (`WorldMapEditorTab.openLevelAt`, `findLockAt`). It shows the lock's cell
  and a dropdown: **None**, then the map's fortresses, by title, with their cell. The fortresses are the stored
  Levels of the map whose type is `FORTRESS` (`LevelService.findByWorldMapIdAndType`, by the tab's map id), matched to
  the tab's Levels by id, less those that already open another lock in the tab (`findFortressesFreeFor`). A fortress
  added since the last save is not offered until Save Map stores it. **Save** makes the chosen fortress the only one
  opening this lock (`openLockWith`); None leaves the lock with none.
- **Where it is kept.** On the fortress Level, `Level.lockCell` (`LevelRecord.lockCell`). The window changes the
  tab's Levels only; Save Map stores them
  (`LevelService.replaceAll`), as for Levels moved with their NPCs. The Level window keeps the field when it saves.
- **Moves and removal** (`moveLock`): a lock nudged with the arrow keys takes its fortress along; Set Size shifts the
  cell and drops it when the lock is cut; removing the lock NPC clears it.
- Tests: `WorldMapEditorTabLockTest`, `LevelConverterTest`. The runtime is in `kb/world-map-runtime.md`, section 16.
