package house.x1337.app.smb3.util.factory;

import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.enumeration.LevelSceneLayerType;
import house.x1337.app.smb3.game.camera.LevelSceneVibration;
import house.x1337.app.smb3.game.level.scene.LevelScene;
import house.x1337.app.smb3.game.level.scene.LevelScene.LevelSceneLayer;
import house.x1337.app.smb3.model.game.LevelSceneDimensions;
import house.x1337.app.smb3.model.game.levelobject.ObjectPlacement;
import house.x1337.app.smb3.model.repository.LevelSceneRecord;
import house.x1337.app.smb3.model.repository.LevelSceneRecord.LevelSceneLayerData;
import house.x1337.app.smb3.model.repository.ObjectPlacementRecord;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.ui.editor.level.tab.LevelSceneEditorTab;
import house.x1337.app.smb3.util.converter.LevelSceneConverter;
import house.x1337.app.smb3.util.provider.TilesProvider;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static house.x1337.app.smb3.GameConstants.NULL_TILE;
import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.NON_PLAYABLE_CHARACTERS;
import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.STATIC_ENVIRONMENT;
import static house.x1337.app.smb3.enumeration.WoodenPlatformBehaviour.DRIFT_LEFT_FALL_ONCE_STOOD_ON;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

/**
 * A scene's object placements, with their behaviours, travel with its NPC layer: from the editor tab to the
 * {@link LevelScene}, into the stored {@link LevelSceneRecord} the save normalizes, and back.
 */
class ObjectPlacementStorageTest {
    private static final int ROWS = 6;
    private static final int COLUMNS = 8;

    private final TilesProvider tilesProvider = id -> Optional.empty();
    private final LevelSceneConverter converter = () -> tilesProvider;
    private final List<ObjectPlacement> placements = List.of(
        new ObjectPlacement("platform", 3, 2, DRIFT_LEFT_FALL_ONCE_STOOD_ON),
        new ObjectPlacement("platform", 6, 4, null)
    );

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
    @DisplayName("Placements and their behaviours survive the scene, the normalized record and the reload")
    void placementsSurviveSaveAndReload() {
        // Prepare
        final LevelSceneEditorTab source = mock(LevelSceneEditorTab.class);
        final LevelSceneLayer npc = layer(NON_PLAYABLE_CHARACTERS, new ArrayList<>(placements));
        when(source.getLayers()).thenReturn(List.of(layer(STATIC_ENVIRONMENT, new ArrayList<>()), npc));
        when(source.getLevelSceneDimensions()).thenReturn(new LevelSceneDimensions(COLUMNS, ROWS));

        // Execute
        final LevelScene saved = LevelSceneEditorTabFactory.fromLevelSceneEditor(source);
        final LevelSceneRecord record = converter.normalize(converter.toLevelSceneRecord(saved));
        final LevelScene loaded = converter.toLevelScene(record);

        // Verify
        assertThat(saved.getNonPlayableCharactersLayer().getObjectPlacements())
            .as("A copy, not the tab's own list")
            .isNotSameAs(npc.getObjectPlacements())
            .containsExactlyElementsOf(placements);
        assertThat(record.getLayers().get(NON_PLAYABLE_CHARACTERS.name()).getObjectPlacements()).containsExactly(
            new ObjectPlacementRecord("platform", 3, 2, DRIFT_LEFT_FALL_ONCE_STOOD_ON),
            new ObjectPlacementRecord("platform", 6, 4, null)
        );
        assertThat(record.getLayers().get(STATIC_ENVIRONMENT.name()).getObjectPlacements()).isEmpty();
        assertThat(loaded.getNonPlayableCharactersLayer().getObjectPlacements()).containsExactlyElementsOf(placements);
    }

    @Test
    @DisplayName("A layer stored before objects existed loads with none, and the normalizer gives it an empty list")
    void aRecordWithoutObjectsHasNone() {
        // Prepare
        final LevelSceneRecord legacy = LevelSceneRecord.builder()
            .id("scene-1")
            .rows(ROWS)
            .columns(COLUMNS)
            .layer(NON_PLAYABLE_CHARACTERS.name(), LevelSceneLayerData.builder()
                .type(NON_PLAYABLE_CHARACTERS)
                .tileIds(new int[ROWS * COLUMNS])
                .build())
            .build();

        // Execute
        final LevelSceneRecord normalized = converter.normalize(legacy);
        final LevelScene loaded = converter.toLevelScene(legacy);

        // Verify
        assertThat(normalized.getLayers().get(NON_PLAYABLE_CHARACTERS.name()).getObjectPlacements()).isEmpty();
        assertThat(loaded.getNonPlayableCharactersLayer().getObjectPlacements()).isEmpty();
    }

    private LevelSceneLayer layer(final LevelSceneLayerType type, final List<ObjectPlacement> objects) {
        return LevelSceneLayer.builder()
            .type(type)
            .visible(true)
            .tiles(empty())
            .objectPlacements(objects)
            .build();
    }

    private Tile[][] empty() {
        final Tile[][] tiles = new Tile[ROWS][COLUMNS];
        for (final Tile[] row : tiles) {
            Arrays.fill(row, NULL_TILE);
        }
        return tiles;
    }
}
