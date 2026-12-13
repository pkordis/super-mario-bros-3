<!-- Strategy: dynamic / self-driven entities (items, enemies, projectiles) / Kicking, and the rolling shell (SMB3-10, 2026-10) -->
### No `KickableLevelObject`, and the ROM is the reason

Three entry points, one routine. Releasing B falls through `ObjState_Held` into `Player_KickObject`
(`prg000.asm:2817-2819`); a body contact with B *not* held jumps to the same label from
`Object_HoldKickOrHurtPlayer` (`:4053-4059`); and a stomp on a shelled object calls it outright
(`:3923`). The ROM has no attribute distinguishing kickable from carriable, so kickability is a property
of `CarriableLevelObject` rather than a sibling interface. The moment a type needs one without the other
is the moment to split them.
