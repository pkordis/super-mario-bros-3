<!-- Strategy: dynamic / self-driven entities (items, enemies, projectiles) -->
## Enemy placements on the grid (SMB3-84, back on the grid 2026-12)

An enemy starts on the cell the author placed it on, in the editor and in the game, on every respawn too. The editor
side is `kb/editor.md`, section 9. SMB3-84 first made placements pixel-precise; that was reverted (see "Why the grid"
below), and the list-of-placements storage it brought stayed.

### What is stored

The NPC layer holds a list of `EnemyPlacement`s (`model/game/enemy`): the stamp id, and the top-left level pixel
(`x`, `y`) of the cell the stamp's rendering starter part is on. Both are multiples of 16: the record's constructor
moves a pixel inside a cell to the cell's top-left. Its cell is `rendererCell()`. Enemies are not `ENEMY_PART` tiles
in the layer, so nothing resolves an enemy from tile ids.

### Spawning

`EnemySpawner.spawn` reads `getNonPlayableCharactersLayer().getEnemyPlacements()`. Each placement whose stamp is
found and well formed becomes a `PlacedEnemy` (the spawner's own record: type, anchor cell, data); one without a
usable stamp is skipped with a warning. `spawnFrom` builds the enemy on its anchor cell (its `init` puts it on
`PixelPosition.ofTile(anchor)`) and the enemy applies its own offset from the cell, as the original's object init
routines do: the pipe offset of the piranha family, and 8 px right for a Podoboo leaping from the lava
(`kb/fortress.md`, "The Podoboo"). A respawn goes through `spawnFrom` again, so it starts on the same cell. The anchor
(`getOffset()`) is the cell: spawning by column and the score popups use it.

Enemies are not baked into the NPC layer texture, and `EnemyLevelObject` does not extend `BakedLayerPainter`.

There is no landing step: an enemy placed in the air falls, as in the original, where a walker placed above a slope
falls onto the surface under its centre.

### Why the grid

- dasm stores objects on the 16 px grid only. `Level_ObjectsSpawnByScroll` (prg005:5118-5144) sets X = column x 16
  and Y = row x 16 from the level's object list. `dev-toolbox/level/export_level.py` reads the same lists and draws
  every object start on its cell.
- Any sub-cell start comes from the object's own init routine (e.g. `ObjInit_Podoboo`, prg005:442, X + 8), so it
  belongs to the enemy's code, not to the placement.

### The World 1-2 investigation (SMB3-84), and why it misled

SMB3-84 first shifted a walker by a fixed half tile on and next to ramps, then made placement pixel-precise after
comparing World 1-2 with a 1x map of the level (`1-2.png`):

- In the map, the flat-ground Goombas and both red Para-Goombas sit exactly on their dasm cells, but four slope
  Goombas sit 9 to 17 px down or up the slope, each exactly on the surface under its centre.
- The map is a capture taken during play: those Goombas had already walked from their cells. Goombas and Para-Goombas
  (probe group 1, `OTDO_G1R1`, prg000:177: feet probe at X + 8, Y + 16) fall and land on the surface under their
  centre (`Object_HitGround`, slope height from `Slope_LUT`): 8 px into a steep ramp, 3, 4, 11 or 12 px into the gentle
  halves. X never changes. So the cells were right all along.

The 1-2 placements in dasm (`PRG/objects/1-2.asm`): Goomba (32, 24), (83, 23) inside the hill under a ramp,
(85, 16) in the air, (107, 22), (108, 23), (126, 24); Para-Goomba (57, 21), (97, 20).

### Migrating the stored placements (2026-12)

`dev-toolbox/db/snap_enemy_placements.py` backs up and moves every off-grid placement of the level scenes and world
maps to the top-left of the cell holding it. Run on 2026-12-27, it found:

- W01-L01-S01: a red Koopa Troopa at (576, 369), 1 px low, to (576, 368), its dasm cell.
- W01-F01-S01: seven Podoboos 8 px right of their cells (the init shift had been baked into the placement), to their
  dasm cells.
- W01-L02-S01: the two Goombas placed where the capture showed them, (1719, 368) and (1695, 344). Rounding down would
  have put them a cell or two off, so `move_enemy_placement.py` first put them on their dasm cells, (108, 23) at
  (1728, 368) and (107, 22) at (1712, 352).

The backups are in `~/smb3-db-backups` (`levelScenes-20261227-2326*.json`).