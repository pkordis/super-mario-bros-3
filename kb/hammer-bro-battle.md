# Hammer Bro battle - Knowledge Base (SMB3-142)

A level scene of type `LevelType.HAMMER_BRO` ("Hammer bro" in the Save Scene window's type dropdown) is a battle:
once no brother is left, its treasure boxes drop in, and the level completes after the last box's item is given.
The brothers are in `kb/throwing-brothers.md`; how a map brother starts a battle is in `kb/world-map-runtime.md`,
section 9, and the variants that change the scene in `kb/world-map-editor.md`, section 19.

Velocities are in 16ths of a pixel per tick.

## The scene

`GameEngine.createLevelSceneContext` builds `game.level.hammerbro.HammerBroLevelScene` for the type. It finds the
treasure box markers when the scene is set up, ticks a `HammerBroBattle` on the ticks gameplay runs
(`tickGameplay`), and draws each box as a 16 x 16 quad (the box's picture, or the item's inventory picture,
`InventoryItemService.findPicture`) over the scene. It is the boxes' `TreasureBoxSurroundings`: the ground is the
collision grid's, a player touches when `getObjectCollisionBounds` meets the box's touch box, the puff is
`PoofMotionManager.spawnStruckProjectilePuff` (the 31-tick one-shot), the clock stops with `PlayerTimer.pause`, and a
grant adds the item to the inventory (`Inventory.add`, over the last item when full) when it is onboarded
(`InventoryItemService.isOnboarded`), else nothing.

The music and the time are the scene's and the Level's, as for any level (the original's battles play
`LEVEL5_BGM_BATTLE`, `MusicTrack.HAMMER_BROS`, with a time of 200).

## The battle's end

`HammerBroBattle`:

- **Brothers left:** `ActiveObjectGrid.countUnbeatenPlacedEnemies(ThrowingBrotherFamilyEnemy.class)`
  (`EnemySpawner`): every placement of a type built as a throwing brother that is not spawned yet, or spawned and
  released (it spawns again), or whose live enemy is not defeated. A brother knocked off or stomped is defeated at
  once; one that leaves the screen and is released still counts, since he comes back.
- **The drop:** on the first tick the count is 0 (the very first tick of a scene with no brother), every marker makes
  its box, once.
- **The end:** when every box has given its item (at once when there is no marker), the level completes
  `END_WAIT_TICKS` (96) ticks later: `LevelCompletedEvent` with the identity of the player who took the last box, or
  the player's when there was none (`HammerBroLevelScene.complete`). Back on the map the brother's Level is cleared.
- **Tests:** `HammerBroBattleTest`, and `EnemySpawnerTest.countsTheUnbeatenPlacedEnemiesOfAKind`.

## The marker

`LevelObjectTypeSingleTiled.TREASURE_BOX` ("Treasure Box", group "Markers"), `game.level.hammerbro.TreasureBoxMarker`:
a custom single-tiled level object (Create Custom Level Object, Single-Tiled) painted on Interactive Objects where the
box starts. Its picture is `sprites/object/treasure_box/{variant}/treasure_box.png`. In the game it is neither
drawn nor touched: not collidable, passable, not solid (`isSolid`), and `isShownInTheGame` is `false`, so
`StaticEnvironmentCollisionGrid.eraseHiddenObjects` clears its cell from the baked layer when the scene starts.

- **`data.reward`:** an `ItemType` by name, the item the box gives. Creating the object refuses a reward that is not an
  onboarded inventory item and names the ones allowed (`LevelObjectCreation`, "Invalid Type"). The data is otherwise
  edited as any custom data; a marker whose reward is missing or not an inventory item still gives a box that opens
  and gives nothing.

## The treasure box

`game.level.hammerbro.TreasureBox`, phases `APPEARING`, `WAITING`, `RISING`, `SHOWING`, `GRANTED`:

1. **Appearing:** 31 ticks unseen. With 24 left the puff and the poof sound (`TANOOKI`).
2. **Waiting:** it falls with the objects' gravity (+3 a tick, at most 64). It lands on a floor tile under its center
   that it is less than 4 px into, aligned to the tile; a landing at speed v bounces it up at v / 4 (after the
   gravity of that tick) when that is 3 or more, else it rests. A player touching its 13 x 8 box at (1, 2) opens it:
   `POWER_UP_BLOCK` (the rise sound), the clock stops, a second puff, and Y speed -48.
3. **Rising:** drawn as its item; it moves, then its Y speed goes up by 1, for 48 ticks: 73.5 px up.
4. **Showing:** a 112-tick timer, counted down each tick; the item is hidden while `timer & 12` is 0 (4 ticks in 16).
   On the tick the timer reaches 1 the item is given and the box is gone.

Several boxes run side by side; each is collected on its own. Tests: `TreasureBoxTest`.

## Sprites

`sprites/object/treasure_box/0/treasure_box.png` (16 x 16): patterns `AB AD` of CHR bank 5 (`ObjP52` frame 0, prg003;
`OPTS_SETPT5 | $05`), sprite palette 3 of the levels' first object row, `$0F $36 $27`:
`extract_chr_sprite.py --bank 5 --first-pattern 80 --layout "AB AD" --colours 0F 36 27`.

## Research

- `LevelEvent_TreasureBox` (prg005:5836): waits until no object (but the giant block controller) and no special
  object is left, then spawns `OBJ_TREASUREBOX` at Y $170, X 48 or 192 px into the screen by the player's side; after
  the grant, `LevelEvent_Cnt = $60` and the exit to the map as a clear (`Map_ReturnStatus = 0`).
- `ObjInit_TreasureBox` / `ObjNorm_TreasureBox` / `TreasureBox_Poof` (prg003:463-628): `Objects_Timer = $1F`, the
  puff and `SND_LEVELPOOF` at $18; `Object_DoMoveBounceConveyor` (prg003:1820) for the fall and bounce; `Object_HitTest`
  with `OAT_BOUNDBOX01` (prg000 `Object_BoundBox` entry 1: 13 x 8 at (1, 2)); on touch `SND_LEVELRISE`,
  `Level_TimerEn`, Y speed -$30; the rise adds 1 a tick until the speed is no longer negative; then `Timer2 = $70`,
  `SND_MAPBONUSAPPEAR` (no file in the project), the flash `Timer2 & $0C`, and at `Timer2 == 1` `Player_GetItem` and
  the box removed.
- The item of the original box is the map object's (`Map_Objects_Itm` -> `Level_TreasureItem`, prg011:3912).

## Decisions

- By request, the boxes wait for the brothers only (not every enemy and projectile), there may be any number of them,
  each starts at its marker, and the item is the marker's.
- The item goes straight into the inventory, as the original's `Player_GetItem`, without the Toad House's panel and
  flight.
