package house.x1337.app.smb3.ui.editor.level.tile.edit;

import house.x1337.app.smb3.enumeration.GameContext;
import house.x1337.app.smb3.enumeration.TileType;
import house.x1337.app.smb3.model.game.ColorVariant;
import house.x1337.app.smb3.model.repository.LevelObjectRecord;
import house.x1337.app.smb3.model.repository.WorldMapObjectRecord;
import house.x1337.app.smb3.model.service.TileMoveSummary;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.service.LevelObjectService;
import house.x1337.app.smb3.service.LevelSceneService;
import house.x1337.app.smb3.service.TileReferenceReplacement;
import house.x1337.app.smb3.service.TileService;
import house.x1337.app.smb3.service.WorldMapService;
import house.x1337.app.smb3.ui.editor.level.tab.LevelSceneEditorTab;
import house.x1337.app.smb3.ui.editor.level.tab.LevelSceneTabs;
import house.x1337.app.smb3.ui.editor.level.tile.edit.LevelObjectAssociation.Copy;
import house.x1337.app.smb3.ui.editor.level.tile.edit.LevelObjectAssociation.Link;
import house.x1337.app.smb3.ui.editor.level.tile.edit.LevelObjectAssociation.Unlink;
import house.x1337.app.smb3.ui.editor.level.tile.palette.TilePalettes;
import house.x1337.app.smb3.ui.editor.map.tab.WorldMapEditorTab;
import house.x1337.app.smb3.ui.editor.map.tab.WorldMapTabs;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

import static house.x1337.app.smb3.enumeration.GameContext.LEVEL_SCENE;
import static house.x1337.app.smb3.enumeration.GameContext.WORLD_MAP;
import static house.x1337.app.smb3.enumeration.LevelObjectTypeSingleTiled.QUESTION_BLOCK;
import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.INTERACTIVE_OBJECTS;
import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.STATIC_ENVIRONMENT;
import static house.x1337.app.smb3.enumeration.TileType.MAP_BRIDGE;
import static house.x1337.app.smb3.enumeration.TileType.MAP_PATH;
import static house.x1337.app.smb3.enumeration.TileType.MAP_ROCK;
import static house.x1337.app.smb3.enumeration.TileType.OBJECT_INTERACTIVE_SINGLE;
import static house.x1337.app.smb3.enumeration.TileType.SOLID;
import static house.x1337.app.smb3.enumeration.TileType.SOLID_RAMP_STEEP_RISING;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.DECORATIONS;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.PATHS_AND_LEVELS;
import static house.x1337.app.smb3.enumeration.WorldMapObjectTypeSingleTiled.DANCING_BUSH;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.entry;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Saving a tile from either tile window: the tile store, the palette and the open tabs of the tile's context follow,
 * and a type of another layer moves the tile in every stored scene or map and open tab once the author confirms.
 */
class TileEditingTest {
    private static final int TILE_ID = 1042;
    private static final int OBJECT_ID = 1500;

    private final TileService tileService = mock(TileService.class);
    private final LevelObjectService levelObjectService = mock(LevelObjectService.class);
    private final LevelSceneService levelSceneService = mock(LevelSceneService.class);
    private final LevelSceneTabs levelSceneTabs = mock(LevelSceneTabs.class);
    private final TilePalettes tilePalettes = mock(TilePalettes.class);
    private final TileWindows tileWindows = mock(TileWindows.class);
    private final LevelSceneEditorTab importedTab = mock(LevelSceneEditorTab.class);
    private final LevelSceneEditorTab storedTab = mock(LevelSceneEditorTab.class);
    private final WorldMapTabs worldMapTabs = mock(WorldMapTabs.class);
    private final WorldMapEditorTab importedMapTab = mock(WorldMapEditorTab.class);
    private final WorldMapEditorTab storedMapTab = mock(WorldMapEditorTab.class);
    private final WorldMapService worldMapService = mock(WorldMapService.class);
    private final TileReferenceReplacement tileReferenceReplacement = mock(TileReferenceReplacement.class);
    private final TileEditing tileEditing = new TileEditing(
        tileService,
        levelObjectService,
        levelSceneService,
        levelSceneTabs,
        tilePalettes,
        tileWindows,
        worldMapTabs,
        worldMapService,
        tileReferenceReplacement
    );

