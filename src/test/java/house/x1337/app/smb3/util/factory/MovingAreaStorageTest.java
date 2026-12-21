package house.x1337.app.smb3.util.factory;

import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.game.camera.LevelSceneVibration;
import house.x1337.app.smb3.game.level.scene.LevelScene;
import house.x1337.app.smb3.model.game.LevelSceneDimensions;
import house.x1337.app.smb3.model.game.MovingArea;
import house.x1337.app.smb3.model.repository.LevelSceneRecord;
import house.x1337.app.smb3.ui.editor.level.service.PaletteSelectionService;
import house.x1337.app.smb3.ui.editor.level.tab.LevelSceneEditorGrid;
import house.x1337.app.smb3.ui.editor.level.tab.LevelSceneEditorTab;
import house.x1337.app.smb3.ui.editor.level.tile.palette.TilePalettePanel;
import house.x1337.app.smb3.util.converter.LevelSceneConverter;
import house.x1337.app.smb3.util.provider.TilesProvider;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.List;
import java.util.Optional;

import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** The moving area travels from the editor tab through the stored record and back, as a save and a reload. */
class MovingAreaStorageTest {
    private static final int ROWS = 6;
    private static final int COLUMNS = 8;

    private final TilesProvider tilesProvider = id -> Optional.empty();
    private final LevelSceneConverter converter = () -> tilesProvider;

    private MockedStatic<StaticBeanFactory> staticBeanFactory;

    @BeforeEach
    void prepare() {
        staticBeanFactory = mockStatic(StaticBeanFactory.class);
        staticBeanFactory
            .when(() -> StaticBeanFactory.getBean(LevelSceneVibration.class))
            .thenReturn(mock(LevelSceneVibration.class));
        staticBeanFactory
            .when(() -> StaticBeanFactory.getBean(LevelScene.class))
            .thenAnswer(invocation -> new LevelScene());
    }

    @AfterEach
    void tearDown() {
        staticBeanFactory.close();
    }

    @Test
    @DisplayName("A moving area keeps its corners and settings through the scene, the record and back to a new tab")
    void aMovingAreaSurvivesSaveAndReload() {
        // Prepare
        final MovingArea area = MovingArea.builder()
            .upperLeft(of(1, 0))
            .lowerRight(of(6, 2))
            .travelPixels(40)
            .pauseFrames(10)
            .playLimitSound(false)
            .soundAtLowest(false)
            .shake(false)
            .build();
        final LevelSceneEditorTab source = tab(area);

        // Execute
        final LevelScene saved = LevelSceneEditorTabFactory.fromLevelSceneEditor(source);
        final LevelSceneRecord record = converter.normalize(converter.toLevelSceneRecord(saved));
        final LevelScene loaded = converter.toLevelScene(record);
        final LevelSceneEditorTab target = newTab();
        LevelSceneEditorTabFactory.fromScene(loaded);

        // Verify
        assertThat(record.getMovingArea()).isEqualTo(area);
        assertThat(loaded.getMovingArea()).isEqualTo(area);
        verify(target).setMovingArea(area);
    }

    @Test
    @DisplayName("A scene without a moving area, or stored before it existed, has none")
    void noMovingAreaStaysNull() {
        // Prepare
        final LevelSceneEditorTab source = tab(null);
        final LevelSceneRecord legacy = LevelSceneRecord.builder().id("scene-1").rows(ROWS).columns(COLUMNS).build();

        // Execute
        final LevelScene saved = LevelSceneEditorTabFactory.fromLevelSceneEditor(source);
        final LevelSceneRecord record = converter.normalize(converter.toLevelSceneRecord(saved));
        final LevelScene loaded = converter.toLevelScene(converter.normalize(legacy));

        // Verify
        assertThat(record.getMovingArea()).isNull();
        assertThat(loaded.getMovingArea()).isNull();
    }

    @Test
    @DisplayName("A new moving area opens on the preset movement, its sound at the lowest point and shaking")
    void defaultsAreTheCeilings() {
        // Execute
        final MovingArea area = MovingArea.builder().upperLeft(of(0, 0)).lowerRight(of(2, 1)).build();

        // Verify
        assertThat(area.getTravelPixels()).isEqualTo(115);
        assertThat(area.getTopSpeed()).isEqualTo(8);
        assertThat(area.getAcceleration()).isEqualTo(1);
        assertThat(area.getAccelerationFrames()).isEqualTo(8);
        assertThat(area.getPauseFrames()).isEqualTo(32);
        assertThat(area.isSoundAtLowest()).isTrue();
        assertThat(area.isSoundAtHighest()).isFalse();
        assertThat(area.isShake()).isTrue();
        assertThat(area.columns()).isEqualTo(3);
        assertThat(area.rows()).isEqualTo(2);
    }

    private LevelSceneEditorTab tab(final MovingArea movingArea) {
        final LevelSceneEditorTab tab = mock(LevelSceneEditorTab.class);
        when(tab.getLayers()).thenReturn(List.of());
        when(tab.getSceneId()).thenReturn("scene-1");
        when(tab.getLevelSceneDimensions()).thenReturn(new LevelSceneDimensions(COLUMNS, ROWS));
        when(tab.getPortals()).thenReturn(List.of());
        when(tab.getMovingArea()).thenReturn(movingArea);
        return tab;
    }
    /** Has the factory's next new tab be a mock, so what it is given can be verified. */
    private LevelSceneEditorTab newTab() {
        final LevelSceneEditorTab tab = mock(LevelSceneEditorTab.class);
        when(tab.getLevelSceneEditorGrid()).thenReturn(mock(LevelSceneEditorGrid.class));
        when(tab.getLevelSceneDimensions()).thenReturn(new LevelSceneDimensions(COLUMNS, ROWS));
        staticBeanFactory
            .when(() -> StaticBeanFactory.getBean(LevelSceneImportRouter.class))
            .thenReturn(mock(LevelSceneImportRouter.class));
        staticBeanFactory
            .when(() -> StaticBeanFactory.getBean(TilePalettePanel.class))
            .thenReturn(mock(TilePalettePanel.class));
        staticBeanFactory
            .when(() -> StaticBeanFactory.getBean(PaletteSelectionService.class))
            .thenReturn(mock(PaletteSelectionService.class));
        staticBeanFactory
            .when(() -> StaticBeanFactory.getBean(eq(LevelSceneEditorTab.class), any(), any(), any(), any(), any()))
            .thenReturn(tab);
        return tab;
    }
}
