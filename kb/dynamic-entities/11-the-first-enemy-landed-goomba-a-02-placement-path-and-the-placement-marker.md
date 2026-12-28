<!-- Strategy: dynamic / self-driven entities (items, enemies, projectiles) / The first enemy landed: `Goomba` — a *placed* entity, not a dispensed one (added 2026-09) -->
### Placement path (tile -> entity), and the placement-marker erase
> **Superseded by SMB3-84** (section "Enemy placements on the grid"): enemies are no longer painted as tiles or
> baked into the NPC layer, and the spawner reads the NPC layer's placement list. Kept for the history.

Enemies are painted in the editor as a tile on the **`NON_PLAYABLE_CHARACTERS` layer** and classified
as **`LevelObjectTypeMultiTiled.GOOMBA`**. Two rules follow, and they are the structural core of the
whole enemy path:

1. **An enemy type is ALWAYS multi-tiled**, even the single-tile Goomba. Multi-tiled here does not mean
   "big": it means *not a cell*. An enemy walks off the tile it was placed on, the player passes through
   it, and its appearance comes from its mode's `assets.json` rather than the painted tile — so the
   single-tiled path, which hands the object its tile's `ImageResource` and treats it as terrain, is
   simply the wrong path. `LevelObjectRecordTypeResolutionTest` enforces this for every future enemy.
