# Block: implementation notes

The reasoning behind `Block.java`, moved out of its Javadoc and comments so the class stays
short. Each section is named after the member it explains.

## The class

`public class Block implements AnimatableLevelObject, BreakableBrickCapabilities, RewardDispensingLevelObject`

A single-tile block, parameterized by its {@link LevelObjectType} into the flavours of block the game
distinguishes. They share the vast majority of their behaviour, so they live in one class:

<ul>
  <li><b>{@code QUESTION_BLOCK}</b> — reward block with the shimmering "?" look
      ({@link QuestionBlockAnimator}).</li>
  <li><b>{@code BRICK_BLOCK_WITH_REWARD}</b> — <em>identical</em> reward behaviour to the question
      block (dispense → become an {@link EmptyBlock} → bounce), but wearing the plain brick look
      and shimmer of the breakable brick ({@link BrickBlockAnimator}). A brick that contains an item
      never breaks — it spends its contents and turns solid, exactly like a "?" block. A coin brick with {@code numberOfCoins} stays a brick while
      coins are left and its run lasts; see {@code kb/coin-brick.md}.</li>
  <li><b>{@code BRICK_BLOCK_NO_REWARD}</b> — breakable brick: large Mario shatters it into four
      fragments; small Mario bounces it in place.</li>
  <li><b>{@code BRICK_SWITCH_BLOCK_SPAWNER} / {@code QUESTION_SWITCH_BLOCK_SPAWNER}</b> — reward
      blocks whose contents are a {@link SwitchBlock} (P-Switch). They behave exactly like a
      question block, except the "reward" is placed into the cell directly above instead of being
      launched (see {@link #onSwitchBlockDispensed}). The two differ only in the look they wear.</li>
  <li><b>{@code NOTE_BLOCK_NO_REWARD}</b> — note block: it bounces up whenever it is struck from below or from the
      side, and never breaks or empties. A player landing on it sinks with it and is launched back up
      ({@link NoteBlockBounceMotionManager}).</li>
  <li><b>{@code NOTE_BLOCK_WITH_REWARD}</b> — a note block that dispenses its reward the first time it is struck,
      above it when struck from below or from the side and below it when landed on, and is a plain note block from
      then on. See {@code kb/note-block.md}, "Reward note blocks".</li>
  <li><b>{@code NOTE_BLOCK_WARP}</b>: a note block hidden until the player's head or tail strikes it. A boosted
      launch off it takes the player up and out through its warp portal. See {@code kb/note-block.md}, "Warp note
      block".</li>
  <li><b>{@code WOOD_BLOCK_NO_REWARD} / {@code WOOD_BLOCK_WITH_REWARD}</b> — wood block: the player running into its
      side bumps it away and is pushed back; a tail or a kicked shell bumps it up. Its top and bottom are plain
      solid. The reward, if any, comes out of its top on the first bump. See {@code kb/wood-block.md}.</li>
</ul>

<p>The look/shimmer is selected by {@link #getAnimator()}, which resolves whichever animator declares
support for this block's {@link #type}; whether a hit dispenses a reward or breaks the block is
selected by {@link #hasReward()}, the note block aside. Both derive from {@link #blockType}, which is injected at
instantiation (see {@code LevelObjectRecordCapabilities#toLevelObject}).

<p>A reward block whose data says {@code invisible} is neither drawn nor solid until the player's head or tail
strikes it. See {@code kb/invisible-block.md}.

## onPlayerOverlap

`public void onPlayerOverlap(final LevelScenePlayer levelScenePlayer)`

While a P-Switch is active a breakable brick reads as a coin, so touching it collects it — a
consequence of the substitution, not a special case: the player's tile contact checks the tile it
just looked up, and that lookup already answers with the substituted coin.

<p>Collecting it leaves a background tile and records the hit so the brick does not come back:
it is gone permanently, not just for the window. No score is awarded, only the coin counter; the
handler adds nothing to the score, unlike a coin dispensed from a block.

## isCollidable

`public boolean isCollidable()`

While a P-Switch is active a breakable brick is a coin, and a coin is not solid: the player walks
and falls straight through it until the window closes.

<p>This is the read-time half of the P-Switch substitution: the level grid is never rewritten,
the tile lookup simply answers with a coin — with the coin's properties — for as long as the
P-Switch window is open, so nothing needs restoring when it expires. {@code BrickBlockAnimator}
is the other half, painting the coin.

@return {@code false} only for a breakable brick inside an active P-Switch window

## onSwitchBlockDispensed

`public void onSwitchBlockDispensed(final LevelScenePlayer levelScenePlayer)`

Places the P-Switch in the cell directly above this spawner.

<p>The spawner takes the hit tile's Y, aligns it to the tile grid and subtracts 16 — exactly one
row up — then places the P-Switch tile at that spot. Unlike a mushroom or a leaf, the switch is
<em>placed</em> as a tile rather than launched as a moving object, and the player's suit is never
consulted, so the spawn is independent of the player's size.

<p>The write is unconditional, so whatever occupied the cell above is replaced. Valid level data
always leaves that cell empty, since otherwise the switch would appear embedded in terrain.

<p>The switch appears in a puff of smoke, spawned in the same cell. It makes no sound of its own: what struck
the block (the player's head, a kicked shell) plays the bump, and that bump is the switch's sound.
