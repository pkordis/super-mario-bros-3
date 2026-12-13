<!-- Strategy: dynamic / self-driven entities (items, enemies, projectiles) / Kicking, and the rolling shell (SMB3-10, 2026-10) -->
### The lethal pass is additive, and that is a design constraint not a preference

`ActiveObjectGrid.resolveKickedObjectKills()` sits **beside** `resolveObjectToObjectBumps()`. The ROM
keeps them apart too — the bump is `Object_BumpOffOthers`, called from the shared object loop for
everything, while the kill is inside the kicked state's own routine. A rolling shell is also not required
to `bouncesOffOtherObjects()`, so it would not even be in the bump pass's candidate set. The pass
re-reads `isKickedHazard()` per candidate, because two shells meeting kill each other and the striker can
stop being a hazard partway through its own list.
