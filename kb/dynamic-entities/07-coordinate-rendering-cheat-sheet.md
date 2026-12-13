<!-- Strategy: dynamic / self-driven entities (items, enemies, projectiles) -->
## Coordinate / rendering cheat-sheet (already solved in SuperLeaf)
- Sprite-pixel space: `TILE_SPRITE_SIZE = 16`, top-left origin, Y down. Store `pxX/pxY` as double.
- 4.4 FP velocity -> px: multiply by `1/16`. Apply `pxX += xVelFp/16`, `pxY += yVelFp/16`.
- World mapping (jME quad is bottom-left origin): `worldX = px/16`;
  `worldY = (rows-1) - pyPixels/16`; `z ~ 0.06` (FOREGROUND = 0.1, behind player).
- Left/right mirror (sprites authored facing LEFT): flip like the player animators —
  material `FaceCullMode.Off`, geometry `setLocalScale(-1,1,1)`, translate x by `+quadWidth`.
- Spawn Y offset from a bumped block (up-hit, `Player_BounceDir = 1`): leaf top-left =
  block top edge `- 14px` (dasm: bump-handler `-1` [`Var2 != 0`] + `ObjInit_SuperLeaf` `-13`).
  Emerges from the block's TOP, not inside its cell.
- Player hitbox AABB (sprite-px): `LevelScenePlayer.getObjectCollisionBounds()` ports `Player_BoundBox`
  (prg000:5190). Large standing: X `[x+3, x+13)`, Y `[y+5, y+30)`. Small or ducking: X `[x+4, x+12)`,
  Y `[y+17, y+30)`. Half-open, with the ROM's literal extents (see the SMB3-15 note under the mushroom
  for what that means against the ROM's inclusive `ObjectObject_Intersect`).