    @BeforeEach
    void prepare() {
        when(levelSceneTabs.getLevelSceneTabs()).thenReturn(List.of(importedTab, storedTab));
        when(importedTab.importsTile(TILE_ID)).thenReturn(true);
        when(worldMapTabs.getWorldMapTabs()).thenReturn(List.of(importedMapTab, storedMapTab));
        when(importedMapTab.importsTile(TILE_ID)).thenReturn(true);
        when(levelSceneService.countTileCellsOutside(anyInt(), any())).thenReturn(new TileMoveSummary(0, 0));
        when(worldMapService.countTileCellsOutside(anyInt(), any())).thenReturn(new TileMoveSummary(0, 0));
    }

    @Test
    @DisplayName("A save stores the tile, shows it in the palettes and refreshes the open level scene tabs only")
    void aSaveReachesEverything() {
        // Prepare
        final Tile tile = tile(SOLID);

        // Execute
        final boolean saved = tileEditing.save(null, tile, new TileChanges(SOLID_RAMP_STEEP_RISING, "Slope", null));

        // Verify
        assertThat(saved).isTrue();
        assertThat(tile.getType()).isEqualTo(SOLID_RAMP_STEEP_RISING);
        assertThat(tile.getDescription()).isEqualTo("Slope");
        verify(tileService).updateTile(tile);
        verify(tilePalettes).showTile(tile);
        verify(importedTab).refreshTile(tile);
        verify(storedTab).refreshTile(tile);
        verify(importedTab).reRouteImportedLayers();
        verify(storedTab, never()).reRouteImportedLayers();
        verifyNoInteractions(importedMapTab, storedMapTab);
    }

    @Test
    @DisplayName("Typing an imported world map tile re-routes the map tabs whose import holds it, and no scene tab")
    void typingAnImportedMapTileReRoutesTheMapTabs() {
        // Prepare
        final Tile tile = mapTile(null);

        // Execute
        final boolean saved = tileEditing.save(null, tile, new TileChanges(MAP_PATH, null, null));

        // Verify
        assertThat(saved).isTrue();
        assertThat(tile.getType()).isEqualTo(MAP_PATH);
        assertThat(tile.getContext()).as("Editing never changes the context").isEqualTo(WORLD_MAP);
        verify(tilePalettes).showTile(tile);
        verify(importedMapTab).refreshTile(tile);
        verify(storedMapTab).refreshTile(tile);
        verify(importedMapTab).reRouteImportedLayers();
        verify(storedMapTab, never()).reRouteImportedLayers();
        verifyNoInteractions(levelSceneService, importedTab, storedTab, tileWindows);
        verify(worldMapService, never()).moveTile(anyInt(), any());
    }

    @Test
    @DisplayName("A world map type of another map layer asks first, then moves the tile in the stored and open maps")
    void anotherMapLayerMovesTheTileOnceConfirmed() {
        // Prepare
        final Tile tile = mapTile(MAP_ROCK);
        when(worldMapService.countTileCellsOutside(TILE_ID, PATHS_AND_LEVELS)).thenReturn(new TileMoveSummary(1, 4));
        when(storedMapTab.countTileCellsOutside(TILE_ID, PATHS_AND_LEVELS)).thenReturn(2);
        when(tileWindows.confirmLayerMove(any(), anyString())).thenReturn(true);

        // Execute
        final boolean saved = tileEditing.save(null, tile, new TileChanges(MAP_BRIDGE, null, null));

        // Verify
        assertThat(saved).isTrue();
        verify(tileWindows).confirmLayerMove(null, tileEditing.layerMoveMessage(
            DECORATIONS.getLabel(),
            PATHS_AND_LEVELS.getLabel(),
            "map",
            new TileMoveSummary(1, 4),
            2
        ));
        verify(tileService).updateTile(tile);
        verify(worldMapService).moveTile(TILE_ID, PATHS_AND_LEVELS);
        verify(importedMapTab).moveTile(tile, PATHS_AND_LEVELS);
        verify(storedMapTab).moveTile(tile, PATHS_AND_LEVELS);
        verifyNoInteractions(levelSceneService);
    }

