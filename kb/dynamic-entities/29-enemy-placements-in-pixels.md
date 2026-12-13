<!-- Strategy: dynamic / self-driven entities (items, enemies, projectiles) -->
## Enemy placements in pixels (SMB3-84, 2026-11)

An enemy starts exactly where the author placed it, to the level pixel, in the editor and in the game, on every
respawn too. The editor side is `kb/editor.md`, section 9.

### What is stored

The NPC layer holds a list of `EnemyPlacement`s (`model/game/enemy`): the stamp id, and the level pixel (`x`, `y`)
where the top-left of the stamp's rendering starter part is. Its cell is `rendererCell()` (the pixel divided by 16,
rounding down) and `offsetInCell()` is the 0-15 pixel offset inside it. Enemies are no longer `ENEMY_PART` tiles in
the layer, so nothing resolves an enemy from tile ids any more.

### Spawning

`EnemySpawner.spawn` reads `getNonPlayableCharactersLayer().getEnemyPlacements()`. Each placement whose stamp is
found and well formed becomes a `PlacedEnemy` (the spawner's own record: type, anchor cell, data, offset in cell);
one without a usable stamp is skipped with a warning. `spawnFrom` builds the enemy on its anchor cell as before (its
`init` puts it on `PixelPosition.ofTile(anchor)`, plus the pipe offset for the piranha family), then calls
`EnemyLevelObject.shiftPosition(offsetInCell)`. A respawn goes through `spawnFrom` again, so it starts on the same
pixel. The anchor (`getOffset()`) stays the cell: spawning by column and the score popups use it.

Enemies are no longer baked into the NPC layer texture, so `erasePlacementFromBakedTexture` and its footprint lookup
are gone, and `EnemyLevelObject` no longer extends `BakedLayerPainter`.

There is no snapping or landing step: an enemy placed in the air falls, one placed inside the ground is in the
ground. The author tunes the start in the editor and a test run.

### Why pixels: the World 1-2 investigation

SMB3-84 first shifted a walker by a fixed half tile on and next to ramps. Comparing World 1-2 with a 1x map of the
level (`1-2.png`, a capture taken during play) showed why that could not match:

- dasm stores objects on the 16 px grid only. `Level_ObjectsSpawnByScroll` (prg005:5118-5144) sets X = column x 16
  and Y = row x 16 from the level's object list; `ObjInit_GroundTroop` (prg004:3753) only faces the player.
- Goombas and Para-Goombas (probe group 1, `OTDO_G1R1`, prg000:177: feet probe at X + 8, Y + 16) then fall and land on
  the surface under their centre (`Object_HitGround`, slope height from `Slope_LUT`): 8 px into a steep ramp, 3, 4,
  11 or 12 px into the gentle halves. X never changes.
- In the map, the flat-ground Goombas and both red Para-Goombas sit exactly on their dasm cells, but the four slope
  Goombas have already walked 9 to 17 px down or up the slope. Each of the six is exactly on the surface under its
  centre. Their sprites start at (1317, 354), (1345, 294), (1695, 343) and (1719, 367).
- Fixed 8 px steps reach neither those positions nor the gentle-slope depths. A free pixel position reaches all of
  them, so placement became pixel-precise and the half-tile rule was dropped.

The 1-2 placements in dasm (`PRG/objects/1-2.asm`): Goomba (32, 24), (83, 23) inside the hill under a ramp,
(85, 16) in the air, (107, 22), (108, 23), (126, 24); Para-Goomba (57, 21), (97, 20).

A Para-Goomba should go on its cell exactly (Ctrl in the editor), where dasm puts it. SMB3-95 found the first one 2 px
right and 1 px low and moved it (`kb/bug-fixes/the-para-goomba-walked-away-from-the-pipe.md`).
