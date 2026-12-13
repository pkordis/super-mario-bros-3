<!-- Strategy: dynamic / self-driven entities (items, enemies, projectiles) / Para-Goomba — `OBJ_PARAGOOMBA = $73` (SMB3-4, 2026-10) -->
### Deliberately not ported

- `Object_DeleteOffScreen`, which opens the handler — left to the central enemy expiry (SMB3-3). Only the
  fall-off-the-level expiry the Goomba already has is kept.
- `Object_HandleBumpUnderneath`, which closes it, was left out here; its block-bump half was ported in SMB3-82
  ("Who reacts to a block bump", at the end of this document). Its tail call into `Player_HitEnemy` is very much
  ported — that is the engine's collision pass, and the section above depends on where it sits.
- `OBJ_PARAGOOMBAWITHMICROS = $74`, the Micro-Goomba bomber. It shares this body draw and box but has its
  own handler `ObjNorm_ParaGoombaBomber`; the class is left open to it and it is **not** implemented.
