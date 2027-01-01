package house.x1337.app.smb3.ui.editor.map.level;

import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.enumeration.LevelAnchor;
import house.x1337.app.smb3.game.map.Level;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.service.LevelSceneService;
import house.x1337.app.smb3.service.LevelService;
import house.x1337.app.smb3.ui.editor.level.service.PaletteSelectionService;
import house.x1337.app.smb3.ui.editor.map.tab.WorldMapEditorTab;
import house.x1337.app.smb3.ui.editor.tab.EditorTabSystem;
import house.x1337.app.smb3.util.factory.WorldMapImportRouter;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.List;
import java.util.Map;

import static house.x1337.app.smb3.enumeration.LevelAnchor.NPC;
import static house.x1337.app.smb3.enumeration.LevelAnchor.TILE;
import static house.x1337.app.smb3.enumeration.TileType.MAP_CASTLE;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.PATHS_AND_LEVELS;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;

/**
 * The Levels list shows a map's Levels top to bottom with what is wrong with each, and the deletion warning names the
 * Level, or counts them.
 */
class WorldMapLevelsTableModelTest {
    private MockedStatic<StaticBeanFactory> staticBeanFactory;
    private WorldMapEditorTab tab;

    @BeforeEach
    void prepare() {
        staticBeanFactory = mockStatic(StaticBeanFactory.class);
        staticBeanFactory
            .when(() -> StaticBeanFactory.getBean(EditorTabSystem.class))
            .thenReturn(mock(EditorTabSystem.class));
        tab = new WorldMapEditorTab(new PaletteSelectionService(), new WorldMapImportRouter());
        tab.setLevelSceneTitles(Map.of("scene-1", "World 1-1"));
    }

    @AfterEach
    void tearDown() {
        tab.getGrid().dispose();
        staticBeanFactory.close();
    }

    @Test
    @DisplayName("Rows run top to bottom, show the number only when not 0, and name what is missing")
    void theRows() {
        // Prepare
        tab.getLayer(PATHS_AND_LEVELS).getTiles()[1][4] = Tile.builder().id(2004).type(MAP_CASTLE).build();
        tab.putLevel(level(NPC, 2, 3, 0, "scene-1"));
        tab.putLevel(level(TILE, 4, 1, 0, "scene-1"));
        tab.putLevel(level(TILE, 1, 3, 7, "gone"));

        // Execute
        final WorldMapLevelsTableModel model = new WorldMapLevelsTableModel(tab);

        // Verify
        assertThat(model.getRowCount()).isEqualTo(3);
        assertThat(row(model, 0)).containsExactly("col=4 row=1", "Tile", "", "World 1-1", "", "");
        assertThat(row(model, 1)).containsExactly("col=1 row=3", "Tile", "7", "", "", "Missing scene");
        assertThat(row(model, 2)).containsExactly("col=2 row=3", "NPC", "", "World 1-1", "", "No NPC on its cell");
    }

    @Test
    @DisplayName("The deletion warning names a single Level and counts several")
    void theDeletionWarning() {
        // Prepare
        final WorldMapLevelEditing editing = new WorldMapLevelEditing(
            mock(LevelService.class),
            mock(LevelSceneService.class)
        );
        final Level three = level(TILE, 1, 1, 3, "scene-1");

        // Execute & Verify
        assertThat(editing.deletionMessage(tab, List.of(three)))
            .isEqualTo("This will also delete Level 3: World 1-1 from the database.");
        assertThat(editing.deletionMessage(tab, List.of(three, level(NPC, 2, 2, 0, "scene-1"))))
            .isEqualTo("This will also delete the map's 2 Levels from the database.");
    }

    private List<Object> row(final WorldMapLevelsTableModel model, final int row) {
        return List.of(
            model.getValueAt(row, 0),
            model.getValueAt(row, 1),
            model.getValueAt(row, 2),
            model.getValueAt(row, 3),
            model.getValueAt(row, 4),
            model.getValueAt(row, 5)
        );
    }

    private Level level(
        final LevelAnchor anchor,
        final int column,
        final int row,
        final int number,
        final String sceneId
    ) {
        return Level.builder().anchor(anchor).cell(of(column, row)).number(number).levelSceneId(sceneId).build();
    }
}
