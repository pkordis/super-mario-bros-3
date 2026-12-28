package house.x1337.app.smb3.util.factory;

import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.enumeration.ScrollMode;
import house.x1337.app.smb3.enumeration.VerticalScrollMode;
import house.x1337.app.smb3.game.camera.LevelSceneVibration;
import house.x1337.app.smb3.game.level.scene.LevelScene;
import house.x1337.app.smb3.model.game.LevelSceneDimensions;
import house.x1337.app.smb3.model.game.camera.CameraTimeline;
import house.x1337.app.smb3.model.game.camera.CameraTimelineEntry;
import house.x1337.app.smb3.model.repository.CameraTimelineEntryRecord;
import house.x1337.app.smb3.model.repository.LevelSceneRecord;
import house.x1337.app.smb3.model.service.TileImportResult;
import house.x1337.app.smb3.model.ui.tile.Tile;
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
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.MockedStatic;

import java.util.List;
import java.util.Optional;

import static house.x1337.app.smb3.enumeration.ScrollMode.PLAYER_DRIVEN;
import static house.x1337.app.smb3.enumeration.ScrollMode.XY_TO_TIME_FUNCTION;
import static house.x1337.app.smb3.enumeration.ScrollMode.X_AXIS_AUTO_SLOW;
import static house.x1337.app.smb3.enumeration.VerticalScrollMode.FREE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.TestInstance.Lifecycle.PER_CLASS;
import static org.junit.jupiter.params.provider.EnumSource.Mode.EXCLUDE;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * A scene's scroll mode, camera timeline and vertical scroll mode travel from the editor tab to the {@link LevelScene},
 * into the stored {@link LevelSceneRecord}, back out to a scene and into a new tab, the way a save and a reload take
 * them.
 */
@TestInstance(PER_CLASS)
class ScrollModeStorageTest {
    private static final int ROWS = 6;
    private static final int COLUMNS = 8;

    private final TilesProvider tilesProvider = id -> Optional.empty();
    private final LevelSceneConverter converter = () -> tilesProvider;
    private final CameraTimeline timeline = new CameraTimeline(List.of(
        new CameraTimelineEntry(0, 0, 239),
        new CameraTimelineEntry(1, 1, 238)
    ));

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
    @DisplayName("The camera timeline mode and its timeline survive the scene, the record and the reload")
    void theTimelineSurvivesSaveAndReload() {
        // Prepare
        final LevelSceneEditorTab source = tab(XY_TO_TIME_FUNCTION, timeline);

        // Execute
        final LevelScene saved = LevelSceneEditorTabFactory.fromLevelSceneEditor(source);
        final LevelSceneRecord record = converter.toLevelSceneRecord(saved);
        final LevelScene loaded = converter.toLevelScene(record);
        final LevelSceneEditorTab target = newTab();
        LevelSceneEditorTabFactory.fromScene(loaded);

        // Verify
        assertThat(saved.getScrollMode()).isEqualTo(XY_TO_TIME_FUNCTION);
        assertThat(saved.getCameraTimeline()).isEqualTo(timeline);
        assertThat(record.getScrollMode()).isEqualTo(XY_TO_TIME_FUNCTION);
        assertThat(record.getCameraTimeline()).containsExactly(
            new CameraTimelineEntryRecord(0, 0, 239),
            new CameraTimelineEntryRecord(1, 1, 238)
        );
        assertThat(loaded.getScrollMode()).isEqualTo(XY_TO_TIME_FUNCTION);
        assertThat(loaded.getCameraTimeline()).isEqualTo(timeline);
        verify(target).setScrollMode(XY_TO_TIME_FUNCTION);
        verify(target).setCameraTimeline(timeline);
    }

    @ParameterizedTest
    @EnumSource(value = ScrollMode.class, names = "XY_TO_TIME_FUNCTION", mode = EXCLUDE)
    @DisplayName("Any other mode survives the round trip and drops the timeline the tab still held")
    void otherModesDropTheTimeline(final ScrollMode mode) {
        // Prepare
        final LevelSceneEditorTab source = tab(mode, timeline);

        // Execute
        final LevelScene saved = LevelSceneEditorTabFactory.fromLevelSceneEditor(source);
        final LevelSceneRecord record = converter.toLevelSceneRecord(saved);
        final LevelScene loaded = converter.toLevelScene(record);
        final LevelSceneEditorTab target = newTab();
        LevelSceneEditorTabFactory.fromScene(loaded);

        // Verify
        assertThat(saved.getCameraTimeline()).isNull();
        assertThat(record.getScrollMode()).isEqualTo(mode);
        assertThat(record.getCameraTimeline()).isNull();
        assertThat(loaded.getScrollMode()).isEqualTo(mode);
        assertThat(loaded.getCameraTimeline()).isNull();
        verify(target).setScrollMode(mode);
        verify(target).setCameraTimeline(null);
    }

