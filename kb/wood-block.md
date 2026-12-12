# Wood block (SMB3-114)

The bouncing wood block: `BlockType.WOOD_BLOCK_NO_REWARD` and `WOOD_BLOCK_WITH_REWARD` (dasm `TILEA_WOODBLOCKBOUNCE`
$72, and the item blocks `TILEA_WOODBLOCKFLOWER` / `LEAF` / `STAR`, $73-$75). The player running or jumping into its
side bumps it away from them and is pushed back; a tail or a kicked shell bumps it up. Its top and bottom are plain
solid. The plain wood block that never bounces (`TILEA_WOODBLOCK`, $79) is an ordinary solid tile and has no type.

Values are px/tick; positive DY is down. The timeline is the one every bouncing block shares, `kb/note-block.md` §2.

---

## 1. Behaviour

### Run into from the side

- **Detection.** `StaticEnvironmentCollisionGrid.handleCollision`, in the wall branch (so not while low clearance
  suppresses the walls), after the usual stop and nudge: `strikeTheWallFromTheSide` calls
  `LevelObject.onCollisionFromTheSide` on the tile of the **upper** in-front probe, then on the lower one's only if
  the upper one did not react. Any size, any suit, grounded or airborne, moving or not: a probe inside the block is
  enough. `bumpProbeY` is the probe's Y, for a coin.
- **Direction.** The block moves away from the player: right when the player's X is left of the block's
  (`Block.onCollisionFromTheSide`). For any real contact this is the same answer as the left-half rule the probes use.
- **The push.** `WoodBlockBounceMotionManager.spawnSideBump` → `LevelScenePlayerMoveCapable.pushOffBumpedBlockSide`:
  DX = ±1.0 (`PLAYER_BLOCK_SIDE_PUSH_X_VELOCITY`) away from the block, replacing whatever DX was. DY and the air state
  are untouched. The player moves by it on the next tick.
- **The bump.** `WoodBlockBounceAnimation` with `BlockBounceDirection.LEFT` / `RIGHT`: the shared timeline on X,
  0, 0, 4, 7, 9, 10, 10, 9, 7, 4, 0 px after ticks 1-11, gone on tick 12. The block's own cell stays solid.
- **The peak** (tick 7, `BlockBounceAnimation.isAtPeak()`): `ActiveObjectGrid.resolveTailAttack` with the block's
  16 x 16 box at its displaced position (`getBounds()`, 10 px past the cell). Every enemy in it reacts as to a tail.
  The manager `updatesLast()`, so every enemy has been inserted into the grid by then, and is struck before the
  player collision pass of that tick.
- **The end** (tick 12): if the player's object box overlaps the block's box moved 10 px towards them, they are pushed
  again and `alignToTheTileEdge()`: X becomes the first pixel of their tile column from its left half, the last one
  from its right half. Not while dying or in a pipe.
- **One bump at a time.** While it bumps, `onCollisionFromTheSide` and a tail or a shell do nothing (no push, no
  sound). Contact after the end starts a new bump, which is how a player holding towards the block keeps bouncing off
  it.
- Sound: `BLOCK`.

### Top and bottom

