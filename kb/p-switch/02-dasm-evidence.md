<!-- P-Switch (switch block) — Knowledge Base -->
## 2. dasm evidence

### 2.1 Spawner — `prg008.asm LATP_PSwitch` (:5320)

A P-Switch is dispatched as a block's **contents**, through the same `LATP_JumpTable`
as Coin/Leaf/1up (`prg008.asm:5148`, entry `$A`). Key facts:

- The switch tile is written **one row above** the hit tile
  (`LDA <Temp_Var14 / AND #$F0 / SUB #16`), unconditionally overwriting whatever is there.
- `LDY #$01` before `RTS` indexes `Bouncer_PUp` at "nothing" ⇒ **no item is launched**;
  the switch is placed as a tile.
- `Player_Suit` is never read ⇒ size-independent (small Mario gets a switch, not a
  substituted item).
- A `SOBJ_POOF` is claimed at `PRG008_B8C9` with `SpecialObj_Data = $20`, and
  `SpecialObj_YLo/YHi/XLo/XHi` receive the **same** coordinates as `Level_BlockChg*`
  ⇒ the poof covers the switch's own cell.

### 2.2 Press — `prg008.asm PRG008_B623` (~:4750)

```
CMP #TILEA_PSWITCH
BNE PRG008_B64F
CPX #$02
BGS PRG008_B64F              ; reject head-probe detections -> feet/body only
LDA #CHNGTILE_PSWITCHSTOMP
CMP Level_ChgTileEvent / BEQ PRG008_B64F   ; already queued, skip
JSR Level_QueueChangeBlock
LDA #$10 / STA Level_Vibration             ; screen shake, 16 frames   (feature 4)
LDA Sound_QLevel1 / ORA #SND_LEVELBABOOM   ; "Wham!"                   (SoundEffect.CANNONBALL)
LDA #$80 / STA Level_PSwitchCnt            ; duration                  (feature 5)
LDA #MUS2B_PSWITCH / STA Sound_QMusic2     ; music                     (feature 6)
```

`CPX #$02 / BGS` rejecting head probes is the evidence the switch is solid and standable.
The `CMP Level_ChgTileEvent / BEQ` is the ROM's own idempotence guard.

### 2.3 Screen shake — `prg008.asm Player_DoVibration` (~:950, feature 4)

```
VibrationOffset:                     ; ~:945
	.byte 0,  2,  3,  1      ; used while Vert_Scroll  < $80
	.byte 0, -2, -3, -1      ; used while Vert_Scroll >= $80
Player_DoVibration:
	LDA Level_Vibration / BEQ done
	DEC Level_Vibration
	AND #$03                 ; index = PRE-decrement count & 3
	LDY <Vert_Scroll / BPL + / ORA #$04
+	TAY / LDA VibrationOffset,Y / PHA
	ADD Level_VertScroll / STA Level_VertScroll
	PLA
done:	STA Vert_Scroll_Off
```

- **Vertical only, whole pixels, amplitude ≤ 3.** No horizontal component.
- **The visible cycle is `0, 1, 3, 2`, not the table's declared order.** `DEC` touches memory, so
  `A` still holds the pre-decrement count at `AND #$03`; with the count running `$10..$01` the
  indices descend `0, 3, 2, 1`. Keep the table in declared order **and** index it with `count & 3`
  — reordering it to playback order desynchronises the pair (a unit test caught exactly this).
- **It bypasses the scroll limits**: the offset lands in `Vert_Scroll_Off`, written after
  `Player_DoScrolling` has applied its rules and clamps. That is why the shake is visible even in a
  horizontal level locked at the bottom.
- The second table half only flips the sign by which nametable half `Vert_Scroll` addresses — a PPU
  artefact, no gameplay meaning; port one sign.
- Called from the player chain at ~:936, immediately after `Player_DoSpecialTiles` — the routine
  that presses the switch. So the press frame itself shows offset 0 (`$10 & 3 == 0`).
- **Shared primitive, not a P-Switch detail**: `Level_Vibration` is also set by the heavy
  Koopalings' slams and other impacts — `prg001.asm:4569`, `:5335`, `:6140`, `prg004.asm:1354`,
  `:2205`, `prg005.asm:4644`, `:6226` (`smb3.asm:2678`: "from impact of heavy fellow").

### 2.4 Duration countdown — `prg008.asm` (~:391)

