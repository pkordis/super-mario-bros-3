<!-- World map runtime -->
## 9. Hammer Bros. on the map

SMB3-109. The Hammer Bro., Boomerang Bro., Fire Bro. and Sledge Bro. NPCs (`EnemyType.isMapBrother`) patrol the map.
Their bounds are not data: they are the same rules on every map, built into `WorldMapPatrol` and
`WorldMapRun.brotherLandingOn`, so the editor has nothing to set. A brother is a 1 x 1 NPC placed on Active Map Objects
as before; a Level anchored on his cell (`LevelAnchor.NPC`) becomes his and follows him.

Ported from dasm `prg011.asm`: `Map_Object_Do_All`, `Map_Object_March`, `Map_Object_March_NonNormal`,
`Map_MarchValidateTravel`, `Map_Object_March_PickTravel`, `Map_Object_Forbid_LandingTiles`, `Map_MarchXtraForbidTiles`,
`MapObjects_UpdateDrawEnter`, `MapObj_DrawAndEnter` (frames, mirroring, entry), `MapObject_Pat1/2`, `MapObject_Attr1/2`;
`prg010.asm`: `MO_HammerBroMarch` (the snap to the grid), `MO_Wait8Proceed`, `Map_Object_Valid_Left .. _Up`, the
`Map_Operation` table; `prg011.asm` `Map_NoLoseTurnTiles` and `MO_DoLevelClear` (which Levels keep the turn).

### The sway

While the player walks, every brother walks back and forth about his cell. One counter, shared by all, moves on every
4 ticks through 32 positions; position `p` puts the brother `p - 8` pixels right of his cell for `p` 0 to 15, then
`24 - p` for 16 to 31, so he goes from 8 left to 8 right and back in 128 ticks. He faces the way he walks. Every other
brother (in placement order, the 2nd, 4th, ...) is the mirror: half a cycle on, walking the other way. Only `x` moves.

### The march

After a turn the player loses, the brothers march in the march stage of the sequence after the level (section 14):
`WorldMapReturn` calls `WorldMapPatrol.marchAfterTheTurn` on that stage's first tick. A turn is lost on every death,
and on every clear except of a Toad House, a spade panel or a pipe tile, or of an N-Spade or White Toad House NPC's
Level.

- **A leg is two cells**, 1 pixel a tick, 32 ticks. The cell crossed must be walkable as for the player (a path or a
  bridge, no lock); the cell landed on must not be avoided.
- **Picking the way**: three random picks among the three ways other than back (back is the reverse of the way he
  last went: the way he swayed at the start, then the way of the last leg), then back, then he stays. A brother on the
  player's cell does not march.
- **Landing** (`BrotherLanding`): `FORBIDDEN` for the Start tile, pipes, spade panels, a Level cleared in this run and
  off the map; `MARCH_OVER` for the other level tiles (Levels not cleared, fortresses, castles, Toad Houses): he takes
  another leg from there, not back; `STOP` anywhere else. With no leg to take he stays on the level tile.
- **On the player**: a brother landing on the player's cell stops there; the fight follows once the march is over.
- **On another**: landing on a brother who stands still sends both on another leg; landing on an NPC that never moves
  sends him on another.
- **The end**: when no brother marches, all stand exactly on their cells and the sway will restart at position 8
  (offset 0, so there is no jump). The 8-tick wait after it belongs to the sequence after the level (section 14),
  which also runs it when the turn is kept. The player can neither walk nor enter until then.
- **Sound**: `HAMMER_BRO_MOVEMENT` on every 16th tick of the patrol's counter while they march.

The original starts the march from the swayed position, so with the brother left of his cell it checks the tiles of the
cell to the left. This project checks from the cell.

### Meeting a brother

The player meets a brother when the walk's pixel position is exactly his cell's, which also happens halfway through a
step crossing his cell, and not while the brothers march (`WorldMapPatrol.findMetBy`,
`WorldMapRun.findBrotherLevelMet`; the player does not look while the map holds them). With a Level that has a scene,
`WorldMapPlayer` asks to enter it at once (once per
meeting, so a missing scene does not ask every tick), and entering stops the walk where it is (`WorldMapRun.enter`).

- **Beaten** (the Level cleared): the brother leaves the map for the rest of the run. The player stays on his cell.
- **Lost** (the player died): the player goes back to the cell the last step set off from
  (`WorldMapWalk.returnToStepStart`), so he is not met again at once. The brothers then march. Other Levels still bring
  the player back on their cell.
- A brother without a Level is never fought; the player walks through him.

### Variants (SMB3-142)

A Hammer Bro variant (`kb/world-map-editor.md`, section 19) is an NPC the running map never shows. `WorldMapRun`
keeps it out of the still NPCs (`brotherVariants`), so it is not drawn, its Level is never found by A
(`findLevelAt` needs the Level's NPC among the still ones) and does not stop the player, and the patrol does not count
it among the NPCs that never move: a brother landing on its cell stops there.

When the player meets a brother, `WorldMapRun.battleOf(level)` gives the Level the fight runs: the variant on the
brother's current cell whose `brotherLevelIds` has the brother's Level, or else the brother's own.
`WorldMapTesterSession.onLevelEntryRequested` runs that Level's scene with its time, but enters the brother's Level
(`WorldMapRun.enter`), so beating or losing the fight is the brother's, as without a variant. The scene's own end is
in `kb/hammer-bro-battle.md`. Tests: `WorldMapRunTest` (`aVariantRunsItsBattleForItsBrothers`, `aVariantIsNeverSeen`).

### Drawing

`WorldMapBrotherSprites`, built by `WorldMapScene`, ticked by `GameEngine`: one 16 x 16 quad per brother still on the
map, at the brother's pixel, half a layer step above Active Map Objects. Two frames,
`sprites/map/brother/frame_0..1.png` (`kb/sprites_extraction.md`, section 11), the same for the four kinds; the frame
changes every 8 ticks, every 4 while that brother marches. The frames face left; facing right the quad is mirrored by a
negative `x` scale (face culling off). A brother faces right only swaying or marching right.

### Not built

The music box (brothers asleep), the other moving NPCs (the airship's flight after a death, the Coin Ship, the canoe),
the brothers' item reward, and 2P turns.

### Tests

`WorldMapPatrolTest`: the sway (start, a pixel per 4 ticks, the turn halfway, the full cycle, the mirrored brother), a
leg's 32 ticks, the 8-tick wait, the way back as last resort, no way to go, an avoided landing, marching over a level
tile, a brother on or marching onto the player, landing on an NPC or on another brother, the sound, the frames, meeting
and a beaten brother. `WorldMapRunTest` covers the landing rules on real tiles and the round trip with a brother.
