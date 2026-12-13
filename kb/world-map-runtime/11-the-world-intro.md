<!-- World map runtime -->
## 11. The world intro (SMB3-110)

The first time the map shows in a run, a card names the world, the player and their lives; then stars come out and
land on the player. Coming back from a level skips it (`returnFromLevel` calls `WorldMapIntro.skip`).

Ported from dasm prg010: `MO_WorldXIntro`, `WorldIntro_BoxTimer` (`Map_Intro_Tick` = `$80`),
`Map_WorldIntro_DrawPlayer` (`Map_WorldIntro_PSpr`, `Map_WorldIntro_PSPat`), `WorldIntro_EraseAndStars`,
`Map_Intro_Erase1Strip`, `WorldIntro_CompleteStars`, `Video_DoWXMario00` / `Video_DoWXLuigi00` (the card's tiles,
queued from prg030) and `Map_ConfigWorldIntro` (the world digit and the lives); prg011 `MapStarsIntro_DoStarFX`,
`MapStarsIntro_Init`, `MapStarsIntro_Do`, `MSI_DefaultRadii`, `MSI_RadSize`, `MSI_CalcStarsXY`, `MSI_CalcXOffset`,
`MSI_CalcDeltaAndSteps`, `MSI_DrawStar`, `MapStarsIntro_Patterns`; prg026 `StatusBar_UpdateValues` (a blank tens
digit for fewer than 10 lives).

### The timeline (`WorldMapIntro`)

| Tick | What happens |
|---|---|
| 1-128 | The card shows. The player is not drawn, the brothers are hidden and nothing moves; the map's music and its animated tiles run. |
| 129 | The first 16 pixel strip of the card is wiped; the stars start and `WORLD_START` plays (the original's init frame draws no star). |
| 130-136 | One more strip a tick, left to right; the card is gone after tick 136. |
| 130-152 | The stars widen, radius +4 a tick, 4 to 92. |
| 153-174 | They shrink, radius -4 a tick, 88 to 4, while their centre slides to the player. |
| 175 | The last slide, radius 0: the stars are gone, the player shows and the map runs. |

`WorldMapRun.holdsThePlayer` is true throughout, and `WorldMapRun.tick` gives the intro the tick before anything else.

### The stars (`WorldMapStars`)

- **Eight stars on a circle.** Each has an angle of 0 to 31 (0 at the top, clockwise), starting at 20, 16, 12, 8, 4,
  0, 28 and 24. A star sits at `x = cx ± SINE[a % 16] * r >> 7` (minus for angles 16-31) and
  `y = cy ± SINE[(a + 8) % 16] * r >> 7` (minus for 24-31 and 0-7), where `SINE` is 0, 24, 48, 71, 90, 106, 118, 125,
  128, 125, ... (sin(k pi / 16) x 128) and `r` the radius; that is the original's 9-step shift-and-add multiply. The
  position is the star's top left corner; a star whose 16 pixels would leave the screen is not drawn (the original
  hides a star whose coordinate wraps).
- **Turning and twinkling.** Every drawn tick a counter adds 112 and, on passing 256, every angle goes up by 1 (about
  one step in 2.3 ticks); another adds 32 and swaps the picture every 8 ticks.
- **The slide.** The centre starts at (136, 92) and goes to the top left of the player's cell on the screen. Each axis
  splits its distance `d` into 23 moves of `d / 23`, the first `d % 23` of them a pixel longer, so it lands exactly.
  The original aims at `World_Map_X + Horz_Scroll`; this project uses the cell's screen position.
- **Drawn** by `WorldMapScreen`: 8 quads at z 0.35, under the frame (in the original the border sprites come first in
  sprite memory and cover the stars) and over the card.

### The card (`WorldMapIntroCard`)

- 128 x 64 at (64, 64) on the screen, `sprites/map/intro/card.png`: the box (`$A0-$A2`, `$E3-$E7`, inside `$FE`),
  "WORLD" and the times sign, from BG palette 0 (black, black, white, cyan (181, 235, 242)).
- Written in at runtime with the outlined font (`font/outlined/<glyph>.png`, 8 x 8, opaque): the world digit at (80,
  16), the name at (16, 40), at most 8 characters, the lives at (96, 40) as two cells (a blank tens below 10, capped
  at 99). The font holds only the letters of MARIO and LUIGI, the digits (the "0" is the letter O) and the blank; any
  other character is refused.
- The name is `PlayerIdentity.getName()`, the world `PlayerData.getWorld()` (the status bar's, set from the map's number
  on each build, section 13) and the lives `PlayerData.getLives()`, read when the map is built.
- The player's icon at (68, 32): `sprites/player/mario/map/icon/normal.png` (patterns `$2D` and `$2F`, also small,
  Super and Raccoon) or `tanooki.png` (`$79`, `$7B`, colour 1 `$17`). Frog and Hammer have their own in the original
  (`$89`, `$4B`); the project has no such map power-ups.
- A wiped strip is left transparent; `WorldMapScreen` redraws the card's texture when the count changes, at z 0.3.
