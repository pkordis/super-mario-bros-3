<!-- Strategy: dynamic / self-driven entities (items, enemies, projectiles) / Kicking, and the rolling shell (SMB3-10, 2026-10) -->
### Two kicked shells meeting, and the one place the port simplifies the ROM

The ROM awards **crossed**: our shell's popup gets the *other's* tally at *our* position, and then our
tally at the *other's* position (`prg000.asm:2616-2637`, via `Score_Get100PlusPtsY`'s `TAX` from a stale
`Y`). Since `pendingScoreReward` holds one value per object, each shell here pays out its own accumulated
tally at its own position — same two awards, same two values, uncrossed.

Also dropped deliberately: `(X + Counter_1) >> 1`'s carry gates the object-to-object hit test to roughly
every other tick per slot (`:2634`). It is a CPU-budget trick that only ever delays a kill by a frame, and
porting it would make the chain non-deterministic for nothing.
