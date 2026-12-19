package house.x1337.app.smb3.ui.editor.level.tile.edit;

import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.service.LevelObjectService;
import house.x1337.app.smb3.service.LevelSceneService;
import house.x1337.app.smb3.service.TileReferenceReplacement;
import house.x1337.app.smb3.service.TileService;
import house.x1337.app.smb3.service.WorldMapService;
import house.x1337.app.smb3.ui.editor.level.tab.LevelSceneEditorTab;
import house.x1337.app.smb3.ui.editor.level.tab.LevelSceneTabs;
import house.x1337.app.smb3.ui.editor.level.tile.palette.TilePalettes;
import house.x1337.app.smb3.ui.editor.map.tab.WorldMapEditorTab;
import house.x1337.app.smb3.ui.editor.map.tab.WorldMapTabs;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

import static house.x1337.app.smb3.enumeration.GameContext.LEVEL_SCENE;
import static house.x1337.app.smb3.enumeration.GameContext.WORLD_MAP;
import static house.x1337.app.smb3.enumeration.TileType.ENEMY_PART;
import static house.x1337.app.smb3.enumeration.TileType.MAP_PATH;
import static house.x1337.app.smb3.enumeration.TileType.SOLID;
import static org.assertj.core.api.Assertions.assertThat;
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
 * Replace With...: once confirmed, the replaced tile is marked, swapped out of every stored scene and map and every
 * open tab of its context, its linked tiles follow, and it leaves the palette. Cancelling, or two tiles that cannot
 * replace each other, change nothing.
 */
class TileEditingReplaceWithTest {
    private static final int AREAS = 7;

    private final TileService tileService = mock(TileService.class);
    private final LevelSceneTabs levelSceneTabs = mock(LevelSceneTabs.class);
    private final TilePalettes tilePalettes = mock(TilePalettes.class);
    private final TileWindows tileWindows = mock(TileWindows.class);
    private final LevelSceneEditorTab importingTab = mock(LevelSceneEditorTab.class);
    private final LevelSceneEditorTab otherTab = mock(LevelSceneEditorTab.class);
    private final WorldMapTabs worldMapTabs = mock(WorldMapTabs.class);
    private final WorldMapEditorTab mapTab = mock(WorldMapEditorTab.class);
    private final TileReferenceReplacement tileReferenceReplacement = mock(TileReferenceReplacement.class);
    private final TileEditing tileEditing = new TileEditing(
        tileService,
        mock(LevelObjectService.class),
        mock(LevelSceneService.class),
        levelSceneTabs,
        tilePalettes,
        tileWindows,
        worldMapTabs,
        mock(WorldMapService.class),
        tileReferenceReplacement
    );
    private final Tile source = Tile.builder().id(1100).context(LEVEL_SCENE).type(SOLID).description("Old").build();
    private final Tile target = Tile.builder().id(1200).context(LEVEL_SCENE).type(SOLID).description("New").build();

    @BeforeEach
    @SuppressWarnings("unchecked")
    void prepare() {
        when(levelSceneTabs.getLevelSceneTabs()).thenReturn(List.of(importingTab, otherTab));
        when(importingTab.importsTile(target.getId())).thenReturn(true);
        when(worldMapTabs.getWorldMapTabs()).thenReturn(List.of(mapTab));
        when(tileReferenceReplacement.countAreas()).thenReturn(AREAS);
        when(tileService.findReplacement(any())).thenReturn(Optional.empty());
        when(tileService.getTilesLinkedTo(anyInt())).thenReturn(List.of());
        doAnswer(invocation -> {
            invocation.<Consumer<IntConsumer>>getArgument(2).accept(done -> { });
            return null;
        }).when(tileWindows).showReferenceUpdate(any(), anyInt(), any());
    }

