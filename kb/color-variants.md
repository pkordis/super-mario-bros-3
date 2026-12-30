# Color variants - Knowledge Base

Color variants of the level scene stamps (SMB3-135): an enemy stamp, an object stamp or a single-tiled level object
can come in up to 16 looks, 0 to 15. The designer picks a look by placing that variant's stamp. The scene type
(`FORTRESS` included) changes nothing in how anything looks; it only switches on fortress rules (`kb/fortress.md`).

---

## The variant on the record

- `ColorVariant` (`model.game`) is a record of a number 0 to 15; `ColorVariant.DEFAULT` is 0, today's look. An enemy
  or object stamp stores it in its data under `colorVariant` (`ColorVariant.ATTRIBUTE`), an integer; a level object
  in the record's own `colorVariant` field (`LevelObjectRecord.colorVariant`, an `Integer`), beside its data.
- **Which records have one.** Level scene enemy stamps (`EnemyRecord` / `EnemyStamp` whose type belongs to
  `LEVEL_SCENE`, `EnemyCapabilities.hasColorVariants`), object stamps (`ObjectStampRecord` / `ObjectStamp`) and the
  level object records that have a type (`LevelObjectRecord`). World map NPC stamps and raw tiles have none.
- **Mandatory.** A record without it is an error, at once: `EnemyConverter.toEnemy` and
  `ObjectStampConverter.toObjectStamp` throw for such a stamp, and `LevelObjectService.initCache` for such a typed
  level object, so the editor and the game fail to start until the migration has run. The records read it with
  `colorVariant()` (`EnemyCapabilities`, `ObjectStampCapabilities`, `LevelObjectRecordCapabilities`), which names the
  record in its message.
- **Unique per key.** The key is a `ColorVariantKey(kind, type, data)`: `ENEMY` and the `EnemyType` constant (it is
  the type and the mode, e.g. `GOOMBA_RED`), `OBJECT_STAMP` and the `LevelObjectTypeMultiTiled`, both without data;
  `LEVEL_OBJECT`, `LevelObjectRecord.type` and the record's data. So level objects of one type whose data differs (a
  ? block with a coin, another with a Super Leaf) are separate keys, each starting at 0; two with the same data are
  the same object in another look. The key holds the data as trimmed text, the form the custom data tables give it
  in, so `10` and `"10"` match. Enemy and object stamps that differ by behavior only (a Para-Goomba with
  `miniGoombaDispenser`) still need distinct numbers. `ColorVariantClaims` (service) lists the variants the stored
  records hold: `findHolder(key, variant, ownId)` names the record holding one (a record keeps its own),
  `findFree(key)` lists the others.

## In the editor

- **The Color variant drop-down** (`ColorVariantComboBox`) is on every form that creates or changes such a record:
  Create Enemy from Image or Tile (level scene only), Create Object from Image or Tile, Create Custom Level Object
  (single-tiled), Edit Enemy (level scene only), Edit Interactive Objects - Single Tiled (the resolution of a tile's
  type), the Tile properties section of the tile form for an Interactive Object (Single-tiled) tile (its own level
  object, `OwnLevelObjectPanel`) and the Associate with Existing Level Object section. A new record is offered the free
  variants of its key, an existing one its own and the free ones (`ColorVariantGuard.variantsFor`). In the
  association section a changed variant counts as a change, so it creates a new level object (`Copy` carries the
  variant beside the data); its save is checked against the key of the data as edited, not the source's.
- **The checks** (`ColorVariantGuard`): a save whose variant another record of the key holds is refused with a
  message naming that record (`refusesTaken`); a key with no free variant left is refused as well. A `colorVariant`
  row typed into a custom data table is refused (`refusesDataKey`). The enemy and object stamp forms write the
  drop-down's value into the data on save (`withVariant`); the level object forms set it on the record.
- **WYSIWYG.** A stamp shows on the grid exactly as in its palette: `LevelSceneEditorGrid.imageOf` draws each tile's
  own image, whatever the scene type. The palettes show the stamps' tiles; a variant is told apart by its tiles only.

### Create Variant

- **Where.** Create Variant... on the right-click menu of an Enemies palette entry (level scene enemies,
  `EnemyContextMenu`), an Objects palette entry (`ObjectsPalettePanel.menuOf`) and a Tiles palette tile of type
  `OBJECT_INTERACTIVE_SINGLE` (`TileContextMenu`; a tile with no typed level object gets a message instead). The
  menus look up `ColorVariantWindows` on use, as the palettes build them.
- **The window** (`ColorVariantWindow` in `ColorVariantWindowMode.CREATE`, modal) shows the whole stamp as one picture
  (`ColorVariantCreation.pixelsOf`: the parts laid out by row and column, an empty part transparent) in
  `TileProcessingPanel.loadStamp`, the Edit Tile pixel editor with its Tools (Color Eraser, Color Filler, Pixel Drawer,
  `kb/editor/07-editing-tiles.md`, "Pixel tools") and Color Picker (Mesen palette, More colours...). `TilePixelGrid`
  takes any size of picture at the Edit Tile zoom, 10 px a pixel, its tile edges drawn darker. The drop-down offers the
  free variants of the stamp's key; Save is refused when none is.
