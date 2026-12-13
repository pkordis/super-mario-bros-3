<!-- World map editor -->
## 15. Tests
`NitriteWorldMapRepositoryTest`, `WorldMapConverterTest` (the converter and the normalizer), `WorldMapServiceTest`,
`WorldMapLayerType` in `GameEnumHydratorTest`; `WorldMapEditorTabTest` (painting rules with the real map types, and
the import: routing, re-routing a typed tile, Clear dropping the grid, Set Size shifting it),
`WorldMapEditorTabResizeTest` (the shift, the cut content, placements, Clear, the start and end edges), `WorldMapTabsTest` (including a save
after Clear keeping the id, and an import opening untracked), `WorldMapMenuTest` (enablement, Ctrl+Alt+Shift+C,
Ctrl+Alt+I, the menu order), `WorldMapSizeRulesTest`, `WorldMapCatalogTest`, `WorldMapPreviewPanelTest`,
`WorldMapTilePalettePanelTest` (only `WORLD_MAP` tiles, greying, the layer switch on click, each tile to the palette
of its context), `LastEditedReopenerTest`, `TileTypeOwningLayerTest.worldMapLayersTakeOnlyWorldMapTypes`,
`TileTypeGameContextTest` (the owning layers per context, the types per layer, the interactive objects in both
contexts, no level scene painting), `WorldMapImportRouterTest` (routing, interactive objects to Active Map Objects,
the 60% rule both ways, untyped and level scene only tiles left out), `WorldMapImageImporterTest` (new tiles are
`WORLD_MAP`, the bounds refused with nothing stored, the tile size check), `TileEditingTest` (re-routing the map tabs
for an imported map tile, the map layer move confirmed and cancelled, a map tile moving by its map layer),
`TilePropertiesFormTest` (the dropdown per context, the hidden association section), `WorldMapEditorTabTest` (the
tab's `moveTile` and `countTileCellsOutside`), `WorldMapTilePalettePanelTest.aWorldMapTileOffersEdit` and
`TileServiceUnresolvedTilesTest.unresolvedTilesOfBothContexts`. Map NPCs: `EnemyTypeGameContextTest` (the type split),
`TileServiceGameContextTest` (map NPC parts are `WORLD_MAP`, the 16 x 16 check), `WorldMapNpcPalettePanelTest` (only
world map stamps, each stamp to the palette of its context, greying and the layer switch), `WorldMapEditorTabNpcTest`
(placing on the cell, layer and overlap refusals, selecting, moving by a cell, removing, Clear, save and load),
`EnemyTilesGridPanelTest` (the hidden marker), `WorldMapTilePalettePanelTest.mapNpcPartsStayOut`. Start tile:
`WorldMapEditorTabTest` (the Start tiles on every layer, in order), `WorldMapStartTileCheckTest` (one passes, none and
several refused with the cells), `WorldMapMenuTest.saveMapNeedsTheStartTileCheck`. Levels: `LevelNumberOverlayTest` (the font, one and two digits,
the outline, the range), `WorldMapEditorGridLevelNumberTest` (the number over a numbered level tile only),
`NitriteLevelRepositoryTest`, `LevelServiceTest` (round trip, `replaceAll`), `WorldMapEditorTabLevelTest` (which tiles
and NPCs hold a Level, the number rules, erasing, painting over, declining, NPC moves, Set Size, Clear, the status
note), `WorldMapTabsTest` (Levels loaded on open, stored on save), `WorldMapLevelsTableModelTest` (the list rows and
the deletion warning), `WorldMapMenuTest.clearMapWarnsAboutLevels`, `WorldMapServiceTest` (deleting a map deletes its
Levels). Run Map: `WorldMapTestRunTargetTest`, `WorldMapMenuTest.testWorldMapRunsTheActiveMap`, and the runtime's
tests in `kb/world-map-runtime.md`. Shared with level
scenes: `GridResizerTest` (apply, the edge passed on,
refuse, same size, the refusal text, the cut area), `BrowseWindowTest` (needs a display; skipped headless) and
`EditorContentPaneTest` (the palettes per kind of active tab, none for the tester or no tab, the disarm).