    @Test
    @DisplayName("Cancelling a world map move changes nothing at all")
    void cancellingAMapMoveChangesNothing() {
        // Prepare
        final Tile tile = mapTile(MAP_ROCK);
        when(storedMapTab.countTileCellsOutside(TILE_ID, PATHS_AND_LEVELS)).thenReturn(1);
        when(tileWindows.confirmLayerMove(any(), anyString())).thenReturn(false);

        // Execute
        final boolean saved = tileEditing.save(null, tile, new TileChanges(MAP_BRIDGE, "Bridge", null));

        // Verify
        assertThat(saved).isFalse();
        assertThat(tile.getType()).isEqualTo(MAP_ROCK);
        verifyNoInteractions(tileService, tilePalettes);
        verify(worldMapService, never()).moveTile(anyInt(), any());
        verify(storedMapTab, never()).moveTile(any(), any());
    }

    @Test
    @DisplayName("An interactive object on a world map moves by its world map layer, not its level scene one")
    void aWorldMapTileMovesByItsMapLayer() {
        // Prepare
        final Tile tile = mapTile(OBJECT_INTERACTIVE_SINGLE);

        // Execute
        tileEditing.save(null, tile, new TileChanges(SOLID, null, null));

        // Verify
        verifyNoInteractions(levelSceneService, tileWindows);
        verify(worldMapService, never()).moveTile(anyInt(), any());
    }

    @Test
    @DisplayName("A type of the same layer moves nothing and asks nothing")
    void aSameLayerTypeMovesNothing() {
        // Execute
        tileEditing.save(null, tile(SOLID), new TileChanges(SOLID_RAMP_STEEP_RISING, null, null));

        // Verify
        verifyNoInteractions(tileWindows);
        verify(levelSceneService, never()).moveTile(anyInt(), any());
        verify(storedTab, never()).moveTile(any(), any());
    }

    @Test
    @DisplayName("A type of another layer asks first, then moves the tile in the stored scenes and every open tab")
    void anotherLayerMovesTheTileOnceConfirmed() {
        // Prepare
        final Tile tile = tile(SOLID);
        when(levelSceneService.countTileCellsOutside(TILE_ID, INTERACTIVE_OBJECTS))
            .thenReturn(new TileMoveSummary(2, 7));
        when(storedTab.countTileCellsOutside(TILE_ID, INTERACTIVE_OBJECTS)).thenReturn(3);
        when(tileWindows.confirmLayerMove(any(), anyString())).thenReturn(true);

        // Execute
        final boolean saved = tileEditing.save(null, tile, new TileChanges(OBJECT_INTERACTIVE_SINGLE, null, null));

        // Verify
        assertThat(saved).isTrue();
        verify(tileWindows).confirmLayerMove(null, tileEditing.layerMoveMessage(
            STATIC_ENVIRONMENT.getLabel(),
            INTERACTIVE_OBJECTS.getLabel(),
            "scene",
            new TileMoveSummary(2, 7),
            3
        ));
        verify(tileService).updateTile(tile);
        verify(levelSceneService).moveTile(TILE_ID, INTERACTIVE_OBJECTS);
        verify(importedTab).moveTile(tile, INTERACTIVE_OBJECTS);
        verify(storedTab).moveTile(tile, INTERACTIVE_OBJECTS);
    }

