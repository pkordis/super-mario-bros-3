<!-- Strategy: dynamic / self-driven entities (items, enemies, projectiles) / Kicking, and the rolling shell (SMB3-10, 2026-10) -->
### `Level_ObjCalcXDiffs` returns "is the player to the RIGHT", and three tables read it

`prg000.asm:6447` — `Y = 0` when `Player_X >= Objects_X`. Getting this backwards silently inverts three
things at once, so it is worth stating what each table does with it:

| table | `Y = 0` (player right of object) | reads as |
|---|---|---|
| `PlayerKickFlipBits = {$00, $40}` | `$00` = **face left** | the player turns *towards* the object |
| `ObjectKickXVelMoving = {-$30, $30}` | `-$30` = kick left | the object is sent *away* from the player |
| `ObjKickXvel = {$18, -$18}` | `+$18` = roll right | the stalled roll comes **back at** the player |

Note the third disagrees with the other two in direction, and that is not a transcription error: a kicked
object that lands with no horizontal speed rolls *toward* the player's side. It is why a shell you
stopped comes back at you.

`Player_FlipBits` is `$00` facing **left** and `SPR_HFLIP` facing right (`prg008.asm:492` says so in a
comment). The project's art is authored facing left too, so the two agree.
