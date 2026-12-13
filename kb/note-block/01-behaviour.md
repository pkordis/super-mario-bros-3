<!-- Note block (SMB3-82) -->
## 1. Behaviour

### Struck from below or from the side

- Head hit: the block bounces **up** (`BlockBounceAnimation`, §2) and the bump sound is the head hit's own `BLOCK`
  (`LevelScenePlayer`, on `isHitCeiling()`). Small and big players alike: no reward, no break, no `EmptyBlock`.
- **The push.** Every block that bounces because the player's head or tail struck it pushes the player:
  `LevelScenePlayerMoveCapable.bounceOffBumpedBlock()` sets DY = **+2.0** and takes a grounded player off the ground.
  That is the note block, any reward block (? blocks, reward bricks, switch spawners) and a brick a small player bumps
  (`BreakableBrickCapabilities.hitBrickFromBelow`, which a P-Switch coin also uses). A brick that breaks pushes nobody,
  and a plain solid ceiling still gives the ceiling's 1/16. On the ground, a tail's push is a 2 px drop that lands on
  the next tick.
- **Kicked objects** have their own dispatch: `StaticEnvironmentCollisionGrid.resolveKickedObjectStrike` →
  `LevelObject.onKickedObjectStrike`, which defaults to `onTailAttack`. `Block` answers both through
  `strikeFromTheSide`, and only the tail adds the push. The shell turns around because it hit a wall.
- Tail and shell bounces of the note block play `BLOCK` (a shell plays `BLOCK` itself as well; playing it twice on one
  tick only restarts it).
- While it bounces up, `isBlockBumpActiveAt` is true for its cell, so Koopa Troopas, Para-Troopas and mushrooms on
  top are knocked exactly as by a ? block: Goombas and Para-Goombas die, Koopa Troopas (kicked shells too) flip
  into a shell, the hopping Para-Troopa loses its wings, mushrooms hop, and a player standing on it is thrown up.
  See `kb/dynamic-entities.md`, "Who reacts to a block bump".
- It stays a note block during a P-Switch: `Block.isCoinSubstituted()` is true only for `BRICK_BLOCK_NO_REWARD`.

### Landed on (the ride)

- `Block.onCollisionFromAbove` → `NoteBlockBounceMotionManager.spawnBounceDown`: the player is marked riding and
  airborne (`fall()`), `BLOCK` plays. The ride and launch follow §2.
- **Boost window:** a *new* jump press on the player's ticks L+1 … L+10 (10 ticks, 167 ms). A press on tick L is
  handled before the landing, so it is an ordinary mid-air press; from tick L+11 a press is ordinary again (the ride
  ends when the block is back in place, a tick before the launch). Holding the button never counts.
  `LevelScenePlayerMoveCapable.handleVerticalMovement` turns the press into `PlayerRuntimeState.noteBlockBoosted` and
  does not jump or wag the tail with it.
- **Heavy rise:** the launch sets `PlayerRuntimeState.slowGravityBlocked`; while it is set the jump button does not
  give the slow gravity, and it is cleared on the first airborne tick with DY ≥ −2. Rise without the button's help:
  about 21 px for −3.5, about 82 px (5 tiles) for −7.0.
- X velocity and the P-meter are untouched.
- **Passing into the block:** while it sinks, `Block.isPassableForPlayers()` is true, and
  `StaticEnvironmentCollisionGrid.isSolidPixelForPlayer` treats the cell as empty for players only. Enemies and power-ups
  still see solid ground (`isGroundSolidTile` / `isWallOrCeilingSolidTile` read `isCollidable()` only). The original
  turns the cell into sky for everyone (§5); the erased tile already shows the AIR layer, so only collision needed a
  stand-in.
- One bounce per block: a landing or strike while the block bounces does nothing, and a player already riding one note
  block does not start a second (`Block.onCollisionFromAbove` guards; §6 has what the original does instead).
- Sides: a plain wall.
- Restarting the level (`reset()`) drops the bounces and ends any ride without a launch.
