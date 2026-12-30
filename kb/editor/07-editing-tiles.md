<!-- Game editor — Knowledge Base -->
## 7. Editing tiles (SMB3-79, SMB3-103)

- **Where.** Right click on a Tiles palette tile opens its context menu (`TileContextMenu.forTile`, set on each
  `TileButton` by `TileTypePalettePanel.addTile`, in both Tiles palettes), whose first item, Edit, opens
  `EditTileWindow` for that tile; the second is Replace With... ("Replace With" below), the third Copy as New Type...
  ("Copy as New Type" below). Left click still arms the tile. Tiles > Handle Unresolved... opens
  `NewTilesReviewWindow` with `TileService.getUnresolvedTiles()`, every stored tile without a type, level scene and
  world map tiles in one list, or says there is none.
- **One form.** `TilePropertiesForm` (ID, Type, Description, the `TileProcessingPanel` pixel editor, Set) serves both
  windows and both contexts. Set is enabled only once a type is chosen. `changes()` hands back a `TileChanges` (type,
  description, the edited pixels). The review window puts its list ("Tiles Without a Type") beside the form and
  closes once the list is empty; the edit window shows the form alone, is modal, and closes on Set.
- **Pixel tools (SMB3-129, SMB3-135).** `TileProcessingPanel` holds the 16 x 16 grid (`TilePixelGrid`, 10 px a pixel)
  between two panels from `ui.editor.level.tile.edit.paint`. On its left, **Tools** (`TileToolsPanel`) has one toggle
  button per `PixelTool`, top to bottom by `position`, in one `ButtonGroup`, so exactly one is pressed. Every button
  may stretch to the panel's width (maximum width unbounded), which the widest label sets, so the three are equally
  wide (SMB3-136):
  - **Color Eraser**: a click clears the pixel and every pixel touching it of the same color to transparent.
  - **Color Filler**: a click paints the pixel and every pixel touching it of the same color (transparent included)
    in the color picked.
  - **Pixel Drawer**: a click paints just that pixel, opaque, transparent pixels included.

  On its right, **Color Picker** (`TileColourPickerPanel`) shows Mesen's default palette in its 4 rows of 16 as 12 px
  swatches (`PaletteSwatchGrid`, `MesenPalette`; a color repeated later in the palette, the extra blacks and the
  second white, is left as an empty cell, so 54 colors, white as `FFFFFF` as in the sprites), the color picked with
  its hex, and **More colours...**. That opens `MoreColoursWindow`: the palette at 22 px and a Custom colour hex box
  (`HexColourParser`: six hex digits, `#` optional) with a live preview; Select takes the typed or clicked color. The
  eraser is in use when the form opens. Picking a color while the eraser is in use switches to the Pixel Drawer (the
  flow before SMB3-135); with the filler or drawer in use it keeps that tool. Choosing another tool keeps the color
  picked; the filler and the drawer do nothing until one is. The same panel, tools included, serves the Edit Tile
  window and Create Variant (`loadStamp`, `kb/color-variants.md`, "Create Variant"). Tests:
  `TileProcessingPanelTest`, `PixelToolTest`, `PaletteColoursTest`.
- **The own level object (SMB3-135).** In Tile properties, a level scene tile whose Type is Interactive Object
  (Single-tiled) also shows `OwnLevelObjectPanel`: the Color variant drop-down and the data table of the level object
  under the tile's own id (`LevelObjectService.findById`). It follows the Type dropdown: another type, or a world map
  tile, hides it. The variant row shows only when that record has a level object type, offering its own variant and
  the free ones of its type and data. Set checks the data for repeated keys and a `colorVariant` row, and, when the
  data or variant changed, that no other level object of the type and the edited data holds the variant; then
  `TileEditing.save(parent, tile, changes, ownLevelObject)` stores the edited record with the tile, after the layer
  move confirmation. Unchanged, no record is stored; a tile with no record yet gets one of no type when data was typed
  in (its type and variant come later, from Edit Interactive Objects - Single Tiled). Tests: `TilePropertiesFormTest`,
  `TileEditingTest`.
- **Color variant (SMB3-135).** The Associate with Existing Level Object section has a Color variant drop-down: the
  chosen level object's own variant and the free ones of its type and data. Another variant, like another description
  or data, creates a new level object, which the save refuses when another level object of the type and the edited
  data holds it. The variant is on the record, not in the data table.
