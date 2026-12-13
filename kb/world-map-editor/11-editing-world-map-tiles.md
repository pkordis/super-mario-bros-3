<!-- World map editor -->
## 11. Editing world map tiles (SMB3-103)

The shared tile form and save (`kb/editor.md`, section 7) follow the tile's stored context; nothing in the form picks
it.

- **Where**: Edit in the world map Tiles palette's right click menu (inherited from `TileTypePalettePanel`), and
  Tiles > Handle Unresolved..., which lists the untyped tiles of both contexts in one list.
- **The form**: for a `WORLD_MAP` tile the Type dropdown lists the `WORLD_MAP` types, the two interactive object types
  among them, and the level object association section is replaced by the map object one (section 17).
- **The save**: a `WORLD_MAP` tile refreshes the open map tabs, and re-routes those whose import holds it; open
  level scene tabs are left alone. A new type with another world map layer moves the tile in every stored map
  (`WorldMapService.moveTile`) and open map tab (`WorldMapEditorTab.moveTile`, `countTileCellsOutside`) after the same
  confirmation as for scenes, which counts "saved map(s)". Re-typing Rock (Decorations) to Bridge (Paths and Levels)
  is such a move. The tile's context never changes, so it stays in the world map palette.
