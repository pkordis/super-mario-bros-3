<!-- World map editor -->
## 12. NPCs (SMB3-104)

World map NPCs (Hammer Bros, airships, ...) are enemy stamps (`EnemyStamp`) of a world map `EnemyType`, placed on the
Active Map Objects layer as `EnemyPlacement`s. The placing is the level scene's, shared (`kb/editor.md`, sections 8 and
9); what differs is below.

- **Types**: `EnemyType.context`, one `GameContext` per type in the game enum JSON (`"context": "WORLD_MAP"`; a
  `TileType` may have several). The level scene enemies are
  `LEVEL_SCENE`; the world map NPCs are `WORLD_MAP` with no `levelObjectType` and no `mode`: Airship, Battleship,
  Boomerang Bro, Canoe, Coin ship, Fire Bro, Hammer Bro, Hammer Bro Variant (section 19), Help bubble, Lock / Gate
  (section 18), Piranha plant (map), N-Spade, Sledge Bro, Tank,
  White toad house. They match the original game's map objects (dasm, `smb3.asm`, `MAPOBJ_*`): Sledge Bro is its
  "Heavy Bro", and one Airship type covers its regular and World 8 airships.
- **The stored context** (SMB3-131): `EnemyRecord.context` is the type's context, written by `EnemyConverter` on
  every save; the type stays the authority when a stamp is read back. `EnemyRepository.findByContext` (Mongo and
  Nitrite) queries it, and `EnemyStampService.findAllIn(context)` serves each palette from that query (through the
  cache). Stamps saved before had no context: `EnemyStampService.initCache` stores it for every record without one
  on start-up. Some older Mongo records already had it from a one-off edit outside the code.
- **One tile each.** The editor assumes a map NPC is a single 16 x 16 tile, as the original's map objects are.
  Map > NPCs > Create from Image... (`menu.CreateWorldMapNpcFromImageMenuItem`, no shortcut) refuses any other image
  size before the window opens (`TileService.assertSingleTile`, "Invalid NPC Image"). The 1 x 1 rule is a UI
  assumption only: the stamp model and the services take any grid.
- **No rendering starter.** A map NPC is anchored by its only tile, (0, 0). `CreateEnemyFromImageWindow` with
  `WORLD_MAP` lists only the `WORLD_MAP` types and hides the marker (`EnemyTilesGridPanel.hideRenderingStarter`);
  `EditEnemyWindow` for a map NPC offers the pixel remover only, without the tool choice.
- **Part tiles**: `TileService.createEnemyPartTiles(parts, description, WORLD_MAP)` stores the part as an `ENEMY_PART`
  tile with the `WORLD_MAP` context, and reuses only a `WORLD_MAP` tile with the same pixels. Map NPC parts never show
  in the map Tiles palette (`WorldMapTilePalettePanel.addTile`, and `getClassifiedTiles` leaves parts out), and the
  tile form does not offer the enemy type for a world map tile: an NPC is placed from the NPC palette only.
- **The NPC palette** (`map.palette.WorldMapNpcPalettePanel`, second tab of `WorldMapPalettesPane`) and the level scene
  Enemies palette share `EnemyStampPalettePanel`: each lists the stamps whose type belongs to its context
  (`EnemyStampPalettes.addEnemy` sends a new or edited stamp to both, and each keeps its own). An entry
  (`WorldMapEnemyButton`) is greyed while Active Map Objects is not the active layer; a click switches to it through
  `WorldMapActiveLayerMenu.activate`, then arms the NPC. Without a map tab the entries are disabled. Edit is in the
  entry's right click menu.
- **Placing** (`WorldMapEditorTab`, `WorldMapEditorGrid`): with an NPC armed, a left press or drag places it exactly on
  the cell (`placeArmedEnemyAt`, `EnemyCapabilities.placedAt`), as in the level scene editor.
  Only on Active Map Objects, and only while that layer shows (`isNpcLayerActive`). Refused off the map and over
  another NPC, which blinks (`BlockerFlash`). The preview is the NPC at half opacity on the hovered cell.
- **Selecting and moving**: a left press selects the NPC under it (cyan border); the arrow keys move it one cell
  (16 level pixels, no Shift step), refused over another NPC or off the map; Escape drops the selection. A right click
  removes the NPC under it, or else empties the cell of the active layer.
- **Storage**: the Active Map Objects layer's `enemyPlacements` (section 3), saved and loaded with the map. Resize,
  Clear Map and the content cut of Set Size handle them (section 7), and drop the selection.