- **The Type dropdown follows the tile's context.** A tile's context is set when it is imported or created and
  stored with it, so the form needs no choice of its own: `load(tile)` lists `- (none)` and then, by label, the
  non-virtual types whose `context` holds the tile's (`TileType.belongsTo`). A `LEVEL_SCENE` tile (or one with no
  context) gets the level scene types, a `WORLD_MAP` tile the world map types; `OBJECT_INTERACTIVE_SINGLE` and
  `OBJECT_INTERACTIVE_PART` are in both lists. The list is rebuilt only when the context changes from the previous
  tile, which matters in the review window, where tiles of both contexts follow each other. A `WORLD_MAP` tile hides
  the level object association section and its "or" and always opens on Tile properties.
- **One save, dispatched by context.** `TileEditing.save` applies the changes, stores the tile
  (`TileService.updateTile`) and shows it in the palette of its context as it now is (`TilePalettes.showTile`, then
  `TileTypePalettePanel.showTile` in each: out of its old group, which goes if it empties, back in with a fresh button
  under its type). Then it refreshes the open tabs of the tile's context only. A level scene tile refreshes every open
  level scene tab (`refreshTile`, plus `reRouteImportedLayers` for the tabs whose PNG import holds the tile:
  re-routing rebuilds a tab's layers from its import, so it is not run on the others). A world map tile does the same
  on the open world map tabs (`WorldMapEditorTab.refreshTile` and `reRouteImportedLayers`, `kb/world-map-editor.md`,
  section 10). Editing never changes a tile's context. The review window no longer needs the tab it was opened for.
  `TileWindows` opens every window and dialog of tile editing, so the rest can be tested without them.
- **The layer move.** When the new type's owning layer in the tile's context differs from the old type's, each cell
  holding the tile in any other layer is cleared to `NULL_TILE` and the same cell of the new layer gets the tile,
  overwriting what it held. For a level scene tile the layers are `TileType.getLevelSceneLayerOwningType()`, and the
  move runs on every stored scene (`LevelSceneService.moveTile`: each record normalized, rewritten and upserted with
  its `updatedAt` kept, so the scene reopened at start does not change) and on every open scene tab
  (`LevelSceneEditorTab.moveTile`). For a world map tile they are `getWorldMapLayerOwningType()`, and the move runs on
  every stored map (`WorldMapService.moveTile`, same rules) and every open map tab (`WorldMapEditorTab.moveTile`).
  An interactive object on a world map therefore moves by its map layer, never its scene one. Before anything
  changes, the author confirms a message with both layers and the cells changed in saved scenes (or maps) and in open
  tabs (`countTileCellsOutside`); cancelling changes nothing, not even the type. No confirmation when no cell would
  move. A type within the same layer moves nothing; a tile getting its first type moves nothing either, as unresolved
  tiles are never stored in a layer. `TileEditing.LayerMove` holds one move whatever the context.

### Replacing an existing tile

- **Where.** Only the review window (`NewTilesReviewWindow` calls `TilePropertiesForm.showReplacement()`). Its form
  gets a third section after a second "or": Replace an existing tile (`TileReplacementPanel`). The edit window never
  shows it. The window's minimum width grew from 1180 to 1560 px for it.
- **The list** is `TileService.getClassifiedTiles(context)` for the loaded tile's context (`LEVEL_SCENE` when it has
  none), the same tiles the Tiles palette shows: a type, not virtual, not an enemy part, not merged into another
  tile. Each row shows the thumbnail, the type and `#id description`. Replace is enabled once a row is chosen.
- **What Replace does** (`TileEditing.replace`, after a "Replace Tile" confirmation; cancelling changes nothing):
  `TileService.replacePixels(target, source, argbData)` deletes the unresolved tile (`TileRepository.delete`), then
  gives the chosen tile its `sha256` and `originalArgbData`, and its `argbData` from the pixel editor
  (`TileProcessingPanel.getWorkingPixels()`), stored with `TileRepository.updatePixels`. The unresolved tile has no
  `argbData` of its own (imports store only `originalArgbData`), and a tile with a type and no `argbData` is not
  renderable, so the editor's pixels are used: the unresolved tile's pixels, with any transparency the author
  flood-filled in. Type, description and link of the chosen tile stay.
- **Fingerprints.** The service drops both tiles' old `(context, sha256)` entries and records the chosen tile under
  the new one, so a later import of those pixels reuses the chosen tile, and an import of its old pixels makes a new
  tile.
- **What follows.** The palette shows the chosen tile again (`TilePalettes.showTile`). Every open tab of the context
  gets `replaceTile(source, target)`, which puts the chosen tile in the import grid cells that held the deleted one
  and redraws it everywhere; a tab whose import now holds it re-routes its layers. Stored scenes and maps are not
  swept: unresolved tiles are never stored in a layer, and import grids live only in open tabs. The deleted tile
  leaves the review list like a set or linked one.

