<!-- Game editor — Knowledge Base -->
## 6. Spawn point and rendering starter

Since SMB3-75 both are virtual objects, like the level completion card and the portals, and there are no
virtual tiles any more: `TileType` keeps only `NULL` (the empty cell) in the `VIRTUAL` category, and the VIRTUAL
palette group, Tiles > Configure Virtual Tiles... and its window are gone.

| `VirtualObjectType` | Colour | Rows x columns | Drawn as |
|---|---|---|---|
| `MARIO_SPAWN_POINT` | `Color.GREEN` | 2 x 1 | the standing player (`SpawnPointSprite`) under a 4 px border |
| `TOAD_SPAWN_POINT` (SMB3-121) | `Color.PINK` | 2 x 1 | Toad (`SpawnPointSprite`) under a 4 px border |
| `RENDERING_STARTER` | `Color.BLUE` | 1 x 1 | a 4 px border |
| `VIEWPORT_TOP` | `Color.CYAN` | 1 x 1 | a 4 px border, and a line across the scene on its top edge (`kb/camera.md`, "Viewport top") |

- **One per scene, NPC layer only.** Like the card: a click on the NPC layer places it, placing it again moves it,
  a right-click on one of its cells removes it, and both are hidden with the NPC layer. Another active layer places
  and removes nothing. The palette buttons show the footprint; a spawn point's button also shows its figure, as on
  the grid (`VirtualObjectButton.toThumbnail`).
- **Mario's and Toad's** (SMB3-121): the spawn point was renamed Mario Spawn Point (`MARIO_SPAWN_POINT`). Toad's is
  placed, moved, removed, cut by Set Size and dropped on load exactly as Mario's, and stored as
  `LevelScene.toadSpawnPoint` (`LevelSceneRecord`, the converter, the normalizer, `LevelSceneEditorTabFactory`).
  Right-click order: Mario's before Toad's. In the game it places Toad (`kb/toad-house.md`, section 5).
- **The spawn point's cells.** The scene stores the spawn point as one cell, the player's upper cell:
  `LevelScenePlayerCapabilities.initializePosition` puts the player's Y at that cell's top edge, and the feet are
  32 px lower. So the box covers the stored cell and the one below it, which is where the player appears at the
  start. A click places the box's lower cell, as for every virtual object, so the stored cell is the clicked row
  minus one, and a click on the top row places nothing. Example: in a 27-row scene with ground on row 25, the
  author clicks row 24 and the scene stores row 23; the player starts on rows 23 and 24, feet on the ground.
- **Bottom-row spawn points are dropped on load.** A stored spawn point on the bottom row has no cell below it.
  `LevelSceneEditorTabFactory.fromScene` drops it (`LevelSceneEditorTab.spawnPointFits`), so Test Level Scene asks
  for a new one, and the next save persists the removal. The game itself still reads whatever is stored.
- **The sprite.** `SpawnPointSprite` reads `sprites/player/mario/level/normal/still.png` (24 x 32 px, the figure
  14 x 27 px on the left), trims it to its opaque pixels, mirrors it, and draws it at `TILE_SCALE`, centred and
  standing on the box's bottom edge. The border is drawn over it. For Toad's it reads
  `sprites/npc/toad/standing.png`, trimmed, not mirrored.
- **Right-click order** on a cell holding several: the card, the rendering starter, the spawn point, then a portal
  (never a warp note block's own portal, which goes with its block; `kb/portals.md`), the order they are drawn top
  down.
- **Stored tile records.** The old virtual tiles were stored in the tile repository (ids 1 and 2, type by name),
  and a record whose type no longer exists cannot be read. `dev-toolbox/db/delete_virtual_tile_records.py`
  deletes them from Mongo; run it once before starting the editor on this code (see `kb/dev-toolbox.md`).
