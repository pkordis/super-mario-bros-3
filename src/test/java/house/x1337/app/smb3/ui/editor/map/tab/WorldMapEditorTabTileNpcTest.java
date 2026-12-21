package house.x1337.app.smb3.ui.editor.map.tab;

import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.model.game.enemy.EnemyPlacement;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.ui.editor.level.service.PaletteSelectionService;
import house.x1337.app.smb3.ui.editor.tab.EditorTabSystem;
import house.x1337.app.smb3.util.factory.WorldMapImportRouter;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import static house.x1337.app.smb3.GameConstants.NULL_TILE;
import static house.x1337.app.smb3.enumeration.GameContext.WORLD_MAP;
import static house.x1337.app.smb3.enumeration.TileType.MAP_PATH;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.ACTIVE_MAP_OBJECTS;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.PATHS_AND_LEVELS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;

/** An open map gets the NPC made from a tile wherever it shows the tile, once per cell. */
class WorldMapEditorTabTileNpcTest {
    private MockedStatic<StaticBeanFactory> staticBeanFactory;
    private WorldMapEditorTab tab;

    @BeforeEach
    void prepare() {
        staticBeanFactory = mockStatic(StaticBeanFactory.class);
        staticBeanFactory
            .when(() -> StaticBeanFactory.getBean(EditorTabSystem.class))
            .thenReturn(mock(EditorTabSystem.class));
        tab = new WorldMapEditorTab(mock(PaletteSelectionService.class), new WorldMapImportRouter());
    }

    @AfterEach
    void tearDown() {
        tab.getGrid().dispose();
        staticBeanFactory.close();
    }

    @Test
    @DisplayName("Each cell of the tile is emptied and gets the NPC on Active Map Objects, even twice asked")
    void theNpcTakesTheTilesCells() {
        // Prepare
        final Tile tile = Tile.builder().id(2001).type(MAP_PATH).context(WORLD_MAP).replacedByEnemyStampId("lock")
            .build();
        tab.getLayer(PATHS_AND_LEVELS).getTiles()[2][3] = tile;

        // Execute
        tab.replaceTileWithItsNpc(tile);
        tab.getLayer(PATHS_AND_LEVELS).getTiles()[2][3] = tile;
        tab.replaceTileWithItsNpc(tile);

        // Verify
        assertThat(tab.getLayer(PATHS_AND_LEVELS).getTiles()[2][3]).isSameAs(NULL_TILE);
        assertThat(tab.getLayer(ACTIVE_MAP_OBJECTS).getEnemyPlacements())
            .containsExactly(new EnemyPlacement("lock", 48, 32));
    }
}