    @Test
    @DisplayName("Cancelling the move changes nothing at all")
    void cancellingTheMoveChangesNothing() {
        // Prepare
        final Tile tile = tile(SOLID);
        when(storedTab.countTileCellsOutside(TILE_ID, INTERACTIVE_OBJECTS)).thenReturn(1);
        when(tileWindows.confirmLayerMove(any(), anyString())).thenReturn(false);

        // Execute
        final boolean saved = tileEditing.save(null, tile, new TileChanges(OBJECT_INTERACTIVE_SINGLE, "Brick", null));

        // Verify
        assertThat(saved).isFalse();
        assertThat(tile.getType()).isEqualTo(SOLID);
        assertThat(tile.getDescription()).isNull();
        verifyNoInteractions(tileService, tilePalettes);
        verify(levelSceneService, never()).moveTile(anyInt(), any());
        verify(storedTab, never()).moveTile(any(), any());
    }

    @Test
    @DisplayName("A tile placed nowhere changes layer without a confirmation")
    void aTilePlacedNowhereNeedsNoConfirmation() {
        // Execute
        final TileChanges changes = new TileChanges(OBJECT_INTERACTIVE_SINGLE, null, null);
        final boolean saved = tileEditing.save(null, tile(SOLID), changes);

        // Verify
        assertThat(saved).isTrue();
        verifyNoInteractions(tileWindows);
    }

    @Test
    @DisplayName("A tile getting its first type moves nothing: it was never stored in a layer")
    void aFirstTypeMovesNothing() {
        // Prepare
        final Tile tile = tile(null);

        // Execute
        tileEditing.save(null, tile, new TileChanges(OBJECT_INTERACTIVE_SINGLE, null, null));

        // Verify
        assertThat(tile.getType()).isEqualTo(OBJECT_INTERACTIVE_SINGLE);
        verifyNoInteractions(tileWindows);
        verify(levelSceneService, never()).moveTile(anyInt(), any());
        verify(tilePalettes).showTile(tile);
    }

    @Test
    @DisplayName("The confirmation names both layers and the cells it changes")
    void theConfirmationExplainsTheMove() {
        // Execute
        final String message = tileEditing.layerMoveMessage(
            STATIC_ENVIRONMENT.getLabel(),
            INTERACTIVE_OBJECTS.getLabel(),
            "scene",
            new TileMoveSummary(2, 7),
            3
        );

        // Verify
        assertThat(message)
            .contains(STATIC_ENVIRONMENT.getLabel())
            .contains(INTERACTIVE_OBJECTS.getLabel())
            .contains("7 cell(s) in 2 saved scene(s)")
            .contains("3 cell(s) in the open tabs");
    }

    @Test
    @DisplayName("Linking takes the type of the level object's tile, keeps the description and sets the link")
    void aLinkTakesTheTypeOfTheLevelObjectTile() {
        // Prepare
        final Tile tile = tile(null);
        tile.setDescription("Blue ground");
        final int[] pixels = {1, 2, 3};
        when(tileService.findById(OBJECT_ID)).thenReturn(Optional.of(Tile.builder().id(OBJECT_ID).type(SOLID).build()));

        // Execute
        final boolean saved = tileEditing.associate(null, tile, pixels, new Link(levelObject()));

        // Verify
        assertThat(saved).isTrue();
        assertThat(tile.getLevelObjectId()).isEqualTo(OBJECT_ID);
        assertThat(tile.getType()).isEqualTo(SOLID);
        assertThat(tile.getDescription()).isEqualTo("Blue ground");
        assertThat(tile.getArgbData()).isSameAs(pixels);
        verify(tileService).updateTile(tile);
        verify(tilePalettes).showTile(tile);
        verify(levelObjectService, never()).upsert(any());
    }

    @Test
    @DisplayName("A level object without a typed tile of its own makes the linked tile an interactive single object")
    void aLinkDefaultsToAnInteractiveSingleObject() {
        // Prepare
        final Tile tile = tile(null);
        when(tileService.findById(OBJECT_ID)).thenReturn(Optional.empty());

        // Execute
        tileEditing.associate(null, tile, null, new Link(levelObject()));

        // Verify
        assertThat(tile.getType()).isEqualTo(OBJECT_INTERACTIVE_SINGLE);
        assertThat(tile.getLevelObjectId()).isEqualTo(OBJECT_ID);
    }

