<!-- Note block (SMB3-82) -->
## 2. Bounce timeline

Shared by every `BlockBounceAnimation` (brick, empty block, note block, wood block). Tick 1 is the motion managers'
update on the engine step of the hit, L; the player's update runs before the managers on every step, as in the
original. Heights are for a bounce up; a sinking note block runs them negated, and a wood block bumped from the side
runs them on X (`BlockBounceAnimation.getDirection()`, `kb/wood-block.md`).

| Tick | Step | Block height (px) | Rider's DY set | Original |
|---|---|---|---|---|
| 1 | L | 0 | 0 | `ObjInit_BounceDU` |
| 2 | L+1 | 0 | +4 | position 10 |
| 3 … 10 | L+2 … L+9 | 4, 7, 9, 10, 10, 9, 7, 4 | +3, +2, +1, 0, −1, −2, −3, −4 | positions 9 … 2 |
| 11 | L+10 | 0, back in place; the ride ends | −4 | position 1 |
| 12 | L+11 | the bounce ends, the tile is restored | launch: −3.5, or −7.0 boosted | position 0 |

- The player moves on step L+k by the DY set on tick k, the block on tick k+1 by the same amount, so the rider stays on
  the block and ends 4 px above it before the launch (as in the original).
- **Knocking** lasts all of steps L … L+11: a bounce that ends on tick 12 stays listed until the managers'
  `postCollision`, so `isBlockBumpActiveAt` answers the same whatever order the managers update in. In the original the
  grid holds `TILEA_BLOCKBUMP_CLEAR` from the hit until the restore at the end of step L+11, and the enemies (object
  slots 0-4) always run after the bounce objects (slots 6 and 7).
- Before SMB3-82 the bounce had no still first tick and ended on its tenth, two steps short.
