<!-- Game editor - Knowledge Base -->
## 11. Object placements and platform behaviours (SMB3-118)

A neutral multi-tiled object (a wooden platform, a giant brick or empty block) is an **object stamp** placed on the
NPC layer, the way an enemy stamp is, but always on the tile grid. What the wooden platform does in the game is in
`kb/wooden-platform.md`.

### Neutral types

`LevelObjectTypeMultiTiled.category` (`LevelObjectCategory`: `ENEMY`, `NEUTRAL`). `NEUTRAL`: `BRICK_BLOCK`,
`EMPTY_BLOCK`, `WOODEN_PLATFORM`; every other type, projectiles and the Goomba pipe included, is `ENEMY`.
`stampRows` / `stampColumns` fix a neutral type's stamp size (0: any); only `WOODEN_PLATFORM` sets them, to 1 x 3.
Brick and empty block stamps can be built and placed, but do nothing in the game yet.

### Creating

**Create Custom Level Object**, Multi-Tiled (now enabled), "Import Tiles from PNG": the PNG must be a whole number of
tiles (`TileService.assertTileGridMultiples`), then `CreateObjectFromImageWindow` works as the enemy window does:
type (the neutral types), description, parts grid with the rendering starter, custom data. Save refuses an image of a
size the type does not allow ("Invalid Object Size"). The parts are stored as `ENEMY_PART` tiles
(`TileService.createEnemyPartTiles`) and added to the Tiles palette, as an enemy's are.

- **Model:** `ObjectStamp` (`model.game.levelobject`; `objectType`, `tiles`, `renderingStarter`, `data`),
  `ObjectStampCapabilities` (`cellsOf`, `isWellFormed`: a neutral type, its allowed size, the starter inside).
- **Storage:** `ObjectStampRecord`, collection / Nitrite entity `objectStamps`, `ObjectStampRepository` (Mongo and
  Nitrite), `ObjectStampService` (cache), `ObjectStampConverter`. `TilesExtractor.toTileGrid` (moved there from
  `EnemyConverter`) rebuilds the grid.

### Placing

- **Objects palette** (`ObjectsPalettePanel`, `ObjectButton`, a tab between Enemies and Virtual Objects), gated on the
  NPC layer like the Enemies palette. `PaletteSelectionService.getSelectedObject()`.
- **Storage in the scene:** `ObjectPlacement(stampId, column, row, behaviour)`, the rendering starter's cell, in
  `LevelSceneLayer.objectPlacements` of the NPC layer; `ObjectPlacementRecord` in `LevelSceneLayerData`. The
  normalizer keeps the list, empty for every layer without objects.
- **On the grid** (`ObjectPlacementCapabilities`, implemented by the tab): a click places the stamp with its
  rendering starter on the clicked cell, and selects it; the preview shows it there. Refused when its box would leave
  the scene, or when it overlaps an enemy's rendering starter or another object, which blink. An object blocks with
  its whole box: an enemy (or a tile on the NPC layer) whose box overlaps it is refused and the object blinks
  (`PixelAreaCapabilities.placedObjectsOverlapping`, `refusesObjectOverlap`).
- **Selecting:** a press selects the enemy under it, or failing one the object (`selectPlacementAt`), with the same
  cyan border. The arrow keys move a selected object by one cell (Shift too); a moved object loses its behaviour.
  Escape drops both selections.
- **Removing:** a right click removes, in this order, a platform's behaviour, then the topmost enemy, then the topmost
  object (after the card, the rendering starter, the spawn point and the portals).
- **Scene edits:** a resize moves objects with the rows added at the top and drops those whose box leaves the scene;
  `findContentCutBy` reports every cut cell of an object's box. Clear Level Scene and re-routing an import behave as
  for enemies.

### Platform behaviour

`VirtualObjectType.WOODEN_PLATFORM_BEHAVIOUR` (category `PLATFORM_BEHAVIOUR`, `Color.ORANGE`, 1 x 3; `java.awt.Color`
has no brown). It is not stored on its own: it is the `behaviour` of the platform placement it covers.

- **Placing** (`placePlatformBehaviour`): the clicked cell is its lower-left cell. It is accepted only when its box is
  exactly the box of a wooden platform (`findPlatformCovering`); otherwise nothing changes and its box blinks
  (`BlockerFlash`). Accepted, `PlatformBehaviourPrompt` asks for a `WoodenPlatformBehaviour`, the platform's current
  one preselected; OK sets it, Cancel keeps what was there. Placing it on a platform that has one reopens the modal.
- **Many per scene, one per platform.** A platform with a behaviour gets an orange border, hidden with the NPC layer.
- **Removing:** a right click on the platform takes the behaviour off; removing or moving the platform removes it.

### Cable-bound platforms (SMB3-137)

A `WOODEN_PLATFORM_CABLE_BOUND` stamp (2 x 4) takes no platform behaviour (`findPlatformCovering` only finds free fall
platforms). It is placed only over a cable: a `CABLE` tile on the Land Decorations layer under one of its middle cells,
either middle column in either row (`ObjectPlacementCapabilities.isOverACable`). Off a cable the placement is refused
and the stamp's box blinks (`refusePlacement`); moving a selected one off its cable with the arrow keys is refused too.
What it does in the game is in `kb/wooden-platform.md`, section 5. A cable cog is a single-tiled level object
(Cable Cog) painted on the Interactive Objects layer at a cable's end. Its record's data may set `auto` to `true`
(SMB3-141): the platform on a cable with such a cog at either end starts by itself; otherwise only a loop does, and
every other platform waits for a player to stand on it.
