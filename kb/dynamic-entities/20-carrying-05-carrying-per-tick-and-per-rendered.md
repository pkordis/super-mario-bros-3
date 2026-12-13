<!-- Strategy: dynamic / self-driven entities (items, enemies, projectiles) / Carrying (SMB3-9) -->
### Carrying, per tick — and per *rendered frame*

The logical position and the sprite are updated at different rates, and conflating them is what makes a
held object visibly shake.

- **Logical position**: assigned once per simulation tick, in the object's own held routine, from the
  player's live position. This is what collision reads.
- **Sprite**: placed once per **rendered frame**, by the player's own visual step
  (`LevelScenePlayer.interpolateVisualPosition`), from the player's *interpolated* position.

The second is not optional. `GameEngine.simpleUpdate` runs the simulation at a fixed 60 Hz and then
re-places every player's node from `interpolateBetweenPreviousAndCurrent(alpha)` on every rendered
frame, so above 60 Hz the player slides smoothly between ticks. An object placed from the simulation
position lags its holder by up to a tick, which reads exactly as the shell shaking in Mario's hands.

Hence `CarriableLevelObject.carryAnchorFrom(player, x, y)` takes the position rather than reading it off
the player: the two callers hand it different answers on purpose. And `drawCarriedAt` places the sprite
without touching the logical position, so the renderer can never feed interpolated values into
collision. The held routine deliberately does **not** place the sprite — one owner, and it is the
player's visual step, which is what "update both at once" means here.

The scene-graph alternative — parenting the carried object's quad under the player's node — does not
work: `rebuildWithTexture` calls `node.detachAllChildren()` on every frame change, so anything attached
there is thrown away the next time the player's pose changes.
