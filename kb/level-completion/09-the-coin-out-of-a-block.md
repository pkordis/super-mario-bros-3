<!-- Level Completion -->
## The coin out of a block (SMB3-65)

- **ROM:**
  - **Launch** (prg000.asm:761-803, from `LATP_CoinCommon`, prg008.asm:5389-5402): `CoinPUp_Y` = the Y of the
    player's head probe that hit the block, minus `Level_VertScroll`, minus 24. `CoinPUp_X` = the block's X with
    `ORA #4`, minus `Horz_Scroll`. Both are screen coordinates. `CoinPUp_YVel = -5` (whole pixels), and
    `CoinPUp_Counter = 1`. The head probe (`Temp_Var14`) is not snapped to the tile grid, so the start depends on how
    far the head got into the block.
  - **Each update** (`CoinPUp_UpdateAndDraw`, prg007.asm:2786-2855), skipped while gameplay is halted: `Counter++`,
    `Y += YVel`, and `YVel++` when `Counter & 3 == 0`. The update that takes `YVel` to 5 removes the coin. That is
    the 39th update: -5 px for 3 updates, then -4 to 4 for 4 updates each. The spin is
    `CoinPUp_Patterns[Counter >> 2 & 3]`, with the pattern for index 1 flipped horizontally.
  - The coin is spawned in `Player_DoGameplay` and updated in `Gameplay_UpdateAndDrawMisc` in the same frame
    (prg030.asm:2444 and 2469), so its first drawn frame is already 5 px up. It is drawn on 38 frames.
  - **Removal** (prg007.asm:2857-2887): a `$85` (100) score at `Scores_Y = CoinPUp_Y` (5 if the coin is at 192 or
    lower) and `Scores_X = CoinPUp_X - 4`. Scores draw on the next frame, because `Scores_GiveAndDraw` runs before
    the coins.
  - **Scrolling** (prg007.asm:2807-2826): the coin's X and Y are screen coordinates. Taking `Level_ScrollDiffH` off
    X keeps it still in the level horizontally, and it is removed at screen X 248 or more. Y only takes off
    `Level_ScrollDiffV` while gameplay is halted, with removal at screen Y 197 or more. So during gameplay a
    vertical scroll carries the coin with the screen.
- **Capture** (`captures/input/smb3.avi`, 1-1, raccoon Mario jumping into the low ? block): the block's top is
  line 113. The coin is drawn on frames 62 to 99, its first opaque line at 100, 95, 90, 86 ... 50 (frames 80 to
  84) ... 86, matching the routine on every frame. Frame 100 is empty, and the 100 shows from frame 101 with its
  digits at line 96. The spin also matches, including which narrow frame is flipped. The coin puts the head probe
  14 px into the block, which fits Mario's head rising 3 px a frame (13 to 15 px): 100 = (113 + 14 - 24 - 5) + 1
  (the NES draws sprites a line down) + 1 (the coin's top row is clear).
- **Port:**
  - `BlockCoinPopMotion` runs the routine. `BLOCK_COIN_MOTION = spinning(blockCoin(), 4, 4, SPIN_PHASE_TICKS)`.
  - `BlockCoinPopMotionTest` checks the flight against the ROM's arithmetic. `PopMotionTest` cross-checks it against
    the capture above, with no tolerance. The fitted parabola (`ParabolicPopMotion`) and its old traced table are
    gone.
  - SMB3-66 (below) took the launch to the hitting probe, ported the screen rules and the score captions, and made
    tick `n` the position after `n` updates.
