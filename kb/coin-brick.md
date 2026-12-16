# Coin brick (SMB3-119)

A brick whose reward is a coin (`BlockType.BRICK_BLOCK_WITH_REWARD`, level object data `reward = COIN`). It gives a
coin each time it is struck, exactly as the coin question block does, but wears the brick's look and bounce while it
still has coins. Its data may carry `numberOfCoins`, the most coins it can give.

## Behaviour

| Hit | Result |
|---|---|
| Player's head, tail, kicked shell | One coin (pop, coin sound, coin count, 100 points). |
| Coins are left after this one and the brick's run is on | The brick stays: it bounces with `BrickBlockBounceAnimation`, keeps its look and stays solid. |
| Otherwise (the last coin, or the run is over) | The coin, then the empty block, as under a question block. |
| While the brick is still bouncing | Nothing (no coin). The player still bounces off it. |

- **`numberOfCoins`**: read with `LevelObjectData.getInteger`, which takes a number or the text the editor's data
  table stores. Missing, not a number or below 1 gives 1, which is the plain coin brick (one coin, then empty). The key
  is disregarded, with a warning, on every block other than a coin brick.
- **The run** (`block.MultiCoinRun`, a singleton `MotionManager`): the first hit on a brick with more than one coin
  starts it, for `DURATION_TICKS` = 200 ticks (about 3.3 seconds). It counts down on every tick, also while a player
  halts gameplay. A later hit keeps the brick only while its run lasts. Once it is over, the next hit gives the last
  coin, whatever `numberOfCoins` says is left. There is one run at a time: starting one on another brick ends the
  previous brick's run, so its next hit is its last. `reset()` drops the run with the level.
- **Hidden** (`invisible = true`): the first hit reveals it. With coins left it shows itself as a brick
  (`Block.revealIfHidden`, the same as the warp note block); otherwise it becomes the empty block as before.
- **Small player**: a coin is never swapped for a mushroom (`RewardDispensingLevelObject`).

`ItemType.COIN` replaced `COIN_SINGLE` and `COIN_MULTIPLE`. A stored reward the game no longer knows falls back to the
default, a coin (wood blocks have no default: theirs is dropped). `dev-toolbox/db/rename_coin_rewards.py` rewrites
stored records to `COIN`.

## Editor overlays

`dev-toolbox/image/generate_coin_count_overlays.py` draws 16x16 "(coin)xN" overlays (`coin_x1.png`, `coin_x10.png`
and a preview of each on the brick) into `captures/output/coin_overlays/`, to compose coin brick stamps:

- the coin is the popping coin sprite (sprite patterns `$48` over `$49`, chr004, colours `$0F $36 $27`) squashed from
  14 rows to 8 by keeping rows 1, 2, 4, 6, 9, 11, 13 and 14, in the top half;
- the digits are the world map's level panel digits, the lower-right quarter of panels 1-9 (map background patterns
  `$8F`, `$A4`-`$A7`, `$C8`-`$CB`, colour index 2, chr022/chr023). The quarter's last column and last two rows are the
  panel's border. There is no panel 0, so the 0 is the 8 without its middle bar;
- the times sign is the map font's `$FB` (chr023, colour index 1), as on the world intro card;
- the text is white with a 1-pixel black outline in the bottom half, glyphs 1 pixel apart; the rest is transparent.
  "x10" is 13 pixels wide, so counts of up to two digits fit.

## Implementation map

- `Block.configure` / `configureNumberOfCoins`, `Block.hit`, `keepsCoinsAfterThisOne`, `giveACoinAndStay`.
- `MultiCoinRun` (start, `isRunningFor`, end).
- Tests: `CoinBrickTest` (one coin, ten coins in a run, the run running out, its last tick, counting while halted, a
  second run, a hit while bouncing, tail and shell, unusable and text `numberOfCoins`, other blocks, hidden).

## Original game [research]

- **Tiles** (smb3.asm): `TILEA_BRICKCOIN = $6B` (one coin), `TILEA_BRICK10COIN = $6D` (ten coins). Both are in the
  `LATP_QBlocks` group of `Level_ActionTiles` (prg008): a hit from below, the tail or a kicked object.
- **Reward codes** (`LATP_PowerUps`, prg008): `$6B` = 4 (`LATP_Coin`), `$6D` = 8 (`LATP_10Coin`).
- **`LATP_10Coin`** stores `B10Coin_ID` (the block's X low ORed with its X high), `B10Coin_Count = 9` and
  `B10Coin_Timer = 200`, then runs `LATP_Coin`.
- **`LATP_Coin`** gives the coin. If the block's ID is `B10Coin_ID`, the timer is not 0 and the count is not negative,
  it decrements the count and sets the bump result to the ten-coin brick's (`Temp_Var6 = $17`), whose result is
  `$60`: `Bounce_TileReplacements` (prg001) entry 6, `CHNGTILE_TOBRICKCOIN`, which puts `TILEA_BRICKCOIN` back
  (`OneTile_ChangeToTile`, prg029). Otherwise the result is the tile's own, and `$6B`'s is `$20`, the empty block.
  So after its first hit a ten-coin brick is a one-coin brick kept alive by the run. The bounce sprite of result 6 is
  the brick (`BounceBlock_Tile` `$75`).
- **The timer** (`$0516`) is one of the eight counters `Player_DoGameplay` decrements once a frame (the
  `Event_Countdown,X` loop, prg008). Nothing else changes it.
- **Count**: it is decremented on the first hit too and the block is kept until it goes negative, so the original
  allows 11 coins when every hit lands within the 200 frames. The port takes `numberOfCoins` as the exact maximum.
- **Not ported**: the ID is per column, so a one-coin brick in the running block's column is kept alive too. The port
  tracks the run by block.
