<!-- Note block (SMB3-82) -->
## 6. Two bounces at once (not ported)

The original runs a block bounce as an object, and only object slots 6 and 7 (and the two `Level_BlkBump` queue
entries) can hold one, so **at most two blocks bounce at the same time**. `LATP_HandleSpecialBounceTiles`
(prg008:5087-5120) refuses a hit when:

1. `Player_Bounce` is still set: a second bump on the same step, before the bounce object took the first;
2. both slots (or both queue entries) are busy: a third block hit while two bounce;
3. the power-up in slot 5 is still rising out of its block (`Objects_Timer` running, `PowerUp_DoRaise`,
   prg001:1806) and the hit is in the same tile column.

A refused hit does nothing at all: no bounce, no item, no bump sound, no push. The block is just a ceiling or a floor.

Effects on play (read from the code, not checked in play):

- **Straddling two note blocks.** The first foot's block bounces; the second foot is refused on that step by (1),
  then succeeds on the next one (the first cell is sky by then, the second still a note block). Two bounces, one step
  apart, both drive the player: slot 6 runs after slot 7 in the loop, so its velocity wins, and the player is launched
  twice, on consecutive steps. The port starts no second bounce while a ride is on (§1), so the player stands on the
  second block while the first sinks and is launched once.
- **A third block** in quick succession (a shell or a tail through a row of blocks) does not react while two bounce.
  The port bounces any number of blocks at once.
- **The column lock**: a block above or below a rising mushroom cannot be hit until the mushroom is out. The port has
  no such lock.

The same block can never bounce twice at once in either: its cell holds CLEAR or sky while it bounces, neither of which
is a bump block.