2. **The static collision grid only builds single-tiled types.** `toCollisionGrid` resolves each cell's
   record via `LevelObjectRecord.findLevelObjectType()` and treats a multi-tiled one as a plain tile
   (falling back to the tile's own `COLLIDING`/`ONE_WAY_PLATFORM` category). It also no longer
   consolidates the NPC layer at all — surface view is `getTilesOfLayersBelow(NON_PLAYABLE_CHARACTERS)`.
   Net effect: **`StaticEnvironmentCollisionGridCapabilities` contains no reference to enemies
   whatsoever**, and a character painted over a block cell can no longer hide that block from collision
   (which the old consolidated view did).

Placement therefore happens on the dynamic side, from `GameEngine.setupLevel`:

```java
this.collisionGrid = levelScene.toCollisionGrid(this);   // static terrain
activeObjectGrid.spawnPlacedEnemies(this);               // dynamic actors  <- the ROM's Level_LoadObjects
```

`ActiveObjectGrid.spawnPlacedEnemies` is the entry point because an enemy belongs to the active-object
world; the scan itself lives with the enemies (`EnemySpawner`) so the broadphase stays a
broadphase. Since SMB3-3 the scan only records placements; instances are built as the scroll reaches
their columns (see "Off-screen lifecycle" below). The scan walks the NPC layer, and a tile is a placement
when its record resolves to a type
whose `getInstanceType()` is an `EnemyLevelObject`; an ENEMY-category tile without such a record logs a
warning rather than vanishing silently. World collision is then each entity's own business, resolved
against the terrain the grid publishes (`isSolidTile`) — never by being indexed in it.

The ROM keeps enemies out of the tile map entirely, so the painted tile is a **placement marker only**:
`spawnIntoScene()` erases it from the baked NPC layer, and the moving quad is the only Goomba from then
on. Painting an enemy on another layer means it is never scanned (and its tile stays on screen).

To reach `eraseFromBakedTexture` without implementing `AnimatableLevelObject` (which would send the
enemy into `findSuitableAnimator` and throw), the two baked-texture defaults were extracted from
`AnimatableLevelObject` into **`BakedLayerPainter`**; `AnimatableLevelObject` now just extends it.

**Editor authoring pipeline (added 2026-09):** an enemy is no longer a classified single tile. It is
authored through `Level > Objects > Enemies > Create from Image...`:

```
PNG (validated as whole 16x16 tiles)  ->  CreateEnemyFromImageWindow
   grid view: parts drawn at 8x, transparency shown as the single-tile editor's checkerboard
   + Description, + EnemyType dropdown, + click a cell to move the RENDERING STARTER
   (defaults to the LOWER-LEFT cell - a ground walker is anchored at its feet)
   -> Save: parts persisted to `tiles` as ENEMY_PART (de-duplicated by sha256)
            + one EnemyRecord in the new `enemies` collection
```

- **`EnemyRecord`** (`enemies` collection, both stores): `description`, `enemyType`, `rows`/`columns`,
  flattened row-major `tileIds`, `renderingStarter` (`Coordinates`). It is the counterpart of
  `LevelSceneRecord`, not of `LevelObjectRecord` — an enemy is a *grid* of tiles, not one classified tile
  — and it uses the same flattened `int[]` shape because neither store has an `int[][]` codec.
- **`EnemyType`** (`enumeration.enemy`) is the editor-facing identity and carries the runtime type:
  `GOOMBA -> LevelObjectTypeMultiTiled.GOOMBA`.
- **`TileType.ENEMY_SINGLE` is gone.** Every enemy tile is an `ENEMY_PART`, single-tile enemies included:
  an enemy is always a grid of parts with an anchor. (Safe to delete — the only ordinal-dependent tiles
  are the VIRTUAL ones, declared first, whose `ordinal()` is their persisted id.)
- Nothing is written until Save, so an abandoned import leaves no tiles behind. Saved parts are pushed
  into the level scene Tiles palette immediately (`TilePalettes.addTile`, idempotent), so they can be painted at once.
- **Custom data (SMB3-12):** the dialog has a *Custom Data* key/value section beside the tile grid, the
  same `CustomDataTablePanel` (`ui/editor/component`) the *Create Custom Level Object* dialog uses
  for `LevelObjectRecord.data`. It commits a cell still being edited before every read, trims keys and
  values, skips blank keys, and both dialogs refuse to save while a key appears twice. The result is
  `EnemyStamp.data` / `EnemyRecord.data` (`Map<String, Object>`, string values). Documents saved before
  the field existed have no `data`; `EnemyConverter` reads `null` as empty both ways.
- **The `EnemyType` wins for `mode`.** `EnemySpawner` configures each spawned enemy with the stored data
  and then writes `EnemyMode.MODE_ATTRIBUTE` from the type *last*, so a stored `mode` never overrides it.
  The enemy dialog refuses to save a `mode` row at all, so stored data never carries one.

**Placing an enemy — the Enemies palette:** the left pane has a second tab beside Tiles, listing one
section per enemy, headed by the enemy's name (its description, falling back to the `EnemyType` label)
and showing that enemy's parts re-assembled by `EnemyTilesAssembler` into the picture it was imported as.
An enemy is placed as a whole, not part by part:

- Selection is armed through `PaletteSelectionService` (formerly `SelectedTileService`), which holds the
  one armed palette entry as a single `LayerGatedToggleButton` — a `TileButton` or an `EnemyButton`. The
  grid has to know unambiguously whether a click paints one cell or stamps a grid of parts, and a single
  field makes the two kinds mutually exclusive by construction; `getSelectedTile()` / `getSelectedEnemy()`
  read it back by type. Both palettes route their clicks through it, so the selection has exactly one
  owner. (It also clears the selection when a button is toggled *off*, which it once left armed.)
- `EnemyLevelSceneGridStamper` writes the parts: the clicked cell takes the **rendering-starter** part and the rest fall
  at their stored offsets, clipped at the scene edges rather than wrapped. So the anchor an author chose
  when building the enemy is the cell they click to place it — the same cell the runtime spawner will
  look for.
- **Enemies wear the out-of-layer look unless the NPC layer is active** — greyed thumbnail, dashed
  border, a tooltip naming the NPCs layer — but stay **clickable**: a click switches the active layer to
  NPCs through `ActiveLayerMenu.activate` and then arms the enemy, exactly as picking an off-layer tile
  does. That look and click flow live once, in `LayerGatedToggleButton` (`ui/editor/level/palette`),
  shared by `TileButton` and `EnemyButton`; `EnemyButton.OWNING_LAYER` comes from
  `TileType.ENEMY_PART`'s owning layer so the enemy-to-layer binding has one source. Activation runs
  **before** arming, because the palette re-sync it triggers releases any selection on the layer being
  left. `activate` returns whether the layer exists: when it does not, the button is un-toggled and
  nothing is armed (which also stops an off-layer tile in a blank scene being armed and then painted into
  Air, as it used to be).
- Arming is released the moment the active layer moves away from NPCs, by the menu or by a tile click;
  `stampEnemy` refuses to write to any other layer regardless, so a stale selection cannot leak parts into
  the static environment. A brand-new blank scene has no NPC layer at all (it starts with Air + Land
  Decorations), so there is nothing to switch to: there the entries are **disabled** outright, with an
  in-panel hint saying the scene has no NPCs layer. Creating an enemy from an image is *not* gated on the
  layer — otherwise no enemy could ever be authored in a fresh scene.

**Remaining link (open):** `EnemySpawner` still identifies a placement through
`LevelObjectRecord.findLevelObjectType()`. To drive it from the authored data instead, look the painted
tile up with `EnemyService.findByRenderingStarterTileId(tileId)` (already written for exactly this) and
instantiate `record.getEnemyType().getLevelObjectType().getInstanceType()`. That is the whole change; it
also makes the anchor meaningful, since the starter cell is the one an author paints to place the enemy.