While `Level_PSwitchCnt > 1` it decrements **only** when `Counter_1 AND #$03 == 0`
⇒ once every 4 frames ⇒ `$80 × 4 = 512` frames ≈ **8.5 s** at 60 Hz. At count `== 1` it
restores music via `Level_MusicQueueRestore`, or the invincibility song (`$0A`) if
`Player_StarInv >= $20`, then decrements to 0.

### 2.4.1 Lifetime: scene changes, halts, death (SMB3-69)

- **Survives a level junction.** Nothing in the junction path clears `Level_PSwitchCnt`; the level load even checks it
  and pins the switched block bank straight away (`prg030.asm:1422-1426`). The only clears are `Player_Die`
  (`prg000.asm:5781`, which every death kind goes through: hit, pit `prg008.asm:857`, time up `:882`, crushed `:918`),
  `ObjHit_EndLevelCard` (`prg002.asm:6152`) and the Boom Boom arena lock (`prg003.asm:2184`).
- **Counts through player halts.** The countdown is in `Player_DoGameplay` after `Player_HaltGame` is computed
  (`prg008.asm:347-355`) and does not read it, so it keeps running through pipe movement, grow/shrink, suit loss and
  the star wearing off.
- **Paused by the junction itself.** While `Level_JctCtl` is set the main loop jumps to `HandleLevelJunction`
  (`prg030.asm:2409-2424`) instead of `Player_DoGameplay`; that handler fades out, loads and fades back in
  (`prg026.asm:1496-1574`).
- **Music is independent of the countdown.** The sound engine runs from `IntNMI` (`prg031.asm:1629`), so the
  P-switch song plays on through the fade. The song loops forever (`Music_Set2B_Loops` entry for `$A0` is non-zero,
  `prg028.asm:1659-1660`; the driver only stops on a zero loop index, `prg031.asm:292-297`), so expiry must stay
  tick-driven: the countdown ends the music, never the other way round.
- **Not ported yet:** expiry restoring the star music instead of the level music while the player is invincible.