- **Save** (`ColorVariantCreation.create`) makes a new record of the same type and mode (and, for a level object,
  data), holding the variant, the source's description, rendering starter and data; the source stays as it is.
  - An enemy or an object stamp: each non-empty part becomes a tile through `TileService.createEnemyPartTiles`, which
    reuses a tile that already has a part's pixels; an empty part of the source stays empty (pixels painted into it
    are dropped). The new stamp is upserted and shown in its palette, its new tiles in the Tiles palette.
  - A single-tiled level object: `LevelObjectCreation.create` makes the edited pixels a new
    `OBJECT_INTERACTIVE_SINGLE` tile and the new record under its id. Unchanged pixels are refused, as another tile
    with them already has the type.

### Edit Object

- **Where.** Edit on the right-click menu of every Objects palette entry (`ObjectsPalettePanel.menuOf`), above Create
  Variant... (SMB3-136). Enemy stamps have their own Edit window and single-tiled level objects the tile form, so only
  object stamps open this one.
- **The window** is the Create Variant window in `ColorVariantWindowMode.EDIT` (`ColorVariantWindows.openEdit`),
  titled Edit Object: the same picture, pixel tools and Color Picker. Its drop-down offers the stamp's own variant,
  selected, and the free ones of its key (`ColorVariantGuard.variantsFor`); Save checks the variant with the stamp's
  own id (`refusesTaken`), so it keeps its own.
- **Save** (`ColorVariantCreation.edit`) stores the stamp again under its own id, with the variant picked, the edited
  parts as tiles (`TileService.createEnemyPartTiles`, as above: a tile already holding a part's pixels is reused, an
  empty part stays empty) and the rest of its record as it was. The tiles it had are never repainted, as other stamps
  or cells may share them, and stay in the store. An edit changing neither the pixels nor the variant stores nothing.
  The palette entry shows the stamp at once (`ObjectsPalettePanel.addStamp`), and every open tab's grid repaints:
  placements name the stamp by id and the grid caches its picture per stamp instance (`ObjectImages`), so the new
  instance is drawn everywhere, stored scenes included when opened.
- A changed variant changes the sprites the game loads (Variant sprites, below); the editor does not check that they
  exist.

## In the game

### Variant sprites

- The stamp drives only the editor's look. In the game a variant's pictures are sprite files the designer provides:
  every variant, 0 included, has its own subfolder `n/` of the type's sprite folder, with the same file names. The
  code names that folder with the placeholder `{variant}` (`ColorVariant.PLACEHOLDER`) in every sprite path of an
  object that has variants, and `ColorVariant.pathOf` puts the variant's number in its place:
  `sprites/enemy/goomba/normal/{variant}/goomba_left.png` becomes `sprites/enemy/goomba/normal/3/goomba_left.png`. A
  path without the placeholder is refused (`IllegalArgumentException`). A folder loaded through `assets.json` needs
  its own copy of it in each `n/`.
- **The folders.** Every enemy mode folder (`sprites/enemy/<type>/<mode>/n/`, Dry Bones, Podoboo and Roto-Disc
  included), `enemy/minigoomba/n/`, `projectile/boomerang/n/`, `object/block/{empty,question,switch,wood}/n/`,
  `object/block/note/{normal,warp}/n/`, `object/brick/plain/n/`, `object/coin/{flipping,popping}/n/` and
  `reward/{flower,leaf,mushroom,starman}/n/`. Today each has `0/`, and most have `1/` as well (the former fortress
  sprites). The editor's Roto-Disc start picture (`RotoDiscStartPicture`) reads `enemy/rotodisc/normal/0/`.
- **No fallback.** A missing file fails at once. The loaders of a variant's sprites throw a
  `MissingColorVariantSpritesException` (`game.sprite`) naming the object type, the variant and, through its cause, the
  file: `ColorVariantSprites.pictureOf` / `framesOf` (taking the object type; the single-tiled animators name it from
  the object's `LevelObjectType` label), `EnemyAnimator.assetsFor` (the enemy's type and mode folder, wrapping jME's
  `AssetNotFoundException` and the `UncheckedIOException` of a missing `assets.json`), `MiniGoombaAnimator` and
  `BoomerangAnimator`. The causes are `ImageResourceConverter.convertExisting` and
  `AnimationImageResourceConverter.convertExisting` (`IllegalStateException("Missing sprite: ...")`), jME's asset
  manager and `AnimatorAssetsLoader`.
- **The error dialog.** `GameEngine.handleError` looks for the exception among the error's causes
  (`MissingColorVariantSpritesReport.findIn`). When it is there, the engine logs it, shows a modal error dialog
  "Missing Color Variant Sprites" ("The sprites of object type: X, variant Y are missing.", the missing file, and the
  folder the sprites go into) and stops; any other error gets jME's own dialog as before. A level scene restart runs
  as a queued task, whose errors jME only logs, so `TesterSession.runPendingRestart` hands the exception to
  `handleError` itself.
