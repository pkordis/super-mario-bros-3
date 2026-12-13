<!-- Strategy: dynamic / self-driven entities (items, enemies, projectiles) / The first enemy landed: `Goomba` — a *placed* entity, not a dispensed one (added 2026-09) -->
### Bounds: `getImageResource()` moved off `ActiveLevelObject`
The `getBounds()` default used to derive the box from a single `ImageResource` — a reward-item
accident. An enemy has no single image (its frames live in mode bundles) and the ROM sizes object boxes
from the constant `Object_BoundBox` table anyway, independent of the frame drawn. So:
`ActiveLevelObject.getBounds()` is now abstract, `getImageResource()` + the sprite-derived default
moved down to `RewardLevelObject`, and `EnemyLevelObject` defaults `getBounds()` from
`DimensionsPixels getBoundsPixels()` (16×16 for a Goomba).
> **2026-10 (SMB3-15):** that accident was still live for the mushroom and the 1-Up, which inherited
> the sprite-sized box and could be collected through the block while rising. Every block power-up now
> overrides `getBounds()` with `RewardLevelObject.powerUpBoundsAt`. `Coin` keeps its own box.
