<!-- Sprite Extraction — Knowledge Base -->
## 3. MMC3 CHR bank mapping during normal gameplay

The NES PPU has two 4 KB pattern tables. SMB3 uses **8×16 sprites** throughout
gameplay (PPU_CTL1 bit 5 set). The PPU reads sprites from pattern table 2
(PPU $1000–$1FFF), which is split into four 1 KB windows:

| BankSel index | PPU range     | Pattern IDs | Set by                              |
|---------------|---------------|-------------|-------------------------------------|
| [2]           | $1000–$13FF   | $00–$3F     | `Player_Draw` (prg029.asm) per frame — varies by player suit/frame |
| [3]           | $1400–$17FF   | $40–$7F     | `Player_DoGameplay` (prg008.asm) per frame — **chr004** for normal levels, chr060 for Giant World |
| [4]           | $1800–$1BFF   | $80–$BF     | Object-specific overrides only (e.g. laser = chr018) |
| [5]           | $1C00–$1FFF   | $C0–$FF     | Suit-specific override (hammer suit = chr079); otherwise rarely changed |

**Key rule**: pattern ID `P` lives in the bank at `BankSel[2 + P/64]`, at local
tile index `P mod 64` (i.e. `P & 0x3F`).

For the **$40–$7F range** (most gameplay object sprites): `local = patternID - 0x40`,
source = **chr004** in normal levels.

### 8×16 tile pairing
In 8×16 mode the PPU ignores bit 0 of the pattern ID. Pattern `$49` renders
tiles `$48` (top) and `$49` (bottom). However, **coin and score objects render
in 8×8 mode** (single sprite entry, one tile) — the draw code writes only one
sprite RAM entry. The tile used is the exact pattern ID as written
(odd IDs are fine in 8×8 mode).

---
