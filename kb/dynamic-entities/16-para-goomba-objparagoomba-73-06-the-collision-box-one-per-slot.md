<!-- Strategy: dynamic / self-driven entities (items, enemies, projectiles) / Para-Goomba — `OBJ_PARAGOOMBA = $73` (SMB3-4, 2026-10) -->
### The collision box — one per slot, and the wings are not in it

Worth stating flatly, because the wings make it look otherwise: **an SMB3 object has exactly one
bounding box, chosen by object ID from a constant table, and nothing that is merely drawn contributes to
it.**

- `Object_CalcBoundBox` (`prg000.asm:5435`) masks `Object_AttrFlags[ID]` for the box index and reads
  `Object_BoundBox` (`:277`). `$73` is `OAT_BOUNDBOX01` with no other flag (`:413`) — row 1,
  `left +1 / width 13 / top +2 / height 8`, byte-identical to `$72`'s. The Y pair is *(top offset,
  height)*, not the "Bot Top" the table's comment suggests: `ObjectObject_Intersect` (`:5523`) uses the
  second byte of each pair as an extent in a difference comparison, exactly as it does the X width.
- That one box serves **every** interaction: the player's body (`Object_HitTest` @ PRG000_D836, against
  `Player_BoundBox` = `3/10/5/25` for large standing), the tail (`Object_RespondToTailAttack`), left/right
  bouncers, and object-to-object (`Object_CalcBoundBox2`). There is no second box, no per-part box, and no
  wing box.
- `ParaGoomba_Draw` (`prg004.asm:3129`) is pure OAM: it reads the body's two sprite slots, writes two more
  at `bodyY - 10` and `bodyX - 2` / `bodyX + 8 + 2`, sets their attributes, and picks pattern `$CD` or
  `$CF` off `Var3 & $08`. It never touches a box, a hit test or a state.

So the hittable area is the **top 8 px of the 16x16 body** — the body's own lower 6 px are outside it too
— while the drawn figure is ~26 px tall counting wings. That gap is the whole reason the tail feels like
it misses (see `kb/bug-fixes/tail-attack-swing-side.md`), and it is authentic.
