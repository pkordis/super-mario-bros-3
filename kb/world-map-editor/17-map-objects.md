<!-- World map editor -->
## 17. Map objects (SMB3-108)

A world map object is a world map tile that animates on the running map (`kb/world-map-runtime.md`, section 8). It
is a `WorldMapObjectRecord` (`id`, `type`, `description`, `data`) in its own `worldMapObjects` collection
(`WorldMapObjectRepository`, Mongo and Nitrite, `WorldMapObjectService` with a cache), typed by the game enum
`WorldMapObjectTypeSingleTiled` (JSON: `label`, `tileType`, the world map type its tile is stored with).

- **Map > Create Custom Map Object...** (`menu.CreateCustomWorldMapObjectMenuItem`, after the NPCs menu) picks a PNG
  that must be one tile (`TileService.assertSingleTile`, "Invalid Tile Size" otherwise), then opens
  `map.object.CreateCustomWorldMapObjectWindow`: the transparency editor shared with Create Custom Level Object, the
  type dropdown, a description and the custom data table. Create (`map.object.WorldMapObjectCreation.create`) stores
  a `WORLD_MAP` tile of the type's `tileType` (`TileService.createCustomTile`) and the record with the tile's id, and
  adds the tile to the world map Tiles palette. Unlike Create Custom Level Object there is no first Single / Multi
  Tiled dialog: its other choices are not built, so the menu goes to the PNG at once, as Map > NPCs > Create from
  Image does.
- **Any layer but Background.** `TileType.canBeWorldMapObject()`: a `WORLD_MAP` type whose layer is not Background.
  A type whose tile type fails it is left out of the dropdown, and `create` refuses it with an
  `IllegalArgumentException` before anything is stored ("... a world map object goes on any layer but Background.").
- **The tile form** (`kb/editor.md`, section 7) shows **Associate with existing map object**
  (`tile.edit.WorldMapObjectAssociationPanel`) for a world map tile whose type passes `canBeWorldMapObject`, in place of
  the level object section; for a Background or untyped map tile it shows neither. Its dropdown lists the map objects
  of a known type (`WorldMapObjectService.getWorldMapObjects`, by label then id) and None. Link
  (`TileEditing.associateWorldMapObject`) gives the tile the type of the map object's own tile and keeps its
  description; a link to another tile's map object merges the tile into that tile (`kb/editor.md`, "Linking merges
  the tile"). None with a link shows Unlink. A linked tile opens on the section. Setting the tile properties clears the link, as for
  level scene tiles.
- **The link** is the tile's `levelObjectId`, which for a `WORLD_MAP` tile names a map object record. A tile stands for
  its linked record, or else the record with its own id (`WorldMapObjectService.findByTile`), as for level objects.
- **Tests**: `WorldMapObjectCreationTest` (the tile and the record, the Background refusal, which tile types qualify),
  `WorldMapObjectServiceTest`, `NitriteWorldMapObjectRepositoryTest`, `TilePropertiesFormTest` (the map object section
  shown, hidden for Background, linking), `WorldMapMenuTest.theMenuOrder`, `WorldMapObjectTypeSingleTiled` in
  `GameEnumHydratorTest`.
