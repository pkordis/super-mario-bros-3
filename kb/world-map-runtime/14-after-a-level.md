<!-- World map runtime -->
## 14. After a level (SMB3-112)

Back on the map after a level, the map runs a sequence before it lets the player go (`WorldMapReturn`, made by
`WorldMapRun.returnFromLevel`, ticked by `WorldMapRun.tick` after the intro and before the patrol). It ticks only once
the fade-in is over, like the rest of the map's sequence.

### The original

`Map_Operation` (prg010, the `Map_DoOperation` jump table) is set to 6 on a clear (also a Toad House or a bonus game)
and to 2 on a death by the return code in prg030 (`PRG030_90C4`, `PRG030_9128`), which also stops the music
(`MUS1_STOPMUSIC`). From 6 it runs, one operation after another:

| Op | Routine | Length |
|---|---|---|
| 6 | `MO_Wait14Ticks` | 14 ticks (`Map_Intro_Tick` = 14, on to the next at 0) |
| 7 | `MO_DoLevelClear` (prg011) | The flip (section 12), the poof or the rubble; 1 tick when nothing plays |
| 8 | `MO_DoFortressFX` | A lock or bridge effect after a fortress; 1 tick when there is none |
| 9 | `MO_CheckForBonus` (prg011) | The White Toad House and Coin Ship checks; 1 tick |
| A | `MO_Wait14Ticks` | 14 ticks |
| B | `MO_HammerBroMarch` | The march; straight to C when `Map_NoLoseTurn` is set |
| C | `MO_Wait8Proceed` | 8 ticks, then the pads are cleared, `Map_MoveRepeat = $FF`, on to D |
| D | `MO_NormalMoveEnter` | Normal play |

A death goes from 2 (the skid back) to B (`MO_SkidToPrev` and its kin set `Map_Operation = $0B`), then C and D.

- **The badge.** `Map_DoPlayer_As_Marker` (prg010, after `PRG010_D088`) draws the player, for operations 6 to C (and
  $F), as a single 8x16 sprite of pattern `Map_Marker_MorL` (`$63` Mario, `$4F` Luigi, sprite palette 3) in the lower
  right player sprite (`Sprite_RAM+$90`: the player's Y, the player's X + 8), the three others hidden. So after a death
  the badge shows too, during the march and the wait (B and C).
- **Draw order.** The flip's sprites are at `Sprite_RAM+$60/$64`, before the badge, so the card covers it.
- **The music.** `Map_DoMap` queues the world's song (`World_BGM_Arrival`, or the Sky or music box song) only in
  operation D, when no song plays.
- **The brothers.** `MapObjects_UpdateDrawEnter` draws and animates the map objects from operation 1 on
  (`MapObj_DrawAndEnter`: frame on `Counter_1 & 8`, `& 4` marching). `Map_Object_March` sways only in D,
  `Map_Object_March_NonNormal` marches only in B, `Map_March_Count` counts only in D, and the display positions are
  copied from the grid when the map comes back (`PRG010_C481`): until B the brothers stand on their cells and animate.

### The stages (`WorldMapReturnStage`)

| Ticks after a clear | Stage | What happens |
|---|---|---|
| 1-14 | `WAIT_BEFORE_THE_CLEAR_EFFECT` | The badge over the cleared tile. |
| 15-27 | `CLEAR_EFFECT` | The flip (section 12); `INVENTORY_FLIP` on tick 15, the cleared panel on tick 27. A poof or rubble (section 15) takes ticks 15-39. 1 tick when nothing plays. |
| 28 | `LOCKS` | A fortress opening its lock: 57 ticks (section 16); otherwise 1 tick. |
| 29 | `BONUSES` | Nothing built: 1 tick. |
| 30-43 | `WAIT_BEFORE_THE_MARCH` | 14 ticks. |
| 44- | `MARCH` | `marchAfterTheTurn` on its first tick when the turn is lost; lasts until the last brother lands (a leg is 32 ticks), 1 tick when nobody marches. |
| next 8 | `LAST_WAIT` | 8 ticks, march or not. |
| then | `OVER` | The patrol runs again (the sway), the player walks. |

With no march that is 52 ticks after a numbered panel, 64 after a poof or rubble, and 40 after any other cleared Level.
A death starts at `SKID_BACK` (32 ticks, below), then the march and the 8 ticks. `WorldMapRun.holdsThePlayer` is true
until `OVER`. The stages name their successor in `WorldMapReturnStage.next()`: a clear runs from
`WAIT_BEFORE_THE_CLEAR_EFFECT`, a death from `SKID_BACK`, and both go on from `MARCH`.

- **The brothers.** `returnFromLevel` puts every brother on his cell (`WorldMapPatrol.standOnTheCells`). Outside the
  march every stage calls `WorldMapPatrol.animateInPlace`: the patrol's tick count goes on, so the frames change every
  8 ticks, and nobody sways.