    @Test
    @DisplayName("A copy is stored under the tile's id with the source's type and the edited description, data and"
        + " color variant")
    void aCopyIsStoredUnderTheTileId() {
        // Prepare
        final Tile tile = tile(null);
        final LevelObjectRecord source = levelObject();
        final Copy copy = new Copy(source, "Blue question block", Map.of("reward", "MUSHROOM"), new ColorVariant(2));

        // Execute
        final boolean saved = tileEditing.associate(null, tile, null, copy);

        // Verify
        final ArgumentCaptor<LevelObjectRecord> stored = ArgumentCaptor.forClass(LevelObjectRecord.class);
        verify(levelObjectService).upsert(stored.capture());
        assertThat(saved).isTrue();
        assertThat(stored.getValue().getId()).isEqualTo(TILE_ID);
        assertThat(stored.getValue().getType()).isEqualTo(QUESTION_BLOCK.name());
        assertThat(stored.getValue().getDescription()).isEqualTo("Blue question block");
        assertThat(stored.getValue().getData()).containsExactly(entry("reward", "MUSHROOM"));
        assertThat(stored.getValue().colorVariant()).isEqualTo(new ColorVariant(2));
        assertThat(tile.getLevelObjectId()).isEqualTo(TILE_ID);
        assertThat(source.getDescription()).as("The source is left as it was").isEqualTo("Question block");
        assertThat(source.getData()).containsExactly(entry("reward", "COIN"));
    }

    @Test
    @DisplayName("A copy replacing a level object other tiles are linked to asks first, and a cancel changes nothing")
    void aCopyOverALinkedLevelObjectAsksFirst() {
        // Prepare
        final Tile tile = tile(OBJECT_INTERACTIVE_SINGLE);
        final Tile otherTile = Tile.builder().id(2000).levelObjectId(TILE_ID).build();
        when(tileService.getTilesLinkedTo(TILE_ID)).thenReturn(List.of(otherTile));
        when(tileWindows.confirmLevelObjectReplacement(any(), anyString())).thenReturn(false);

        // Execute
        final Copy copy = new Copy(levelObject(), null, Map.of(), ColorVariant.DEFAULT);
        final boolean saved = tileEditing.associate(null, tile, null, copy);

        // Verify
        assertThat(saved).isFalse();
        verify(tileWindows).confirmLevelObjectReplacement(null, tileEditing.replacementMessage(1));
        verifyNoInteractions(levelObjectService, tilePalettes);
        verify(tileService, never()).updateTile(any());
        assertThat(tile.getLevelObjectId()).isNull();
    }

    @Test
    @DisplayName("A copy whose layer move is cancelled stores no level object")
    void aCancelledMoveStoresNoCopy() {
        // Prepare
        final Tile tile = tile(SOLID);
        when(storedTab.countTileCellsOutside(TILE_ID, INTERACTIVE_OBJECTS)).thenReturn(1);
        when(tileWindows.confirmLayerMove(any(), anyString())).thenReturn(false);

        // Execute
        final Copy copy = new Copy(levelObject(), null, Map.of(), ColorVariant.DEFAULT);
        final boolean saved = tileEditing.associate(null, tile, null, copy);

        // Verify
        assertThat(saved).isFalse();
        verifyNoInteractions(levelObjectService);
        assertThat(tile.getType()).isEqualTo(SOLID);
    }

