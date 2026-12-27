## Buzzy Beetle - `OBJ_BUZZYBEATLE = $70` and `OBJ_TWIRLINGBUZZY = $68` (SMB3-132, 2026-12)

`BuzzyBeetle` (`game/object/level/enemy/buzzybeetle`) is one enemy with two modes; the original has two objects. The
mode comes from the placement: a solid tile right above the stamp makes it a ceiling walker. Stamp type
`EnemyType.BUZZY_BEETLE`, level object type `LevelObjectTypeMultiTiled.BUZZY_BEETLE`, mode `BuzzyBeetleMode.NORMAL`.

### The shared shell base

The shell is no longer the Koopa's own. `game/object/level/enemy/shellbearing/base` holds:

- `ShellBearingEnemyBody`: facing, the walk step, gravity, resting, the walker's draw (mirror, and the vertical flip
  with a one-tile lift when `isWalkingUpsideDown()`).
- `ShellBearingEnemyCapabilities`: everything the shell does (enter, wake, rest, bounce, carry, kick, roll, the kills
  it deals and takes) and the answers to contact that the troopa used to own (stomp, tail, block bump below, hurt).
- `ShellBearingEnemy`: the shell's draw (quad, jitter, upside-down lift, carried depth), with two hooks:
  `getShellDropPixels()` and `positionShellDetails(shellOffset)`.

`KoopaTroopaBody` adds the head bob, `KoopaTroopaShellCapabilities` is the base on the Koopa body, and
`KoopaTroopaFamilyEnemy` adds the waking feet through `positionShellDetails`. The state enum is
`ShellBearingEnemyState` (was `KoopaTroopaState`). The Koopa Troopa and Paratroopa behave exactly as before.

### Ground mode

The green Koopa Troopa's handlers (prg004.asm:3753, :4001): walk speed 8 with the slope variants, wall turn, no ledge
guard, the same walk clock, the same shell, kick, carry, roll and wake-up. Bound box 1, as the Koopa (the request asked
for a smaller one; the original has none). It bounces off other enemies.

- **Fire immune** in every state (`isFireImmune`, prg000.asm:402/410 `OAT_FIREIMMUNITY`, checked at prg007.asm:1376):
  the fireball poofs.
- **Drawing** (`GroundTroop_DrawNormal`, prg004.asm:4277): a 16 x 16 sprite, no head tile and no walk bob. The shell
  has no waking feet, and the right way up it is drawn one pixel lower (prg000.asm:2309-2323). Upside down it is not.
- **Roll**: the spin table is the troopa's, frames 4, 6, 5, 6 mirrored (prg000.asm:2709-2710). For the Buzzy frame 5 is
  the resting shell, so the roll's first beat is not the resting picture, unlike the troopa's.

### Ceiling mode (`ObjInit_Twirling` prg003.asm:1036, `ObjNorm_TwirlingShell` :1061)

- **Placement** (`takeUpPlacement`, from `spawnIntoScene`): it faces the closest player. If the tile holding the pixel
  just above its top centre is wall-or-ceiling solid, it hangs: `upsideDown`, one pixel up (its top pixel is then in
  the ceiling tile, where the head probe reads it), Y velocity -1, which never moves it.
- **Per tick**, in the original's order (`tickOnTheCeiling`):
  1. The tile above its centre, the one it hangs from, being bumped knocks it off dead: X 8 away from the player,
     Y -48, upside down, 100 points (`Object_HandleBumpUnderneath`, prg000.asm:3602-3637; the head probe is used
     because its Y velocity is negative, prg000.asm:1335-1346).
  2. Frame 0 or 1 from bit 3 of the level's frame counter, half the ground walker's pace.
  3. Step 8 in its facing; a wall ahead stops the step and turns it at the end of the tick.
  4. No ceiling above its centre: the first tick turns it and steps it back; a second tick in a row drops it.
  5. The closest player's X within -48..+47 pixels of its own drops it. The height is never checked (the request
     said Y; the original reads X only).
- **The drop**: it becomes a kicked shell, upside down, X velocity 0. Falling, it hurts the player and kills what it
  meets. Landing with X 0 launches it toward the player at 24, as any kicked shell.
- **Contact on the ceiling**: no bouncing off other enemies. A stomp shells it as on the ground (the original changes
  it to `$70` first, prg003.asm:1071-1074), and the shell keeps the vertical flip. The tail, a kicked shell or a
  carried one kill it outright (no `OA3_DIESHELLED`, prg000.asm:5997): flipped, falling, 100 points for the tail.
- Leaving `NORMAL` clears the ceiling mode (`BuzzyBeetle.setState`), so a woken shell walks on the ground.
- No ceiling slopes, as in the original (prg000.asm:1067).

### The editor

`EnemyType.hangsFromCeilings()` (Buzzy Beetle only). `EnemyStampCapabilities.isDrawnUpsideDown` flips a placed stamp
and the hover preview vertically when the cell holding the pixel above the placement's top centre is solid. Only the
interactive objects layer and, under it, the static environment are looked at (decorations never count), and the
topmost tile of the two decides, as in the game. `LevelObjectService.isSolid(tile)` says what is solid:

- a tile standing for a single-tiled object: `LevelObjectTypeSingleTiled.isSolid()` (the solid dummy objects
  `SOLID_OBJECT` and `WALL_SPIKE`, and every block except `PRESSED_SWITCH_BLOCK` and `NOTE_BLOCK_WARP`), and not
  flagged `invisible`. Coins and the other rewards, and lava, are not solid;
- any other tile: its type's category is `COLLIDING` (the dummy solid terrain, pipes, ramps), as the collision grid
  falls back to.

The game decides with the collision grid's `isWallOrCeilingSolidTile` on the same cell, which gives the same answer
for every placed tile. The world map never flips.

### Tests

`BuzzyBeetleTest` (both modes, the drop range edges, the drop and roll, bump, stomp, tail and shell kills, drawing
offsets), `BuzzyBeetleAnimatorAssetsTest`, `EnemyStampUpsideDownTest`. The Koopa tests cover the refactor.

### Not done

Spiny (`$71`) and the twirling Spiny (`$69`), which share the ceiling handler; the Para-Beetle (`$9F`).