    @Test
    @DisplayName("Normalizing a record keeps the camera timeline mode's timeline and drops any other mode's")
    void theNormalizerKeepsOnlyTheTimelineModesTimeline() {
        // Prepare
        final List<CameraTimelineEntryRecord> entries = List.of(new CameraTimelineEntryRecord(0, 4, 8));
        final LevelSceneRecord withTimeline = record(XY_TO_TIME_FUNCTION, entries);
        final LevelSceneRecord autoScrolled = record(X_AXIS_AUTO_SLOW, entries);

        // Execute
        final LevelSceneRecord keptRecord = converter.normalize(withTimeline);
        final LevelSceneRecord droppedRecord = converter.normalize(autoScrolled);

        // Verify
        assertThat(keptRecord.getScrollMode()).isEqualTo(XY_TO_TIME_FUNCTION);
        assertThat(keptRecord.getCameraTimeline()).isEqualTo(entries);
        assertThat(droppedRecord.getScrollMode()).isEqualTo(X_AXIS_AUTO_SLOW);
        assertThat(droppedRecord.getCameraTimeline()).isNull();
    }

    @Test
    @DisplayName("A record stored without a scroll mode opens player driven, with no timeline")
    void aRecordWithoutTheFieldIsPlayerDriven() {
        // Prepare
        final LevelSceneRecord legacy = record(null, List.of(new CameraTimelineEntryRecord(0, 4, 8)));

        // Execute
        final LevelSceneRecord normalized = converter.normalize(legacy);
        final LevelScene loaded = converter.toLevelScene(legacy);
        final LevelSceneEditorTab target = newTab();
        LevelSceneEditorTabFactory.fromScene(loaded);

        // Verify
        assertThat(normalized.getScrollMode()).isEqualTo(PLAYER_DRIVEN);
        assertThat(normalized.getCameraTimeline()).isNull();
        assertThat(loaded.getScrollMode()).isEqualTo(PLAYER_DRIVEN);
        assertThat(loaded.getCameraTimeline()).isNull();
        verify(target).setScrollMode(PLAYER_DRIVEN);
        verify(target).setCameraTimeline(null);
    }

    @ParameterizedTest
    @EnumSource(VerticalScrollMode.class)
    @DisplayName("The vertical scroll mode survives the scene, the record and the reload")
    void theVerticalScrollModeSurvivesSaveAndReload(final VerticalScrollMode mode) {
        // Prepare
        final LevelSceneEditorTab source = tab(PLAYER_DRIVEN, null);
        when(source.getVerticalScrollMode()).thenReturn(mode);

        // Execute
        final LevelScene saved = LevelSceneEditorTabFactory.fromLevelSceneEditor(source);
        final LevelSceneRecord stored = converter.toLevelSceneRecord(saved);
        final LevelScene loaded = converter.toLevelScene(stored);
        final LevelSceneEditorTab target = newTab();
        LevelSceneEditorTabFactory.fromScene(loaded);

        // Verify
        assertThat(saved.getVerticalScrollMode()).isEqualTo(mode);
        assertThat(stored.getVerticalScrollMode()).isEqualTo(mode);
        assertThat(loaded.getVerticalScrollMode()).isEqualTo(mode);
        verify(target).setVerticalScrollMode(mode);
    }

    @Test
    @DisplayName("A record stored without a vertical scroll mode, and an imported scene, scroll freely")
    void noVerticalScrollModeIsFree() {
        // Prepare
        final LevelSceneRecord legacy = record(PLAYER_DRIVEN, null);
        legacy.setVerticalScrollMode(null);
        final LevelSceneEditorTab target = newTab();

        // Execute
        final LevelSceneRecord normalized = converter.normalize(legacy);
        final LevelScene loaded = converter.toLevelScene(legacy);
        LevelSceneEditorTabFactory.fromImport(new TileImportResult(new Tile[ROWS][COLUMNS], ROWS, COLUMNS, List.of()));

        // Verify
        assertThat(normalized.getVerticalScrollMode()).isEqualTo(FREE);
        assertThat(loaded.getVerticalScrollMode()).isEqualTo(FREE);
        verify(target).setVerticalScrollMode(FREE);
    }

    @Test
    @DisplayName("An imported scene starts player driven, with no timeline")
    void anImportStartsPlayerDriven() {
        // Prepare
        final LevelSceneEditorTab target = newTab();

        // Execute
        LevelSceneEditorTabFactory.fromImport(new TileImportResult(new Tile[ROWS][COLUMNS], ROWS, COLUMNS, List.of()));

        // Verify
        verify(target).setScrollMode(PLAYER_DRIVEN);
        verify(target).setCameraTimeline(null);
    }

    private LevelSceneRecord record(final ScrollMode mode, final List<CameraTimelineEntryRecord> entries) {
        final LevelSceneRecord record = LevelSceneRecord.builder()
            .id("scene-1")
            .rows(ROWS)
            .columns(COLUMNS)
            .cameraTimeline(entries)
            .build();
        record.setScrollMode(mode);
        return record;
    }

    private LevelSceneEditorTab tab(final ScrollMode mode, final CameraTimeline cameraTimeline) {
        final LevelSceneEditorTab tab = mock(LevelSceneEditorTab.class);
        when(tab.getLayers()).thenReturn(List.of());
        when(tab.getSceneId()).thenReturn("scene-1");
        when(tab.getLevelSceneDimensions()).thenReturn(new LevelSceneDimensions(COLUMNS, ROWS));
        when(tab.getPortals()).thenReturn(List.of());
        when(tab.getScrollMode()).thenReturn(mode);
        when(tab.getCameraTimeline()).thenReturn(cameraTimeline);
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
