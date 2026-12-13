<!-- Strategy: dynamic / self-driven entities (items, enemies, projectiles) / Para-Goomba — `OBJ_PARAGOOMBA = $73` (SMB3-4, 2026-10) -->
### Terrain solidity is two-tiered, and that is not a player concession

Every active object probes the terrain through `StaticEnvironmentCollisionGrid`, and there are **two**
queries, not one:

| query | ROM tier | includes a jump-through panel? | used for |
|---|---|---|---|
| `isGroundSolidTile` | `Tile_AttrTable[0..3]` — "solid at the ground" | **yes** | the falling/feet probe |
| `isWallOrCeilingSolidTile` | `Tile_AttrTable[4..7]` — "solid at the head and walls" | **no** | the rising/head and side probes |

Those two halves of the per-tileset table are described in `smb3.asm:2763`, and the shared object tile
detection (dasm prg000 @ PRG000_C559, which builds `Objects_DetStat`) uses exactly that split: the wall
test and the ceiling test both `CMP Tile_AttrTable+4,Y`, while the floor test — taken when
`YVel >= 0` — uses `CMP Tile_AttrTable,Y`. The player's own routine does the same (`prg008.asm:1483`:
"Wall/ceiling-solid tile quadrant limits begin at `Tile_AttrTable+4`").

So a `PANEL_WALKABLE_TOP` (or a `LAKITU_CLOUD`, same `ONE_WAY_PLATFORM` category) stops a *falling*
Goomba and is thin air to a hopping Para-Goomba's head and to anything walking into its side. Using one
flat "is it solid" query for all three probes is how Para-Goombas ended up bouncing their heads on panel
tops the player walks straight through. There is no third tier and no per-object exception: if an object
needs terrain, it picks the tier by the direction it is moving.

Covered by `ParaGoombaHopTest` (`aPanelTopIsNotACeiling`, `aPanelTopIsNotAWall`, `aPanelTopIsStillAFloor`).
