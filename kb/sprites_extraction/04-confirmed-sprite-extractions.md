<!-- Sprite Extraction — Knowledge Base -->
## 4. Confirmed sprite extractions

All sprites extracted from **chr004.pcx**, BankSel[3] = 4.
All output saved to `src/main/resources/sprites/object/`.

### 4a. Spinning coin (`object/coin/`)

Source: `CoinPUp_Patterns` table, `prg007.asm` line 2767.
Draw routine: `CoinPUp_UpdateAndDraw` (prg007.asm). **8×16 sprite (two 8×8 tiles
stacked: even pattern = top tile, odd pattern = bottom tile).**

| File               | Pattern | Top local | Bot local | Shape                          | Attribute          |
|--------------------|---------|-----------|-----------|--------------------------------|--------------------|
| `frame_0.png`      | $49     | 8 ($48)   | 9 ($49)   | Full front-facing coin         | SPR_PAL3           |
| `frame_0.png`      | $4F     | 14 ($4E)  | 15 ($4F)  | Coin angling away              | SPR_PAL3           |
| `frame_2.png`      | $4D     | 12 ($4C)  | 13 ($4D)  | Thin vertical sliver (edge-on) | SPR_PAL3           |
| `frame_3.png`| $4F     | 14 ($4E)  | 15 ($4F)  | Coin returning (frame_1 H-flipped) | SPR_PAL3 + H-FLIP |

Animation cycle: `0 → 1 → 2 → 3 → repeat`.
Frame 3 reuses the same two tiles as frame 1 with `SPR_HFLIP` set.
`frame_3.png` is a pre-flipped convenience export.

**NES palette used (SPR_PAL3, plains level):**
- Index 0 → transparent
- Index 1 → black `(0, 0, 0)` — outline
- Index 2 → orange/gold `(252, 160, 68)` — NES colour $27
- Index 3 → white `(252, 252, 252)` — NES colour $30 — highlight

### 4b. Score popup font (`object/score/`)

Source: `Score_PatternLeft` / `Score_PatternRight` tables, `prg007.asm` lines
2121–2122. Draw routine: `Score_GiveAndDraw` (prg007.asm).

**Not a standard digit font.** Each tile encodes a compressed multi-digit glyph.
Each popup renders at most 2 tiles side-by-side (left + right), giving 8×8 or
16×8 total size.

#### Individual tiles (8×8 each)

| File          | Pattern | Local | Glyph role                              |
|---------------|---------|-------|-----------------------------------------|
| `tile_5B.png` | $5B     | 27    | "1" — left digit for 100/1000; lone "10" right tile |
| `tile_59.png` | $59     | 25    | "000" — right half for 1000/2000/4000/8000 |
| `tile_61.png` | $61     | 33    | 1-UP left half                          |
| `tile_63.png` | $63     | 35    | "2" — left for 200/2000; lone "20"      |
| `tile_69.png` | $69     | 41    | "00" — right half for 100/200/400/800   |
| `tile_6B.png` | $6B     | 43    | "4" — left for 400/4000; lone "40"      |
| `tile_6D.png` | $6D     | 45    | "8" — left for 800/8000; lone "80"      |
| `tile_6F.png` | $6F     | 47    | 1-UP right half                         |

**NES palette used (PAL1, score text):**
- Index 0 → transparent
- Index 1 → black `(0, 0, 0)`
- Index 2 → mid-grey `(80, 80, 80)`
- Index 3 → white `(252, 252, 252)`

#### Composite score sprites (16×8, left+right pre-merged)

| File              | Left tile | Right tile | Value  |
|-------------------|-----------|------------|--------|
| `score_010.png`   | (blank)   | $5B        | 10 pt  |
| `score_020.png`   | (blank)   | $63        | 20 pt  |
| `score_040.png`   | (blank)   | $6B        | 40 pt  |
| `score_080.png`   | (blank)   | $6D        | 80 pt  |
| `score_100.png`   | $5B       | $69        | 100 pt |
| `score_200.png`   | $63       | $69        | 200 pt |
| `score_400.png`   | $6B       | $69        | 400 pt |
| `score_800.png`   | $6D       | $69        | 800 pt |
| `score_1000.png`  | $5B       | $59        | 1000 pt|
| `score_2000.png`  | $63       | $59        | 2000 pt|
| `score_4000.png`  | $6B       | $59        | 4000 pt|
| `score_8000.png`  | $6D       | $59        | 8000 pt|
| `score_1up.png`   | $61       | $6F        | 1-UP   |

The score popup for a coin from a ? block is **100 pt** → `score_100.png`.
The score value stored is `$85` (prg007.asm line ~2832); `$85 & $7F = $05` =
index 5 in the score table = 100 pts.

---
