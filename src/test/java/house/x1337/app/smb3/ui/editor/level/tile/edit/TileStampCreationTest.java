package house.x1337.app.smb3.ui.editor.level.tile.edit;

import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.service.TileReferenceReplacement;
import house.x1337.app.smb3.service.TileService;
import house.x1337.app.smb3.ui.editor.level.tab.LevelSceneEditorTab;
import house.x1337.app.smb3.ui.editor.level.tab.LevelSceneTabs;
import house.x1337.app.smb3.ui.editor.level.tile.palette.TilePalettes;
import house.x1337.app.smb3.ui.editor.map.tab.WorldMapEditorTab;
import house.x1337.app.smb3.ui.editor.map.tab.WorldMapTabs;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.List;

import static house.x1337.app.smb3.enumeration.GameContext.LEVEL_SCENE;
import static house.x1337.app.smb3.enumeration.GameContext.WORLD_MAP;
import static house.x1337.app.smb3.enumeration.TileType.MAP_PATH;
import static house.x1337.app.smb3.enumeration.TileType.SOLID;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Once a stamp is made from a tile, the tile is marked as stood for by it, every saved area and open tab of its
 * context gets the stamp in its place, and the palettes drop it.
 */
class TileStampCreationTest {
    private final TileService tileService = mock(TileService.class);
    private final TileReferenceReplacement replacement = mock(TileReferenceReplacement.class);
    private final TileWindows tileWindows = mock(TileWindows.class);
    private final LevelSceneEditorTab levelTab = mock(LevelSceneEditorTab.class);
    private final WorldMapEditorTab mapTab = mock(WorldMapEditorTab.class);
    private final TilePalettes tilePalettes = mock(TilePalettes.class);
    private final TileStampCreation creation = new TileStampCreation(tileService, replacement, tileWindows);
    private MockedStatic<StaticBeanFactory> staticBeanFactory;

    @BeforeEach
    void prepare() {
        final LevelSceneTabs levelSceneTabs = mock(LevelSceneTabs.class);
        final WorldMapTabs worldMapTabs = mock(WorldMapTabs.class);
        when(levelSceneTabs.getLevelSceneTabs()).thenReturn(List.of(levelTab));
        when(worldMapTabs.getWorldMapTabs()).thenReturn(List.of(mapTab));
        staticBeanFactory = mockStatic(StaticBeanFactory.class);
        staticBeanFactory.when(() -> StaticBeanFactory.getBean(LevelSceneTabs.class)).thenReturn(levelSceneTabs);
        staticBeanFactory.when(() -> StaticBeanFactory.getBean(WorldMapTabs.class)).thenReturn(worldMapTabs);
        staticBeanFactory.when(() -> StaticBeanFactory.getBean(TilePalettes.class)).thenReturn(tilePalettes);
        when(replacement.replaceWithStamp(any(), any())).thenReturn(3);
    }

    @AfterEach
    void tearDown() {
        staticBeanFactory.close();
    }

    @Test
    @DisplayName("A level scene tile made into an object: stored scenes and level tabs get the object, not maps")
    void aLevelSceneTile() {
        // Prepare
        final Tile tile = Tile.builder().id(1001).type(SOLID).context(LEVEL_SCENE).build();

        // Execute
        creation.standFor(tile, null, "platform");

        // Verify
        verify(tileService).markReplacedByStamp(tile, null, "platform");
        verify(replacement).replaceWithStamp(eq(tile), any());
        verify(levelTab).replaceTileWithItsStamp(tile);
        verify(mapTab, never()).replaceTileWithItsNpc(any());
        verify(tilePalettes).showTile(tile);
        verify(tileWindows).sayReplacedByItsStamp(tile, 3);
    }

    @Test
    @DisplayName("A world map tile made into an NPC: the map tabs get the NPC")
    void aWorldMapTile() {
        // Prepare
        final Tile tile = Tile.builder().id(2001).type(MAP_PATH).context(WORLD_MAP).build();

        // Execute
        creation.standFor(tile, "lock", null);

        // Verify
        verify(tileService).markReplacedByStamp(tile, "lock", null);
        verify(mapTab).replaceTileWithItsNpc(tile);
        verify(levelTab, never()).replaceTileWithItsStamp(any());
    }
}