    @Test
    @DisplayName("Set stores the tile's own level object as edited, and none when the layer move is cancelled")
    void setStoresTheOwnLevelObjectOnceConfirmed() {
        // Prepare
        final LevelObjectRecord own = LevelObjectRecord.builder().id(TILE_ID).type(QUESTION_BLOCK.name()).build();
        final Tile tile = tile(OBJECT_INTERACTIVE_SINGLE);
        final Tile movedTile = tile(SOLID);
        when(storedTab.countTileCellsOutside(TILE_ID, INTERACTIVE_OBJECTS)).thenReturn(1);
        when(tileWindows.confirmLayerMove(any(), anyString())).thenReturn(false);
        final TileChanges changes = new TileChanges(OBJECT_INTERACTIVE_SINGLE, null, null);

        // Execute
        final boolean saved = tileEditing.save(null, tile, changes, own);
        final boolean cancelled = tileEditing.save(null, movedTile, changes, own);

        // Verify
        assertThat(saved).isTrue();
        assertThat(cancelled).isFalse();
        verify(levelObjectService).upsert(own);
    }

    @Test
    @DisplayName("Unlinking clears the link and keeps the tile's type and description")
    void unlinkingKeepsTheTypeAndDescription() {
        // Prepare
        final Tile tile = linkedTile();

        // Execute
        final boolean saved = tileEditing.associate(null, tile, null, new Unlink());

        // Verify
        assertThat(saved).isTrue();
        assertThat(tile.getLevelObjectId()).isNull();
        assertThat(tile.getType()).isEqualTo(OBJECT_INTERACTIVE_SINGLE);
        assertThat(tile.getDescription()).isEqualTo("Brick");
        verify(tileService).updateTile(tile);
    }

    @Test
    @DisplayName("Setting a linked tile's properties clears its link")
    void settingPropertiesClearsTheLink() {
        // Prepare
        final Tile tile = linkedTile();

        // Execute
        tileEditing.save(null, tile, new TileChanges(OBJECT_INTERACTIVE_SINGLE, "Brick", null));

        // Verify
        assertThat(tile.getLevelObjectId()).isNull();
    }

    @Test
    @DisplayName("Linking to another tile's object asks first, and a cancel leaves everything as it was")
    void aMergeCancelledChangesNothing() {
        // Prepare
        final Tile tile = tile(SOLID);
        final Tile target = objectTile(LEVEL_SCENE, OBJECT_INTERACTIVE_SINGLE);
        when(tileService.findById(OBJECT_ID)).thenReturn(Optional.of(target));
        when(tileReferenceReplacement.countAreas()).thenReturn(5);
        when(tileWindows.confirmReferenceUpdate(any(), anyString())).thenReturn(false);

        // Execute
        final boolean saved = tileEditing.associate(null, tile, null, new Link(levelObject()));

        // Verify
        assertThat(saved).as("The Edit Tile window stays open").isFalse();
        assertThat(tile.getType()).isEqualTo(SOLID);
        assertThat(tile.getLevelObjectId()).isNull();
        verify(tileService, never()).updateTile(any());
        verify(tileWindows, never()).showReferenceUpdate(any(), anyInt(), any());
        verify(tileReferenceReplacement, never()).replace(anyInt(), anyInt(), any());
    }

    @Test
    @DisplayName("A confirmed merge links the tile, replaces it everywhere and moves the tiles linked to it over")
    void aConfirmedMergeReplacesTheTileEverywhere() {
        // Prepare
        final Tile tile = tile(SOLID);
        final Tile target = objectTile(LEVEL_SCENE, OBJECT_INTERACTIVE_SINGLE);
        final Tile linkedToTile = Tile.builder().id(TILE_ID + 1).context(LEVEL_SCENE).levelObjectId(TILE_ID).build();
        when(tileService.findById(OBJECT_ID)).thenReturn(Optional.of(target));
        when(tileService.getTilesLinkedTo(TILE_ID)).thenReturn(List.of(tile, linkedToTile));
        when(tileReferenceReplacement.countAreas()).thenReturn(5);
        when(tileWindows.confirmReferenceUpdate(any(), anyString())).thenReturn(true);
        runTheReferenceUpdate();

        // Execute
        final boolean saved = tileEditing.associate(null, tile, null, new Link(levelObject()));

        // Verify
        assertThat(saved).isTrue();
        assertThat(tile.getType()).isEqualTo(OBJECT_INTERACTIVE_SINGLE);
        assertThat(tile.getLevelObjectId()).isEqualTo(OBJECT_ID);
        final InOrder order = inOrder(tileService, tileWindows, tileReferenceReplacement, importedTab);
        order.verify(tileService).updateTile(tile);
        order.verify(tileWindows).showReferenceUpdate(any(), eq(5), any());
        order.verify(tileReferenceReplacement).replace(eq(TILE_ID), eq(OBJECT_ID), any());
        order.verify(importedTab).replaceTile(tile, target);
        verify(storedTab).replaceTile(tile, target);
        verify(storedMapTab, never()).replaceTile(any(), any());
        assertThat(linkedToTile.getLevelObjectId()).isEqualTo(OBJECT_ID);
        verify(tileService).updateTile(linkedToTile);
    }