    @Test
    @DisplayName("Confirmed, the tile is marked replaced, swapped out everywhere, and leaves the palette")
    void aConfirmedReplacement() {
        // Prepare
        when(tileWindows.confirmReplaceWith(any(), anyString(), eq(source), eq(target))).thenReturn(true);

        // Execute
        final boolean replaced = tileEditing.replaceWith(null, source, target);

        // Verify
        assertThat(replaced).isTrue();
        final InOrder order = inOrder(tileService, tileReferenceReplacement, importingTab, tilePalettes);
        order.verify(tileService).markReplaced(source, target);
        order.verify(tileReferenceReplacement).replace(eq(source.getId()), eq(target.getId()), any());
        order.verify(importingTab).replaceTile(source, target);
        order.verify(tilePalettes).showTile(source);
        verify(otherTab).replaceTile(source, target);
        verify(importingTab).reRouteImportedLayers();
        verify(otherTab, never()).reRouteImportedLayers();
        verifyNoInteractions(mapTab);
    }

    @Test
    @DisplayName("The tiles linked to the replaced tile are linked to its replacement")
    void theLinkedTilesFollow() {
        // Prepare
        final Tile linked = Tile.builder().id(1300).context(LEVEL_SCENE).type(SOLID).levelObjectId(1100).build();
        when(tileService.getTilesLinkedTo(source.getId())).thenReturn(List.of(linked));
        when(tileWindows.confirmReplaceWith(any(), anyString(), eq(source), eq(target))).thenReturn(true);

        // Execute
        tileEditing.replaceWith(null, source, target);

        // Verify
        assertThat(linked.getLevelObjectId()).isEqualTo(target.getId());
        verify(tileService).updateTile(linked);
    }

    @Test
    @DisplayName("A world map tile is swapped out of the open world map tabs, not the level scene ones")
    void aWorldMapReplacement() {
        // Prepare
        final Tile mapSource = Tile.builder().id(2100).context(WORLD_MAP).type(MAP_PATH).build();
        final Tile mapTarget = Tile.builder().id(2200).context(WORLD_MAP).type(MAP_PATH).build();
        when(tileWindows.confirmReplaceWith(any(), anyString(), eq(mapSource), eq(mapTarget))).thenReturn(true);

        // Execute
        tileEditing.replaceWith(null, mapSource, mapTarget);

        // Verify
        verify(mapTab).replaceTile(mapSource, mapTarget);
        verify(importingTab, never()).replaceTile(any(), any());
    }

    @Test
    @DisplayName("Cancelled, nothing changes")
    void aCancelledReplacement() {
        // Execute
        final boolean replaced = tileEditing.replaceWith(null, source, target);

        // Verify
        assertThat(replaced).isFalse();
        verify(tileService, never()).markReplaced(any(), any());
        verify(tileReferenceReplacement, never()).replace(anyInt(), anyInt(), any());
        verifyNoInteractions(tilePalettes);
    }

    @Test
    @DisplayName("A tile cannot replace itself, one of another context, an enemy part, or a tile it replaced")
    void whatCannotBeReplaced() {
        // Prepare
        final Tile mapTile = Tile.builder().id(2200).context(WORLD_MAP).type(MAP_PATH).build();
        final Tile part = Tile.builder().id(1400).context(LEVEL_SCENE).type(ENEMY_PART).build();
        final Tile replacedBySource = Tile.builder().id(1500).context(LEVEL_SCENE).type(SOLID).build();
        when(tileService.findReplacement(replacedBySource)).thenReturn(Optional.of(source));

        // Execute & Verify
        assertThat(tileEditing.canReplace(source, source)).isFalse();
        assertThat(tileEditing.canReplace(source, mapTile)).isFalse();
        assertThat(tileEditing.canReplace(source, part)).isFalse();
        assertThat(tileEditing.canReplace(part, target)).isFalse();
        assertThat(tileEditing.canReplace(source, replacedBySource)).as("A loop").isFalse();
        assertThat(tileEditing.canReplace(source, target)).isTrue();
        assertThat(tileEditing.replaceWith(null, source, source)).isFalse();
        verifyNoInteractions(tileWindows);
    }

    @Test
    @DisplayName("The confirmation names both tiles and the number of stored level scenes and world maps")
    void theMessage() {
        // Execute
        final String message = tileEditing.replaceWithMessage(source, target, AREAS);

        // Verify
        assertThat(message)
            .contains("#1100 (Old)")
            .contains("#1200 (New)")
            .contains("7 saved level scene(s) and world map(s)")
            .contains("leaves the palette for good");
    }
}