Plain solid. `onCollisionFromBelow` returns at once (the head hit's own `BLOCK` still plays, from the player), and
`onCollisionFromAbove` does nothing.

### Tail and kicked shell

`Block.strikeFromTheSide` → `bumpWoodBlockUp`: `WoodBlockBounceMotionManager.spawnBumpUp`, the shared bounce up, with
`isBlockBumpActiveAt` true for the cell all of its 12 ticks (enemies and players on top are knocked,
`kb/dynamic-entities.md`, "Who reacts to a block bump"). Sound `BLOCK`. The tail's `onTailAttack` adds the usual push
(`bounceOffBumpedBlock`, DY +2.0, airborne); a shell pushes nobody. A sideways bump does not knock what stands on the
block.

### Reward

- `data.reward`, an `ItemType` name, read only for `WOOD_BLOCK_WITH_REWARD`. Absent means none: unlike the other
  reward blocks there is no coin by default.
- It comes out of the **top** (`RewardDispenseSide.ABOVE`) on the first bump of any kind, on the step of the hit, as
  from a ? block hit from below. The small-player swap and the leaf pop-up are `RewardDispensingLevelObject`'s.
- `Block.dispenseTheRewardOnce` (shared with the reward note block) then turns the block into a `WOOD_BLOCK_NO_REWARD`
  in place: `blockType`, `type` and `reward` change, the animator registration and the bump stay.
- A fire flower is not handled by the dispenser (a big player gets a logged warning), as for the other blocks.

## 2. Graphics

| Asset | Source | Used by |
|---|---|---|
| `sprites/object/block/wood/frame_1.png` | `chr097`, patterns `$C0 $C2` / `$C1 $C3` | `WoodBlockAnimator` (one still frame) |
| `sprites/object/block/wood/bump.png` | `chr004`, `$7F` and its mirror | `WoodBlockBounceAnimation` |

The bump sprite is a plain bevelled block with no wood grain; the original draws exactly that during the bump, so the
port does too. Both variants of the block share the tile. Extraction: `kb/sprites_extraction.md` §14.

## 3. Implementation map

| Concern | Where |
|---|---|
| Side hit, direction, reward, tail and shell | `Block.onCollisionFromTheSide`, `bumpWoodBlockUp`, `dispenseTheRewardOnce`, `getAnimator()` |
| Side dispatch, upper probe first | `StaticEnvironmentCollisionGrid.strikeTheWallFromTheSide`; hook `LevelObject.onCollisionFromTheSide` |
| Bump runner, peak strike, end push | `WoodBlockBounceMotionManager`, `WoodBlockBump` |
| X or Y timeline, peak, box | `BlockBounceAnimation` (`getDirection()`, `isAtPeak()`, `getBounds()`), `BlockBounceDirection` |
| Push and alignment | `LevelScenePlayerMoveCapable.pushOffBumpedBlockSide`, `alignToTheTileEdge` |
| Types | `BlockType`, `LevelObjectTypeSingleTiled` and its `game-enums` JSON |

Tests: `WoodBlockTest`, `WoodBlockBounceMotionManagerTest`, `CollisionGridSideStrikeTest`, `BlockSidePushTest`,
`BlockBounceAnimationTest`.

Editor: Create Custom Level Object (Single Tiled), type Wood Block, with the `reward` custom data key as for the other
blocks.

## 4. dasm findings

- **Tiles** (smb3.asm:3680-3685): $72 none, $73 flower, $74 leaf, $75 star; $79 the plain block. Same patterns in level
  tilesets 1-14. Placed by `LL_PowerBlocks` entries 20-22 and `LoadLevel_Blocks` (prg014:1115, 1178-1179). 1-3 has a
  leaf block at column 60, row 23.
- **Items**: `LATP_Woodblocks` = 0, 1, 2, 3 (prg008:4834). `LATR_Woodblocks` = $50 (prg008:4863) →
  `Bounce_TileReplacements[5]` = `CHNGTILE_TOBOUNCEWOOD` (prg001:1024), which writes $72 back at the end of the bump.
- **Detection**: `Level_ActionTiles` lists $72 among the tiles "activated anytime", hit enable %1100 (prg008:4900-4920):
  only the in-front probes (detect indices 2 and 3, `Level_ActionTiles_TIHitBit` %0100 / %1000) and the tail / shell
  slot (%1111). The probe loop runs index 3 (upper) down to 0 (prg008:4459-4491), every tick, for any probe inside the
  tile, and `Level_DoBumpBlocks` is called from the tile handling of each (prg008:4784). A second bump on the same
  step is refused because `Player_Bounce` is still set (`LATP_HandleSpecialBounceTiles`, prg008:5087).
- **Direction**: detect index ≥ 2 sets `Player_BounceDir` = 2 when `Player_X & 15 < 8`, else 3 (prg008:5008-5016).
  Sound `SND_PLAYERBUMP` (prg008:5000).
- **Bounce object**: `OBJ_BOUNCELEFTRIGHT` for `Player_BounceDir` ≥ 2 (prg005:4876-4881). `ObjInit_BounceLR`
  (prg001:2146-2157): `Player_XVel` = -$10 for direction 2, +$10 otherwise (16ths, so 1 px/tick).
  `ObjNorm_BounceLR` (prg001:2177-2316) drives X with `Bouncer_PUpVel` (prg001:1029), not negated for direction 2:
  the block moves right when the player came from the left.
- **The peak**: at bump position 5, `LRBounce_X` / `LRBounce_Y` = the sprite's position (prg001:2242-2248).
  `Object_HitByTailOrBouncer` (prg000:5874) feeds them to `Player_TailAttackDo` with a 15 x 15 box. With that box size
  it jumps straight to `Enemy_Kill` and skips the tail's `ShellKillFlash`.
- **The end**: at position 0 the sprite X is moved 10 px against the last velocity, which points back towards the
  player, and `Object_HitTestRespond` runs; on contact `ObjHit_BoundLR` (prg001:2317) sets `Player_XVel` = ±$10 from
  `Player_X` against the block's X and `Player_X = (Player_X & $F0) | (Player_X & 15 ≥ 8 ? 15 : 0)`.
- **Reward**: at position 10 (the first update after the hit) the item goes into slot 5 at the block's X, Y - 1
  (prg001:2264-2293), whatever the direction: always out of the top. `ObjInit_PUpMush` (prg001:1686),
  `ObjInit_StarOrSuit` (prg001:1569), `ObjInit_SuperLeaf` (prg001:2420).
- **Tail and shell**: `Player_TailAttack_HitBlocks` (prg008:5444-5469) and `Object_BumpOffBlocks` (prg008:5483-5497)
  force `Player_BounceDir` = 1, the bounce up (`ObjInit_BounceDU`, prg001:975: the tail's `Player_YVel` = $20).
- **Graphics**: tile patterns $C0 $C2 / $C1 $C3 (prg029:2557), BG sub-palette 1; bounce sprite `BounceBlock_Tile[5]` =
  $7F $7F (mirrored), `BounceBlock_Pal[5]` = `SPR_PAL3` (prg001:1240, 1255). `PalSet_Plains` (prg027:1474-1481):
  both are $0F $36 $27.

## 5. Not ported

- **The cell during a sideways bump.** At the hit the grid gets `TILEA_BLOCKBUMP_CLEAR` (prg008:5069), and at the end
  of the step `BlockBump_Init`'s `CHNGTILE_DELETETOBG` makes it sky until the restore. So objects on top are knocked
  on the hit step only, and from the next step the cell is not solid: a player holding towards the block can walk
  into it, which is what the end push's alignment pulls them back out of. The port keeps the cell solid for the whole
  bump and knocks nothing on top of a sideways bump.
- **The tail flash.** The peak strike goes through each enemy's `onTailAttack`, which spawns the tail's flash beside
  the player. The original's bouncer strike shows none.
- **The reward's step.** The original spawns it one step after the hit (position 10); the port on the hit's step, as
  for every other block (`kb/note-block.md` §5, "Not aligned").
- **The two-bounce limit and the column lock** (`kb/note-block.md` §6): only the "one side strike per step" part is
  ported, as the upper-probe-first dispatch.
- The off-screen gate of the peak strike (`Object_AnySprOffscreen` in `Player_TailAttackDo`).