### Tile context (SMB3-97)

- **Each tile belongs to a level scene or a world map.** `TileRecord.context` / `Tile.context` is a `GameContext`
  (`LEVEL_SCENE` or `WORLD_MAP`), set once when the tile is created and never changed by `updateMetadata`. Records
  stored before the field existed already hold the right value; no migration was run. `NULL_TILE` has none and serves
  both.
- **Who sets it.** The level scene Import from PNG passes `LEVEL_SCENE` to `TileService.importFromImage(image,
  context)`; enemy parts (`createEnemyPartTiles`) and custom level objects (`createCustomTile`) are always
  `LEVEL_SCENE`. The world map import (SMB3-102) passes `WORLD_MAP`.
- **Reuse is per context.** An import, or an enemy part, reuses a stored tile with the same `sha256` only when its
  context matches (`TileService.TileFingerprint`: context plus sha256; since SMB3-133 several tiles of different types
  may share one, see "Copy as New Type"). A world map tile with the same pixels as a
  level scene tile is a separate tile, so typing one never changes the other.
- **Who reads it.** Each Tiles palette loads `getClassifiedTiles` of its own context (`LEVEL_SCENE` or `WORLD_MAP`)
  and its `addTile` ignores any other, so re-typing a world map tile never puts it in the level scene palette, nor the
  reverse. `getInteractiveSingleTiles()` only returns level scene tiles. Handle Unresolved lists every untyped tile,
  of both contexts. The tile form lists the types of the tile's context (section 7).
- **`TileType.context`.** Each type lists the `GameContext`s it is used in (`belongsTo(context)`): `[LEVEL_SCENE]`,
  `[WORLD_MAP]` for the `MAP_` types, or both for `OBJECT_INTERACTIVE_SINGLE` and `OBJECT_INTERACTIVE_PART`
  (`kb/world-map-editor.md`, section 9). A type outside `LEVEL_SCENE` paints on no level scene layer.

### Linking tiles to level objects (SMB3-80)

- **Many tiles, one object.** A level object (`LevelObjectRecord`) has the id of the tile it was made from. Other
  tiles, such as the same block in another palette or with a few different pixels, can be linked to it through the
  nullable `TileRecord.levelObjectId`. Records stored before the field existed read it as `null`.
- **Lookup.** `LevelObjectService.findByTile` returns the linked record, and falls back to the record with the
  tile's own id when there is no link or the link names a missing record. `findAllByTiles` (used by the collision
  grid) and `getUnclassifiedIds` go through it. A single-tiled object is drawn with the pixels of the tile painted in
  its cell (`LevelObjectRecordCapabilities.toLevelObject(gameEngine, offset, tile)`). Since a link to another tile's
  object merges the tile into that tile (below), the cells show the object's own tile.
- **Resolved.** A tile is unresolved (`Tile.isUnresolved`) when it has neither a type nor a link. A re-import of
  exactly the same pixels reuses the tile by `sha256`, so a linked tile never reaches the review window again, and
  Handle Unresolved skips it.
- **The form.** `TilePropertiesForm` shows the id and the pixel editor, then two sections separated by "or", each
  with a radio button heading it: Tile properties (type, description, Set) and Associate with existing level object
  (`LevelObjectAssociationPanel`: dropdown, description, data table, Save). Only the selected section is enabled. A
  linked tile opens on the second one. A world map tile shows Associate with existing map object instead, when its
  type can be a map object (`kb/world-map-editor.md`, section 17). `TilePropertiesForm.save`
  saves from whichever is active.
- **The dropdown.** `- (none)`, then every single-tiled level object once (`getSingleTiledLevelObjects`, by type
  label, then id). Choosing one shows its description and data, both editable. Left as they are, the button reads
  Link; once either differs (`LevelObjectAssociationPanel.isModified`, data compared as the table's trimmed text), it
  reads Create New and Link. With None it reads Unlink, and is only enabled for a linked tile.
- **Saving** (`TileEditing.associate`). The tile keeps its description and takes the type of the level object's own
  tile, or Interactive Object - Single when that tile has none. Link stores the level object's id in the tile. Create
  New and Link stores a new level object under the tile's own id (the chosen object's type, the edited description
  and data) and links the tile to it; the chosen object is left as it was. If other tiles are linked to the record
  the new one would replace, the author confirms first. The layer move confirmation and everything after it work as
  for Set, and the new level object is only stored once both are confirmed. Set in Tile properties clears a link.

### Linking merges the tile (SMB3-108)