- **The badge** (`WorldMapRun.showsTheBadge`, `findBadge`, `WorldMapReturn.showsTheBadge`): from the return to `OVER`,
  fade-in included (the original draws no sprite during its fade-in; showing the badge then keeps the player's place
  marked), but never during the skid back. After a clear that is the whole sequence; after a death it is the march
  and the last wait, as the original's operations B and C. `findBadge` answers for the whole sequence, skid included:
  `WorldMapPlayer` makes the badge once, when the map is built, and that is before the skid starts.
  `WorldMapBadge` names `sprites/map/badge/<initial>.png`, the clearer's initial, or the map player's after a death or
  when the clearer is not known. `WorldMapPlayer` draws it as an 8 x 16 quad on the right half of the cell, at the
  player's z, hides the player's sprite meanwhile, and hides the badge while the flip shows a card frame (the opaque
  card covers it in the original; `WorldMapClearEffect.coversTheBadge`), so it shows again over the cleared panel.
  A puff is drawn over it instead (section 15).
- **The music** (`WorldMapRun.holdsTheMusic`): after a clear or a death `buildWorldMap` stops the music instead of
  playing the map's, and `WorldMapContext.tick` plays it on the first tick the sequence is over (the original's
  operation D, after the skid, the march and the 8 ticks).

### The skid back after a death (SMB3-125)

**The original** (`MO_SkidToPrev`, prg011, `PRG011_A79D`-`PRG011_A8C8`):

- **Where to.** Always `Map_Previous_Y/XHi/X` (`$797E/$7980/$7982`). It is the start square at world start
  (`PRG011_A23E`), and becomes `Map_Entered` (where the player entered the level) on coming back **alive** from a
  level that is not a Toad House (tileset 7) or a bonus game (tileset 15 or more) (`PRG030_90C4`). Walking never
  changes it. So the player skids back to the last cleared level, fortress or pipe end, or to the start, wherever it
  is; Toad Houses and spade games are never where they skid to.
- **The line.** The X and Y distances are each divided by 32 into fixed-point steps (`Map_Skid_DeltaX/Y`,
  `Map_Skid_DeltaFracX/Y`), `Map_Skid_Counter = $20`, and both axes move together for 32 frames whatever the
  distance, landing exactly on the target. No path or tile data is used. A target on another map screen first skids
  horizontally at 2 px a frame to the screen's edge (ops 3-5); this project's maps show whole, so it is not built.
- **The sound.** `SND_LEVELSKID` is queued on every frame of the skid. `SndLev2_Skid` (prg028) plays it for 6 frames
  (`SFX_Counter4 = 6`, a triangle pitch per frame from `SndLev2_SkidTFreq`) and ignores the queue meanwhile; the
  frame it ends silences the triangle, and the next frame's request starts it again. So the bursts follow each other
  with no audible gap, about 5 over the 32 frames.
- **The look.** The player's normal small map sprite, its two frames switching every 8 frames. The map objects keep
  animating on their cells.
- **After it.** `Map_Entered` takes the new position, and op `$0B` (the march, with the badge) follows.
- Dying on an airship or the Coin Ship has its own handling there (the airship flies off, the Coin Ship turns back
  into a Hammer Bro). Neither exists here yet.

**The port:**

- `WorldMapRun.lastSafePosition` starts as the start tile's pixel position. `returnFromLevel(true, ...)` sets it to
  where the player stands, unless the Level is a Toad House or a bonus (`MAP_TOAD_HOUSE`, `MAP_SPADE_PANEL`, or a
  `WHITE_TOAD_HOUSE` / `N_SPADE` NPC). That includes a brother beaten where the player met him.
- `returnFromLevel(false, ...)` makes a `WorldMapSkid` from the player's position to `lastSafePosition`. Each tick
  of the `SKID_BACK` stage sets the walk's pixel position to `start + distance * tick / 32` on each axis (rounded
  towards the start, as the original's fractions), so the 32nd tick lands on the target.
- The sound is `SKID` (one burst of about 106 ms, 6.3 frames) looped (`SoundPlayer.loop`) by `WorldMapSkidSound` from
  the skid's first tick to its last (`WorldMapRun.isSkidding`, ticked by `WorldMapContext`). Asking for it on every
  tick, as the original does, left gaps: the end of a burst is only seen once the audio thread reports the source
  stopped, and the next start has its own latency, so the bursts came audibly apart.
- The player stands where the skid ends, which is the player's cell for the rest of the run. This replaces the old
  step back from a brother who won.
- Tests: `WorldMapSkidTest`, `WorldMapSkidSoundTest`, `WorldMapReturnTest` (the stages after a death, the badge),
  `WorldMapReturnStageTest`, `WorldMapRunTest` (back to the start, to the last cleared Level, never to a Toad House,
  the held music).

### Not built

Bridge effects, the bonuses, the skid to another map screen, 2P turns and the other player's marker. The
badge's position (the right half of the cell) comes from the code; check it against a capture.