    @Test
    @DisplayName("A world map tile linked to another tile's map object takes its type and is replaced in the maps")
    void aWorldMapMergeReplacesTheTileInTheMaps() {
        // Prepare
        final Tile tile = mapTile(MAP_ROCK);
        final Tile target = objectTile(WORLD_MAP, MAP_BRIDGE);
        when(tileService.findById(OBJECT_ID)).thenReturn(Optional.of(target));
        when(tileWindows.confirmReferenceUpdate(any(), anyString())).thenReturn(true);
        when(tileWindows.confirmLayerMove(any(), anyString())).thenReturn(true);
        runTheReferenceUpdate();

        // Execute
        final boolean saved = tileEditing.associateWorldMapObject(null, tile, null, mapObject());

        // Verify
        assertThat(saved).isTrue();
        assertThat(tile.getType()).isEqualTo(MAP_BRIDGE);
        assertThat(tile.getLevelObjectId()).isEqualTo(OBJECT_ID);
        verify(tileReferenceReplacement).replace(eq(TILE_ID), eq(OBJECT_ID), any());
        verify(storedMapTab).replaceTile(tile, target);
        verify(storedTab, never()).replaceTile(any(), any());
    }

    @Test
    @DisplayName("Linking a world map tile to its own map object merges nothing, and None unlinks it")
    void aWorldMapLinkToItsOwnObject() {
        // Prepare
        final Tile tile = mapTile(MAP_ROCK);
        when(tileService.findById(TILE_ID)).thenReturn(Optional.of(tile));
        final WorldMapObjectRecord own = WorldMapObjectRecord.builder().id(TILE_ID).type(DANCING_BUSH.name()).build();

        // Execute
        final boolean linked = tileEditing.associateWorldMapObject(null, tile, null, own);
        final Integer link = tile.getLevelObjectId();
        final boolean unlinked = tileEditing.associateWorldMapObject(null, tile, null, null);

        // Verify
        assertThat(linked).isTrue();
        assertThat(link).isEqualTo(TILE_ID);
        assertThat(unlinked).isTrue();
        assertThat(tile.getLevelObjectId()).isNull();
        assertThat(tile.getType()).isEqualTo(MAP_ROCK);
        verify(tileWindows, never()).confirmReferenceUpdate(any(), anyString());
    }

    @Test
    @DisplayName("The reference update message names both tiles and the areas it updates")
    void theReferenceUpdateMessage() {
        // Execute
        final String message = tileEditing.referenceUpdateMessage(tile(SOLID), objectTile(LEVEL_SCENE, SOLID), 7);

        // Verify
        assertThat(message)
            .contains("#" + TILE_ID, "#" + OBJECT_ID, "7 saved level scene(s) and world map(s)", "leaves the palette");
    }

