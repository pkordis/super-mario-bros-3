<!-- World map runtime -->
## 8. Map objects (SMB3-108)

What a map object is and how one is made is in `kb/world-map-editor.md`, section 17.

- **Loading.** `buildWorldMap` builds the `WorldMapScene` node, attaches it and calls `WorldMapObjectLoader.load`: it
  resets the `WorldMapObjectAnimator` family, finds every cell of Decorations, Paths and Levels and Active Map Objects
  whose tile has a map object record of a known type (`WorldMapObjectService.findAllByTiles`; an unknown type is
  logged and skipped), adds a `WorldMapObject` (cell, type, the layer it was found on) to the animator of its type
  (`Animator.Registry.findSuitableWorldMapObjectAnimator`), and registers every map animator with the layer
  geometries of the node (found by the layer names, Background left out) and the map's dimensions, which paints frame 0.
  Background is never read. Coming back from a level builds the map again, so the animation restarts.
- **Ticking.** `GameEngine.simpleUpdate` calls `update()` on every `WorldMapObjectAnimator` on each `WORLD_MAP` tick. The
  map animators are not `MotionManager`s, so the level scene never ticks or resets them, and the map build never
  touches the level animators.
- **The animators.** `game.object.SingleTiledObjectAnimator` holds what the level scene and the map share: the
  population, painting a 16 x 16 frame into the cell of a baked layer texture (row 0 is the bottom of the layer), frame
  cycling at the animator's own ticks per frame, pause and resume per cell, freeze and reset. On top of it,
  `game.object.level.LevelSceneObjectAnimatorSingleTiled` paints into the interactive objects layer, and
  `game.object.map.WorldMapObjectAnimator` paints each object into the layer it sits on. Each concrete map animator is a
  singleton naming its types, frames and ticks per frame, like the level ones.
- **Dancing Bush** (`DANCING_BUSH`, stored as `MAP_BUSH_TREE` on Decorations): `DancingBushAnimator`, 4 frames
  (`sprites/map/bush/dancing/frame_0..3.png`) at 18 ticks a frame.

### The original's map animation

`Map_DoAnimations` (prg011, called from prg030 while the map runs): every animated map background tile shares one
4-frame cycle, made by switching the background pattern page `PatTable_BankSel` through `Map_AnimCHRROM` =
`$14, $70, $72, $74`. `World_Map_AnimT` counts down from `Map_AnimSpeeds[world * 4 + frame]` and the frame moves on
when it goes below 0, so a frame shows for the value + 1 ticks: W1 18, W2 32, W3 24, W4 24, W6 12, W7 30, W8 16,
W9 21. World 5 does not animate (frame 0 always), nor does World 8's last screen (Bowser's castle), and World 3 runs
2 of the 4 frames, picked by `World3_Bridge` (the draw bridges are part of its animation). This project gives each
map object animator its own speed instead; the Dancing Bush uses World 1's. Per-world speeds and the World 3 and 5
cases are not built.

Animated map tiles in `smb3.asm`: `TILE_DANCINGBUSH = $B4`, `TILE_DANCINGPALM = $BB` (World 2),
`TILE_DANCINGFLOWER = $BD`. The palm and the flower are later tickets, one animator each.

### Tests

`WorldMapObjectAnimatorTest` (the Dancing Bush's frames and speed, frame 0 on registering in the object's cell and
layer only, the cycle and its loop, a paused cell, a freeze, a reset, a type not played), `WorldMapObjectLoaderTest`
(the objects of every layer but Background, unknown records and empty cells skipped, the reset, the hand-over and the
registration with the layer geometries). The level side of the shared animator stays covered by
`PowerSwitchSubstitutionWhileHaltedTest`, `NoteBlockAnimatorTest` and the block bounce tests.
