<!-- Strategy: dynamic / self-driven entities (items, enemies, projectiles) / The first enemy landed: `Goomba` — a *placed* entity, not a dispensed one (added 2026-09) -->
### Off-screen lifecycle: delete and respawn, as `Object_DeleteOffScreen` does (SMB3-3)
The ROM streams enemies, and so does this port. Before SMB3-3 every placed instance lived for the
whole level and froze when it left a 2-tile activation window. That has been replaced by the ROM's
model, with the ROM's thresholds:

- **Placements outlive instances.** `EnemySpawner.spawn()` only *reads* the NPC layer into
  `EnemyPlacement`s (the ROM's `Level_Objects` + bit 7 of `Level_ObjectsSpawned`). Nothing is
  instantiated at setup.
- **Opening screen.** The first `ActiveObjectGrid.spawnEnemiesComingIntoView()` (run by `GameEngine`
  every tick, before the managers) is the ROM's start-of-level pass (prg005 `PRG005_BF49`): it spawns
  every unspawned placement whose column lies from 32 px left of the screen to 16 px right of it, and
  leaves `Scroll_LastDir` at "left".
- **Look-ahead column, every tick.** After that, `Level_ObjectsSpawnByScroll` looks at ONE column only:
  16 px past the screen's right edge if the screen last moved right, 32 px past the left edge if it
  last moved left (`LOSBS_LookAhead`). Every unspawned placement in that column spawns. Only the column
  counts, whatever the row. The check runs even while the screen holds still, so a placement released
  while it sits in the look-ahead column spawns again at once. One released anywhere else waits until
  the scroll brings the look-ahead onto its column.
- **Delete off screen.** `EnemyMotionManager.update` deletes a live enemy, before its tick, once its X is
  `<= screen left - 48` or `> screen right + 32` (`PRG000_D3CC`), and **releases** its placement
  (`Object_SetDeadAndNotSpawned`). In a non-vertical level the ROM's test is X only, so an enemy above
  or below the screen keeps running. There is no separate level-edge rule: at a level's edge the camera
  is clamped, and this same test removes an enemy that walks out of the level sideways.
- **Fallen out of the level.** Also before the tick: `Y >= 512` (`Objects_YHi >= 2`) deletes a live enemy
  and releases its placement (`Object_Delete`), or retires a defeated one (`Object_FallAndDelete`). A
  non-vertical SMB3 level is at most 27 rows (432 px), so the line is always below it; for a taller
  authored level the line drops to the level's bottom edge (`ActiveLevelObject.hasFallenBelowTheLevel`).
- **The dead stay dead.** A defeated enemy (`EnemyLevelObject.isDefeated()`: squashed, tail-struck,
  shell-killed) is exempt from the off-screen deletion and plays its death out wherever it is; when it
  ends, the placement is **retired** (stays spawned). This is `ObjState_Squashed` / `ObjState_Killed` →
  `Object_SetDeadEmpty`, which never clears the bit. Carried shells are exempt too (`ObjState_Held`).
- **Slot hand-over.** The Para-Goomba's Goomba inherits its placement (`handOverPlacement`), because the
  ROM rewrites `Level_ObjectID` and leaves `Objects_SpawnIdx` alone. If that Goomba leaves the screen
  alive, a Para-Goomba comes back.

The right-hand thresholds are measured from the screen's right edge rather than as `Horz_Scroll + $110`
/ `+ $120`, which is identical at the NES's 256 px and keeps a wider window from spawning in view.
`Scroll_LastDir` is taken from the camera's own movement; the ROM sets it in `Player_DoScrolling` even on
a frame where the clamp then holds the screen still, a difference that only matters at the level's ends.

Not ported: the one-spawn-per-call limit and the five general object slots (`PRG005_B911`), the
`Counter_1` throttle that tests each side of the delete only every fourth frame, the narrow
`Objects_UseShortHTest` variant, and vertical levels. One timing difference remains: the ROM keeps
spawning and deleting while `Player_HaltGame` is set (the spawn call precedes the halt check at
prg000:1835), where this port freezes the whole pipeline. With no slot limit and no throttle that is not
observable here (see the SMB3-3 bug-fix note).

A freshly spawned instance gets the ROM's init frame (`ObjState_Initializing`): on its first tick it only
runs `spawnIntoScene()` and moves from the next. The Para-Goomba's Goomba has none
(`EnemyLevelObject.hasAdoptedASlot()`), because the ROM only rewrites `Level_ObjectID`.

The lifecycle is pinned by `EnemyMotionManagerTest` (the manager's decisions) and `EnemySpawnerTest`
(the placements).

Since SMB3-14 the level's bottom edge is open to the terrain queries (see "The level's bottom is open"
below), so a live walker that walks into a pit really does fall out of the level and is deleted by this
rule, with its placement released.
