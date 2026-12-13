<!-- Portals -->
## Editor: the warp note block's portal (SMB3-116)

A warp note block (`LevelObjectTypeSingleTiled.NOTE_BLOCK_WARP`) sends the player through its own `IN` portal. The
editor creates that portal with the block and removes it with the block.

- **Which tiles:** a tile is a warp note block when it is of type `OBJECT_INTERACTIVE_SINGLE` and the level object it
  stands for (`LevelObjectService.findByTile`: its link, or else the record with its own id) has the type
  `NOTE_BLOCK_WARP` (`LevelObjectService.isWarpNoteBlock`). A block's type is its record's type name, which
  `LevelObjectRecordCapabilities` hands to `Block` as `blockType`, writing it into the record's own `data` map at
  level load. A record created without any custom data stores `data` as `null` (`LevelObjectCreation`), and the
  warp note block has none, so `enrichData` gives such a record an empty map first.
- **Placing:** painting such a tile on the Interactive Objects layer (`LevelSceneEditorTab.placeWarpNoteBlock`, after
  the overlap refusal of interactive objects) first checks the portal against `validate` (inside the scene, no other
  portal on the cell), then opens `PlacePortalWindow` with `IN` as the only type, shown fixed. **Place** puts the
  tile on the cell and adds the portal: type `IN`, `levelSceneId` the tab's scene id, `coordinates` the block's cell,
  `virtualObjectType` `PORTAL_WARP`, and the description entered. **Cancel** places neither. The same tile painted on
  any other layer is placed as a plain tile, without a portal. A drag does not paint the block (see "No drag
  placement").
- **Drawing:** the portal is drawn on the NPC layer like every portal: a magenta border and `IN`.
- **Lifecycle** (`WarpNoteBlockCapabilities.dropDetachedWarpPortals`, run after every change that can take a block
  off its cell): each block-bound portal whose cell no longer holds a warp note block on the Interactive Objects
  layer is removed. It runs after an erase, a tile painted on any layer, a layer move (`moveTile`, which may
  overwrite the block or take it off the layer), a replacement (`replaceTile`; replacing the block with another warp
  note block keeps the portal), a resize and a re-route of an imported scene. Clear Level Scene and New Level Scene
  empty the portals anyway. A resize moves the portal with the block, like every portal, and a resize that cuts the
  cell is refused first (`findContentCutBy`), or drops both.
- **Stored scenes:** `LevelSceneService.replaceTile` (run by `TileReferenceReplacement`) and `moveTile` do the same
  on the stored portals of each scene they change: they read the scene's portals, keep the block-bound ones whose
  cell still holds a warp note block (looked up through `TileService.findById` and `LevelObjectService`), and write
  the rest back with `PortalService.replaceAll`, which also frees a removed portal's partner.
- **Saving and linking:** the portal is stored with the scene's other portals and is listed in Pipe Portal Linkage
  like any `IN` portal; the linkage needed no change. The editor has no tile move other than the layer move and the
  resize shift, so those are the only ways the block and its portal move.
