<!-- Strategy: dynamic / self-driven entities (items, enemies, projectiles) -->
## Player-vs-enemy collision & directional dispatch (added 2026-09)

Enemies now take part in player collision. Two pieces:

1. **Broadphase insertion.** `EnemyLevelObjectMotionManager.update()` inserts every live, on-screen
   enemy into `gameEngine.getActiveObjectGrid()` each tick (after `motionUpdate`, skipping expired /
   off-screen ones) — exactly as the reward managers do. The engine's per-tick order already supports
   it: `clear()` → managers `update()` (insert) → `resolveActiveObjectCollisions` → `postCollision`.

2. **Directional dispatch, opt-in.** `ActiveObjectGrid.resolveActiveObjectCollisions` still calls the
   undirected `onCollisionWith` on every intersecting object (rewards rely on it), and *additionally*,
   for objects that return `true` from the new `ActiveLevelObject.resolvesDirectionalPlayerCollision()`
   (only enemies), resolves the hit side and calls the matching `LevelObject` method — the active-object
   mirror of `StaticEnvironmentCollisionGrid`'s terrain dispatch:
   - **stomp** → `onCollisionFromAbove`: player descending (`getPosition().getDY() >= 0`) **and** its
     lower edge (`playerBounds.bottom()`) above the object's vertical midpoint.
   - **head-hit** → `onCollisionFromBelow`: player rising (`DY < 0`) with its top edge below midY.
   - **side** → `onPlayerOverlap`: anything else.

   **Opt-in, not blanket**, because rewards override directional methods for other reasons — a flipping
   `Coin`'s `onCollisionFromBelow` is guarded for the P-switch-brick case; broadcasting directional calls
   to every active object risks acting twice. Rewards leave `resolvesDirectionalPlayerCollision()` at its
   `false` default and keep receiving only `onCollisionWith`.

`Goomba.onCollisionFromAbove` defeats the Goomba (`setExpired(true)`; its manager detaches it next tick).
Deferred, as the rest of the enemy-hit port: the squashed sprite, the player's bounce, and the
side/underside **damage** paths (`Player_HitEnemy`'s hurt branch). Guarded by `ActiveObjectGridTest`
(4 directional cases + a non-opt-in reward case) and `GoombaWalkTest` (stomp defeats).


### Refinement: minimal-penetration side + minimum-overlap gate (2026-09)

The first cut decided the hit side by the enemy's vertical **midpoint** and fired `onCollisionFromAbove`
on the **first frame** the boxes touched. In play the stomp then triggered while the player still looked
a noticeable distance above the Goomba. Verified the boxes are not the cause: the Goomba art fills its
16×16 box exactly, and the shrunk-Mario sprite fills its 16×16 quad with feet at the quad bottom =
object-collision-box bottom (`getY()+32`) — box == sprite on both sides. So the trigger was firing at
~0px overlap.

`ActiveObjectGrid.dispatchDirectionalPlayerCollision` now:
- picks the side by the **least-overlapping axis** (minimum-translation): a hit counts as vertical only
  while X-overlap ≥ Y-overlap, so brushing a top corner while running into the side is a side hit
  (`onPlayerOverlap`), not a stomp;
- requires the leading edge to have overlapped by `DIRECTIONAL_HIT_MIN_OVERLAP_PIXELS` (**6px**, one
  shared constant — tune there, not per enemy) before dispatching `onCollisionFromAbove` /
  `onCollisionFromBelow`. A shallower/again-disagreeing hit dispatches nothing and waits for the next
  tick. This is "the collision from above evaluates to true when there's a small overlap," uniform for
  every enemy. `onCollisionWith` still fires on any contact (rewards unaffected).

Covered by `ActiveObjectGridTest`: stomp (8px, fires), shallow (3px, waits), from-below, side-hit,
non-opt-in reward.

### The stomp test

The current rule, which replaced the refinement above. `ActiveObjectGrid.dispatchDirectionalPlayerCollision` decides
the side of a player-enemy contact from the vertical positions alone; the horizontal axis is never consulted. Once the
boxes overlap, the only question is whether the player's Y sits at least 19 px (`STOMP_RANGE_PIXELS`) above the
enemy's stomp reference (`getStompReferenceTop`, the enemy's tracked Y):

- **From above** (`onCollisionFromAbove`), a stomp: within range and not rising (`DY >= 0`).
- Within range and rising: nothing. The player is leaving, most often on the bounce a stomp just gave.
- **From below** (`onCollisionFromBelow`): too deep for a stomp and rising.
- **Overlap** (`onPlayerOverlap`), the body hit: too deep and not rising.

Three contacts skip the test: a sliding player goes to `onSlidInto` (kb/slopes.md, "Sliding into enemies"), an enemy
that cannot be stomped goes to `onPlayerOverlap`, and so does a player on the ground meeting an enemy on the ground
(kb/slopes.md, "The player on the ground cannot stomp").

- The reference is `PlayerPosition`'s Y, not the hitbox top. The feet are at `Y + 32` for either size, so one
  constant serves large and small Mario (Y is near the hat when Super and about 16 px above the head when small).
  Measured from the hitbox top, the two sizes would stomp at different depths.
- The least-overlapping-axis test and the 6 px minimum sink depth of the refinement made a stomp harder the faster
  the player fell (a deeper vertical overlap demanded an equally deep horizontal one). A stomp only registered near
  the enemy's centre, and a player landing across two adjacent enemies stomped neither. Running into an enemy's side
  puts the feet level with the enemy's, far too deep for the 19 px range, so the vertical test covers the side hit.
- dasm (`PRG000_D218`, prg000:3769) uses 17 px for a pile-driver Micro-Goomba and a hopping Cheep Cheep, 8 px for a
  giant object and 19 px otherwise. Only the ordinary value is needed so far; it becomes a per-object property when a
  giant or a Micro-Goomba arrives.

---
