<!-- Note block (SMB3-82) -->
## 5. dasm findings

- **Step order** — `Player_DoGameplay` (prg030:2444) then `Objects_HandleScrollAndUpdate` (prg030:2455), which runs
  `Level_SpawnObjsAndBounce` (prg000:1835) — turning `Player_Bounce` into an `OBJ_BOUNCEDOWNUP` in slot 6 or 7
  (prg005:4843-4890) — then the object loop from slot 7 down to 0 (prg000:1840-1925), decrementing each slot's
  timers before its handler. After the loop a queued block bump becomes `Level_ChgTileEvent` (prg000:1952-1986), and
  `BlockChange_Do` (prg030:2502, prg029:2398) writes the grid tile at the end of the same step.
- **Detection** — `Level_DoBumpBlocks` (prg008:4936). `Level_ActionTiles` lists `TILEA_NOTE` among the tiles
  "activated anytime", with `Level_ActionTiles_HitEnable` %0011 (prg008:4918): top and bottom detects (and the tail /
  kicked-shell slot, whose hit bit is %1111), never the side detects. Power-up `LATP_None` (prg008:5151) returns
  `Bouncer_PUp[1]` = 0: nothing comes out. Sound `SND_PLAYERBUMP` (prg008:5000) on every bounce.
- **Every bump block uses the same bounce object.** `LATP_Coin` and a small player's `LATP_Brick` return 1, item
  blocks their item, so all of them set `Player_Bounce` and spawn `OBJ_BOUNCEDOWNUP`; only a busted brick ($80) does
  not (prg008:5180-5330). That is why the push and the timeline apply to every bouncing block.
- **Direction** — `Player_BounceDir` (prg008:5039): 0 (down) when the player was not rising, 1 (up) when rising; the
  tail (prg008:5444) and `Object_BumpOffBlocks` (prg008:5483) force 1, and the shell also sets `Player_BounceObj`.
- **The tile during the bounce** — `BlockBump_Init` queues `CHNGTILE_DELETETOBG`, which `OneTile_ChangeToTile`
  (prg029:2541) maps to `TILE1_SKY`, written at the end of step L. For a bounce up the grid was set to
  `TILEA_BLOCKBUMP_CLEAR` ($F3) at the hit (prg008:5069) and is set again at position 10 (prg001:1193), so it reads
  CLEAR to every object handler; `Object_HandleBumpUnderneath` (prg000:3602) looks for it, which is why only an upward
  bounce knocks enemies. A sinking note block's cell is sky for everyone from the end of step L. At position 0
  `Bounce_TileReplacements[4]` = `CHNGTILE_TONOTEBLOCK` (prg001:1018) puts `TILEA_NOTE` back, patterns
  `$B8,$BA,$B9,$BB`.
- **Bounce object** — `ObjInit_BounceDU` (prg001:975): for a non-zero direction not caused by a shell,
  `Player_YVel` = $20 (+2.0); for any direction not caused by a shell, the player is marked airborne. `ObjNorm_BounceDU`
  (prg001:1032): position counter 10 → 0; each tick applies the Y velocity, then loads `Bouncer_PUpVel[pos]`
  (prg001:1029: 0, −$40, −$40, −$30, −$20, −$10, 0, $10, $20, $30, $40), negated when bouncing up. Bouncing down it
  also stores that value into `Player_YVel` — the ride — and sets `Objects_Timer2` = $0B whenever `Pad_Input & PAD_A`
  (prg001:1219, the newly-pressed edge). At position 0 (prg001:1081-1089) the object dies (it is not drawn that step),
  and a sinking one gives the player `Player_YVel` = −$38 (−3.5) and `Player_mGoomba`, or −$70 (−7.0) if `Timer2` is
  still running. The coin-heaven check that follows needs a different note block kind.
- **Heavy rise** — `Player_mGoomba` (named for the micro-Goomba, prg008:2654-2665): while `Player_YVel` < −$20 and the
  flag is set, gravity is the heavy +5 even with A held; it is cleared once `Player_YVel` ≥ −$20.
- **Graphics** — the idle cycle is the animated background bank, `PT2_Anim` = $60, $62, $64, $66 (prg030:423, 2295),
  8 ticks per phase. The note's patterns are local tiles $38-$3B of chr096/098/100/102, laid out TL $38, TR $3A, BL
  $39, BR $3B. chr098 and chr102 are identical. The bounce sprite is `BounceBlock_Tile[4]` = $79, $7B from chr004
  (prg001:1234, 1249), identical to frame 1. The P-Switch pins the bank to $3E (`kb/p-switch.md` §2.5), so the note
  block stands still on frame 0.
- **Not aligned:** a power-up comes out of its block at position 10 (prg001:1032-1100), one step after the hit; the
  port dispenses on the hit's step. Not part of the bounce timeline, left as it was.