    @Test
    @DisplayName("Replacing gives the typed tile the new pixels, shows it, and puts it in the open scene tabs")
    void replacingReachesThePaletteAndTheOpenSceneTabs() {
        // Prepare
        final Tile unresolved = tile(null);
        final Tile target = objectTile(LEVEL_SCENE, SOLID);
        final int[] pixels = {1, 2, 3};
        when(tileWindows.confirmTileReplacement(any(), anyString())).thenReturn(true);
        when(storedTab.importsTile(OBJECT_ID)).thenReturn(true);

        // Execute
        final boolean replaced = tileEditing.replace(null, unresolved, target, pixels);

        // Verify
        assertThat(replaced).isTrue();
        final InOrder inOrder = inOrder(tileService, tilePalettes, storedTab);
        inOrder.verify(tileService).replacePixels(target, unresolved, pixels);
        inOrder.verify(tilePalettes).showTile(target);
        inOrder.verify(storedTab).replaceTile(unresolved, target);
        inOrder.verify(storedTab).reRouteImportedLayers();
        verify(importedTab).replaceTile(unresolved, target);
        verify(importedTab, never()).reRouteImportedLayers();
        verifyNoInteractions(importedMapTab, storedMapTab, tileReferenceReplacement);
    }

    @Test
    @DisplayName("Replacing with a world map tile puts the typed tile in the open map tabs only")
    void replacingAMapTileReachesTheMapTabs() {
        // Prepare
        final Tile unresolved = mapTile(null);
        final Tile target = objectTile(WORLD_MAP, MAP_PATH);
        when(tileWindows.confirmTileReplacement(any(), anyString())).thenReturn(true);

        // Execute
        tileEditing.replace(null, unresolved, target, null);

        // Verify
        verify(importedMapTab).replaceTile(unresolved, target);
        verify(storedMapTab).replaceTile(unresolved, target);
        verifyNoInteractions(importedTab, storedTab);
    }

    @Test
    @DisplayName("Cancelling the replacement changes nothing")
    void cancellingTheReplacementChangesNothing() {
        // Prepare
        when(tileWindows.confirmTileReplacement(any(), anyString())).thenReturn(false);

        // Execute
        final boolean replaced = tileEditing.replace(null, tile(null), objectTile(LEVEL_SCENE, SOLID), null);

        // Verify
        assertThat(replaced).isFalse();
        verifyNoInteractions(tileService, tilePalettes, importedTab, storedTab);
    }

    @Test
    @DisplayName("The replacement message names both tiles and the typed tile's type")
    void theReplacementMessageNamesBothTiles() {
        // Execute
        final String message = tileEditing.tileReplacementMessage(tile(null), objectTile(LEVEL_SCENE, SOLID));

        // Verify
        assertThat(message).contains("#" + TILE_ID, "#" + OBJECT_ID, SOLID.getLabel(), "is deleted");
    }

    private void runTheReferenceUpdate() {
        doAnswer(invocation -> {
            invocation.<Consumer<IntConsumer>>getArgument(2).accept(done -> { });
            return null;
        }).when(tileWindows).showReferenceUpdate(any(), anyInt(), any());
    }

    private Tile objectTile(final GameContext context, final TileType type) {
        return Tile.builder().id(OBJECT_ID).type(type).context(context).build();
    }

    private WorldMapObjectRecord mapObject() {
        return WorldMapObjectRecord.builder().id(OBJECT_ID).type(DANCING_BUSH.name()).build();
    }

    private Tile tile(final TileType type) {
        return Tile.builder().id(TILE_ID).type(type).context(LEVEL_SCENE).build();
    }

    private Tile mapTile(final TileType type) {
        return Tile.builder().id(TILE_ID).type(type).context(WORLD_MAP).build();
    }

    private Tile linkedTile() {
        return Tile.builder().id(TILE_ID).type(OBJECT_INTERACTIVE_SINGLE).description("Brick").levelObjectId(OBJECT_ID)
            .build();
    }

    private LevelObjectRecord levelObject() {
        return LevelObjectRecord.builder()
            .id(OBJECT_ID)
            .type(QUESTION_BLOCK.name())
            .description("Question block")
            .data(new HashMap<>(Map.of("reward", "COIN")))
            .build();
    }
}