- **Every variant is loaded the same way.** Variant 0 reads its `0/` folder through the same path as any other, and
  nothing injects a default picture or frame set: removing or renaming a `0/` folder stops every level with a variant
  0 object of that type, with the dialog. Objects built in code with no record or stamp behind them (in tests, for
  instance) keep variant 0, the value their `colorVariant` field starts with; objects made from a record or stamp
  always get its variant written into their configuration data.
- `ColorVariantSprites` (singleton) loads and caches the pictures and frame sets of every variant by path.
- Variant 1 of every sprite that had a fortress version is that fortress version: the former `sprites/fortress/`
  files moved to the `1/` folders, and the files a folder's fortress set lacked were copied from the default. The
  shared effects among them (`effect/splash/1/`, `effect/time_up/1/`, `reward/score/1/`) are not used.

### Who loads what

- **Enemies.** One animator per type, as before. `EnemyAnimator.assetsFor` caches its assets by `EnemyLook` (mode
  and variant) in `getAssetsByLook()` and loads a pair on first use from
  `sprites/enemy/<framesPath>/<mode folder>/<n>/`. Each enemy has a `colorVariant`, read from its data in
  `configure` (the spawner hands the stamp's data on). `MiniGoombaAnimator` and `BoomerangAnimator` cache by variant
  too. Variant 0 is used when nothing sets one.
- **What an enemy brings out takes its variant:** the Goomba a Para-Goomba drops to, the Koopa Troopa a Paratroopa
  loses its wings to (both through the data they are configured with), the Mini-Goombas a Para-Goomba drops
  (`MiniGoombaMotionManager.spawn`), a Boomerang Brother's boomerang (`Boomerang.throwFrom`), a Goomba pipe's
  Goombas. The Venus Fire Trap's fireball, the player's fireballs and the effects stay at 0.
- **Tiles standing for a level object** are drawn with their type's picture (`LevelObjectTypeSingleTiled.picture`)
  in their record's variant: `LevelObjectPictures.pictureOf(type, variant)` and `pixelsFor(tile)`, used by the layer
  bake (`GameEngineRenderer`) and by `LevelObjectRecordCapabilities.toLevelObject`.
- **The tile animators** (`ColorVariantObjectAnimator`, a `SingleTiledObjectAnimator`: the ?, brick, note, warp note,
  wood and P-Switch blocks, the coins) are one per type: each object is painted with the frames of its own variant
  (`framesOf`, loaded on first use from `getAnimationFramesPath()`, a pattern with the placeholder, e.g.
  `classpath:/sprites/object/coin/flipping/{variant}/frame_{0,3}.png`). The lava and world map animators have no
  variants and keep their injected frames. A block or coin reads its variant
  from the data its record configures it with (`LevelObjectRecordCapabilities.configure`); the P-Switch takes its
  spawner's, the pressed P-Switch the switch's. The P-Switch substitutes (brick to coin, coin to brick) are drawn in the
  object's variant.

### Dispensed rewards and block effects

- An item a block dispenses takes the block's variant: `RewardDispensingLevelObject` calls `RewardLevelObject.wear`
  on the Super Mushroom, 1-UP, Fire Flower, Super Leaf and Starman before they spawn, which retextures the sprite (the
  Starman rebuilds its two-frame animator). A reward's `getImageResource()` gives the picture of its variant
  (`RewardLevelObject.inColorVariant(path)`); a reward built before `wear` shows variant 0 until then.
- So do the block's own effects: the bounce of a brick, note or wood block (`BlockBounceAnimation` subclasses, which
  take the variant in their constructor, from the managers' `spawn...` methods), the brick fragments
  (`BrickBlockBreakAnimation`), the popping coin (`CoinRewardMotionManager.spawnCoinReward` sets
  `CoinPopAnimation.colorVariant`) and the empty block left after a hit (`LevelObjectService.createEmptyBlock` builds
  it with the picture of the block's variant; its one bounce shows the same picture).
- Scores, poofs, splashes, the tail flash and the other shared effects stay at 0.

## Migration (SMB3-135)

- `dev-toolbox/db/set_color_variants.py` gives the stored records their variant, per key 0 for the first, then 1, 2,
  ... in no particular order; a record that has one keeps it. Enemy and object stamps get `data.colorVariant`, level
  objects the record's `colorVariant`, numbered per type and data. It lists the keys with more than one variant and
  refuses to run when a key has more than 16 records. Dry run by default, `--apply` to write.
- Its first version numbered level objects per type only and in their data, which gave ? blocks with different
  rewards variants 0 to 4. The current one moves a level object's variant onto the record, renumbers it and removes
  `data.colorVariant`: on the shared database every typed level object gets 0, as no two of one type have the same
  data.
- Not done: re-making the stamps of the `FORTRESS` scenes as variant 1 stamps with the old fortress colors and
  repointing their placements; the designer does it by hand.
