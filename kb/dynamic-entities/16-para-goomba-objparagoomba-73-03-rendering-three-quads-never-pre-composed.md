<!-- Strategy: dynamic / self-driven entities (items, enemies, projectiles) / Para-Goomba — `OBJ_PARAGOOMBA = $73` (SMB3-4, 2026-10) -->
### Rendering: three quads, never pre-composed

`ParaGoomba_Draw` is the Goomba body plus two hand-written sprites, so `ParaGoomba` owns three
geometries. **Do not bake body+wings into composed frames** — `Var3` and `Counter_1` run at different
and varying rates, so baked frames would fuse two clocks the ROM keeps apart.

- Two wing patterns only: `$CD` raised, `$CF` lowered, chosen by `Var3 & $08` (**set** = raised).
- Each wing is one 8x16 sprite, **10 px above** the body's sprite top and **2 px outward** from each of
  the body's two 8x16 halves: left at `bodyX - 2`, right at `bodyX + 8 + 2`.
- The wings sit at `depthBehindBody()`, just behind the Para-Goomba's own base depth, so they pass
  **behind** the body, as OAM slots 2/3 do behind 0/1. (Originally a global `Z_DEPTH_ENEMY_WING`, which
  let wings interleave with other enemies; fixed in SMB3-19.)
- The art ships all **four** wing files rather than two-plus-a-quad-flip, keeping `ParaGoombaAnimator`
  flip-free exactly as `GoombaAnimator` is. `ParaGoombaAnimatorAssetsTest` pins the mirror in pixels.
- `ParaGoomba` overrides `detach()`: the `ActiveLevelObject` default only knows about the body quad.