A link to the object of **another** tile (a level object, or a world map object, whose id is that tile's id) merges
the linked tile into the object's tile, in both contexts: the object then has one entry in the Tiles palette, and its
tile is the one every level scene and world map holds. Linking a tile to its own object, Create New and Link (the new
object takes the tile's own id) and Unlink merge nothing. Enemy and NPC part tiles (`ENEMY_PART`) are never linked:
the tile form shows them no object section, in either context (`TileType.canBeWorldMapObject` leaves them out too).

- **The order** (`TileEditing.link`): the info window "Update All References" (`TileWindows.confirmReferenceUpdate`)
  names both tiles and the number of stored level scenes and world maps. Cancel changes nothing and leaves the Edit
  Tile window open. OK saves the link as before: the tile takes the type of the object's tile, and the layer move
  confirmation runs when that type is on another layer (cancelling it also changes nothing). Then `mergeInto`:
  1. `TileWindows.showReferenceUpdate` runs `TileReferenceReplacement.replace` off the event thread, behind a modal
     window that cannot be closed, with a progress bar "N of M level scenes and world maps updated". `replace` goes
     through every stored level scene, then every stored world map (`LevelSceneService.replaceTile`,
     `WorldMapService.replaceTile`), puts the object's tile in every cell of every layer holding the merged tile,
     and saves each one that changed at once, with its `updatedAt` kept.
  2. Every open tab of the tile's context gets the same replacement, its import grid included (`replaceTile` on
     `LevelSceneEditorCapabilities` and `WorldMapLayerCapabilities`), so a later save of the tab does not bring the
     merged tile back.
  3. Tiles linked to the merged tile are linked to the object's tile instead.
- **The merged tile is kept, hidden.** Its record stays, linked to the object (`TileService.findMergeTarget`: a link to
  another tile of the same context). It leaves the Tiles palettes (`getClassifiedTiles`, `TileTypePalettePanel.addTile`),
  and an import whose cell has its pixels gets the object's tile (`importFromImage`), so a new import of the same art
  lands on the object straight away. Deleting it instead would have made that import create a fresh untyped tile.
- **The look.** Cells that showed the merged tile show the object's tile, with its pixels; the merged tile's own
  pixels, and edits made to them in the Edit Tile window, are no longer shown anywhere.
- **Links made before.** `dev-toolbox/db/merge_linked_tiles.py` merged them once in the Mongo database (SMB3-108: tile
  1132 into 1095, no cell to change; tile 1170 into the Dancing Bush tile 1223, 47 cells of "World 1 Map: Grass
  Land"). The backup is `~/smb3-db-backups/worldMaps-merge-20261206-191005.json`.
- **Tests**: `TileEditingTest` (cancel, the confirmed merge and its order, a world map merge taking the object tile's
  type, a link to the tile's own object, the message), `TileServiceMergeTest`, `TileReferenceReplacementTest`,
  `LevelSceneServiceTileMoveTest.replacingRewritesEveryLayer`, `WorldMapServiceTest.replacingRewritesEveryLayer`,
  `LevelSceneEditorTabTileMoveTest.replacingRewritesEveryLayerAndTheImport`, `WorldMapEditorTabTest.aTileIsReplacedEverywhere`.

### Replace With (SMB3-125)

Puts one palette tile in place of another for good, for tiles that turned out to be the same art (an import with
other colours, a copy with a pixel off). Not to be confused with "Replacing an existing tile" above, which gives a
typed tile the pixels of an unresolved one.

- **Where.** The second item of a Tiles palette tile's context menu (`TileContextMenu`), in both palettes. It arms
  `TileReplacementPicker` with that tile (the source): the palette's armed tile is released (so a right click on the
  grid erases nothing) and the editor's windows show a crosshair.
- **Picking.** The next left click on a Tiles palette tile (`TileButton.processMouseEvent`) is the target, instead of
  arming that tile; a click on the source itself only gives up. A click on the scene or map grid picks nothing.
  While armed, a right click anywhere gives up (an AWT listener; on a palette tile its menu is kept shut by the
  menu's `PopupMenuListener`), and so does Esc.
- **What happens** (`TileEditing.replaceWith`). Refused, with nothing shown, when the two tiles are the same, of
  different contexts, either an enemy part, or the target's own replacement leads back to the source
  (`canReplace`). Otherwise `TileWindows.confirmReplaceWith` shows both thumbnails, the tiles' ids and descriptions
  and the number of stored level scenes and world maps; Cancel changes nothing. OK:
  1. `TileService.markReplaced`: the source's `replacedByTileId` is the target's id, stored at once
     (`TileRepository.updateReplacedBy`, Mongo and Nitrite).
  2. The merge's steps (`mergeInto`, "Linking merges the tile" above): `TileReferenceReplacement` puts the target in
     every cell of every layer holding the source in every stored level scene and world map, behind the progress
     window; every open tab of the context gets `replaceTile`, its import grid included; the tiles linked to the
     source are linked to the target.
  3. The source leaves the palette (`TilePalettes.showTile`), and the open tabs whose import holds the target
     re-route their layers.
- **The rule kept.** `TileRecord.replacedByTileId` / `Tile.replacedByTileId` is nullable: null is a tile never
  replaced, so records stored before the field need no migration. `TileService.findReplacement` follows the chain
  (A replaced by B, B by C: A stands for C) within the tile's context; a loop leads nowhere. A replaced tile is never
  in a palette (`getClassifiedTiles`, `TileTypePalettePanel.addTile`), is never unresolved, and an Import from PNG
  cell with its pixels gets its replacement (`importFromImage`, before the merge target), so the same art never comes
  back. An id is kept rather than the target's sha256: a sha256 is only unique within a context, and replacing
  pixels from the review window changes it; the import still matches by the source's own sha256.
- **Tests:** `TileEditingReplaceWithTest`, `TileReplacementPickerTest`, `TileContextMenuTest`,
  `TileServiceReplacementTest`.

### Copy as New Type (SMB3-133)

The same art can be two tiles: the plain blue of a sky (Background Color) is also the body of a pool (Water).

- **The key.** A tile is identified by its pixels and its type: `(context, sha256, type)` is unique.
  `TileService.tilesByFingerprint` keeps every tile with the same `(context, sha256)` (by id), so no save ever makes
  one tile stand in for another. Stored level scenes and world maps hold tile ids and are never looked up by pixels
  again; only a new Import from PNG is. Replaced, merged and stamped tiles stand for something else and hold no type
  for the key (`getTypesTakenBySamePixels`), so a tile merged into its own copy's object is allowed.
- **The copy.** The third item of a Tiles palette tile's context menu (both palettes), Copy as New Type..., opens
  `TileWindows.chooseTypeToCopyAs`: the tile, and a dropdown of the types of its context (not virtual, not Enemy
  Part), by label, without its own type and the types another tile with its pixels already has
  (`TileEditing.typesToCopyAs`). When none is left, a message says so. OK calls `TileService.copyAsType`: a new id, the
  source's `sha256`, `originalArgbData`, `argbData` and description, the chosen type, and nothing else: no level or map
  object link (a palette tile can only be linked to its own object, keyed by the source's id), no replacement, no
  stamp. The copy joins the palette of its context (`TilePalettes.showTile`). Nothing in any scene changes.
- **Keeping the key.** The Edit Tile window's Type dropdown leaves out the types taken by another tile with the same
  pixels (`TilePropertiesForm.load`). The review window's Replace an Existing Tile list leaves out the tiles whose type
  another tile with the unresolved tile's pixels has (`TileService.canTakePixels`; `replacePixels` refuses them).
  `createCustomTile` (custom level objects and map objects) refuses a taken type with a message in its window. An enemy
  part reuses the Enemy Part tile with its pixels, else the untyped one, else the first other tile with them
  (`createEnemyPartTiles`), as a stamp made from a tile needs.
- **Import from PNG** (level scene and world map). `TileService.findImportCandidates` gives, for a cell's pixels,
  every tile of the context with them, each replaced or merged one as the tile standing for it, no tile twice, and
  an untyped tile only when no other has a type. None: a new untyped tile. One: that tile, as before. Several: the
  cell holds the first until the author chooses, and the result lists one `TileAmbiguity` per pixel pattern (its
  candidates and cells). `ImportedTileChoice.settle` opens `TileWindows.chooseImportedTiles` once, before the tab
  opens: a row per pattern with its thumbnail, its number of cells and a dropdown of candidates read as their type
  (or "Enemy: ..." / "Object: ..." for a tile a stamp stands for), id and description. OK puts each pick in every
  cell of its pattern (`TileImportResult.resolve`), and the router sends it to its type's layer, or the stamp to the
  NPC layer. Cancel stops the import: no tab opens (tiles new to the store stay, untyped). One pick per pattern, so
  one import cannot use the same pixels as two types.
- **Stored data (2026-12-28).** Two groups already shared pixels: tiles 1045 (Panel - Transparent) and 1267 (Cloud),
  which an import of their art now asks about, and the merged map tiles 1170 and 1223 (no question: 1170 stands for
  1223).
- **Tests:** `TileServiceSamePixelsTest`, `TileEditingCopyTest`, `ImportedTileChoiceTest`, `TilePropertiesFormTest`,
  `TileContextMenuTest`.
