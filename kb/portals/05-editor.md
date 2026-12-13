<!-- Portals -->
## Editor

- **Palette:** the third `LevelScenePalettesPane` tab, `VirtualObjectsPalettePanel`, holds one `VirtualObjectButton` per
  `VirtualObjectType`. The stamp is the real footprint at `TILE_SIZE` (64 px) per cell, transparent, with a 4 px
  border in the type's colour. Buttons are `LayerGatedToggleButton`s owned by the NPC layer, so arming one switches to
  that layer, and leaving it releases the stamp. `ActiveLayerMenu.activate` re-syncs this panel too.
- **Placing:** `LevelSceneEditorTab.paintTile` checks an armed virtual object first and dispatches on its `kind`; a
  `PORTAL` goes to `placePortal`. The clicked cell is the anchor.
  `PortalPlacementRules.validate` runs before anything is asked; a broken rule is shown through
  `PortalPrompt.warn(parent, type, reason)` ("Cannot Place Pipe Portal" / "Cannot Place Warp Portal"). Otherwise
  `PortalPrompt.ask(parent, type, anchor, offeredTypes(type))` opens `PlacePortalWindow` ("Place Pipe Portal" or
  "Place Warp Portal"; the type combo lists the offered types and opens on the first, description optional) and
  **Place** adds the portal to `tab.portals`.
- **Free warp portals:** `PORTAL_WARP` has its own palette button like every `VirtualObjectType`. From the palette it
  goes on any cell inside the scene that no other portal covers, with no pipe under it, as `OUT` or `IN_AND_OUT`.
- **No drag placement:** `LevelSceneEditorGrid` ignores drags while `LevelSceneEditorTab.placesOnPressOnly()`: a
  virtual object is armed, or a warp note block is armed for the Interactive Objects layer. Either would open a
  window per cell.
- **Removing:** right-click with the NPC layer active removes the portal under the cursor and leaves the NPC tiles
  alone, except a warp note block's own portal, which stays; elsewhere right-click erases as usual.
- **Dialogs behind a bean:** the tab reaches the window and the warning only through `PortalPrompt`
  (`getBean`), so tests stub it instead of opening Swing windows.
- **Drawing:** after the tiles, grid lines and markers, each portal gets a 4 px rectangle in its colour around all its
  cells. Portals are drawn only while the NPC layer is visible.
- **Tab ↔ scene:** `LevelSceneEditorTabFactory.fromLevelSceneEditor` / `fromScene` copy the list both ways (a fresh
  list each time, so tab edits never leak into a loaded scene). `newScene` and `clearScene` empty it.
- **Type label:** each portal's `PortalType.shortLabel` (`IN`, `OUT`, `I/O`) is centred inside its border; the
  palette shows none, because the type is only chosen after placing.