Port: `GameEngine.buildLevel` resets the window only for a non-carry-over start; `GameEngine.simpleUpdate` calls
`StaticEnvironmentCollisionGrid.countDownPowerSwitchTimeWindow()` on halted ticks unless
`FadingEngine.isHaltingGameplay()`; `LevelScenePlayer.announceDeath` resets it silently (no `PowerSwitchExpiredEvent`);
`BrickBlockAnimator` / `CoinAnimator.updateWhileHalted` repaint on the open/close edge so an expiry inside a halt is
visible at once (the ROM's bank pin at `PRG030_8E24` is not gated by the halt either). `LevelMusic.start` already keeps
the P-switch track playing across a carry-over build.

### 2.5 Brick↔coin substitution — `prg000.asm:1599` (feature 5)

```
PrePSwitchTile:   .byte TILEA_COIN, TILEA_BRICK, TILEA_MUNCHER, TILEA_PSWITCHCOIN
PostPSwitchTile:  .byte TILEA_BRICK, TILEA_COIN,  TILEA_COIN,   TILEA_COIN
PostPSwitchAttr:  .byte $03,         $00,         $00,          $00
PSwitch_SubstTileAndAttr:   ; no-op unless Level_PSwitchCnt != 0
```

Critical: this is a **read-time substitution during tile lookup**, not a rewrite of the
level grid. It is **bidirectional** (coins→bricks as well as bricks→coins) and also maps
munchers and P-switch-only coins to coins. Called from
`Player_GetTileAndSlope_Normal` / `Player_GetTileV` (`prg008.asm:4331`, `:4368`), and
skipped while `Level_PipeMove != 0`.

**The look and the behaviour are substituted by two different mechanisms — do not conflate them.**

- **Look = CHR bank override.** While `Level_PSwitchCnt != 0` the animated background pattern bank is
  pinned to page `$3E`: `prg030.asm:1422` at screen init and `PRG030_8E24` (`:2257`) per frame, the
  latter also `JMP`-ing past the whole animation routine. Bricks draw with the same pattern indices
  whatever they contain, so **every** brick shows coin art — including reward bricks — and it is static
  because the bank no longer cycles. Nothing in the level map changes.
- **Behaviour = this tile table.** `PrePSwitchTile` lists only the contents-free `TILEA_BRICK` ($67).
  A brick with contents is a *different* tile — `TILEA_BRICKFLOWER` $68, `BRICKLEAF` $69, `BRICKSTAR`
  $6A, `BRICKCOIN` $6B, `BRICKCOINSTAR` $6C, `BRICK10COIN` $6D, `BRICK1UP` $6E, `BRICKVINE` $6F,
  `BRICKPSWITCH` $70 (`smb3.asm` ~:3669) — and none appear in the table, so reward bricks stay solid
  and keep dispensing while looking like coins.

The three callers are all *logic* lookups, which is why the split falls out this way: object tile
detection (`prg000.asm:1578`), player projectile tiles (`prg007.asm:1059`) and player tile detection
(`prg008.asm:4331`, `:4368`). The routine also writes the replacement attribute to `Player_Slopes`,
which is what makes the substituted brick non-solid.

Also relevant: the same bank pinning is why the substituted coins appear static.

### 2.6 Collecting a substituted brick — `prg008.asm PRG008_B604` (~:4728)

```
	LDA Level_Tile_GndL,X
	CMP #TILEA_COIN
	BNE PRG008_B623            ; not a coin -> fall through to the P-Switch test
	LDA #CHNGTILE_DELETECOIN
	JSR Level_QueueChangeBlock ; erase to background (TILEA_COINREMOVED = $41)
	JSR Level_RecordBlockHit   ; "so it does not come back"
	LDA Sound_QLevel1 / ORA #SND_LEVELCOIN / STA Sound_QLevel1
	LDA #$00 / STA Level_Tile_GndR ; stop a straddled coin being collected twice
```

No special case for the P-Switch: this branch compares the tile the player's detection *just
fetched*, and that fetch already went through `PSwitch_SubstTileAndAttr` — so a substituted brick is
collected by the ordinary coin path. Consequences worth keeping: it is **permanent**
(`Level_RecordBlockHit`, and `$41` is not in `PrePSwitchTile`, so it does not revert when the window
closes), it awards **no score** — only the coin counter — and it fires from the feet *and* head
detects (no `CPX #$02` guard, unlike the P-Switch stomp below it).

### 2.7 Tiles, constants, change table

- `TILEA_PSWITCHCOIN = $05`, `TILEA_PSWITCH_BLANK = $C1` (hides a spent switch on level
  reload), `TILEA_PSWITCH_PRESSED = $D7`, `TILEA_PSWITCH = $F2`.
- `CHNGTILE_PSWITCHSTOMP = $09`, `CHNGTILE_PSWITCHAPPEAR = $12`.
- `MUS2B_PSWITCH = $A0` (`smb3.asm:1427`).
- `Level_PSwitchCnt` (`smb3.asm:1651`): non-zero ⇒ active; init `$80`.
- `prg029.asm:2545` `OneTile_ChangeToTile` (1-indexed): `$09 → TILEA_PSWITCH_PRESSED`,
  `$12 → TILEA_PSWITCH`.
- `prg029.asm:2553` `OneTile_ChangeToPatterns`: `$09 → $FF,$FF,$E6,$E7` (blank top row,
  flattened slab on the bottom), `$12 → $E0,$E2,$E1,$E3`.
- `prg008.asm:1258` and `prg000.asm:1257` both special-case `TILEA_PSWITCH_PRESSED` out
  of the solid-floor comparison against `Tile_AttrTable` — the pressed switch is walked
  through. (`Tile_AttrTable` is filled per-tileset by `Fill_Tile_AttrTable_ByTileset`,
  `prg030.asm:3583`; the data table itself was never located and the thresholds were
  never verified.)

### 2.8 Animation timing (verified against CHR)

The switch and its poof are both driven by the global animated-bank cycle — see
`kb/sprites_extraction.md` §"Animated background tiles" for the mechanism.

- **Switch block**: patterns `$E0,$E2,$E1,$E3`. Banks `$62` and `$66` hold
  byte-identical CHR, so there are only **3 distinct images**, played **A-B-C-B** at
  8 ticks each (middle frame 50%, outer two 25%). The only pixels that change are the
  20 forming the "P" interior, cycling palette index `0 → 2 → 3 → 2`.
- **Pressed switch**: patterns `$FF,$FF,$E6,$E7`, byte-identical across all four banks
  ⇒ genuinely static, no animator needed.
- **Poof**: `prg007.asm SObj_Poof` (:5249). Counter decrements per tick but the index is
  `data >> 3` ⇒ 4 frames × 8 ticks = 32, then `SpecialObj_Remove`.
  `Poof_Patterns: .byte $47, $45, $43, $41` (`prg007.asm:5247`) — **identical** to
  `SuitLost_Poof_Patterns` (`prg029.asm:2262`).

---
