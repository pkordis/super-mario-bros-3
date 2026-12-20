package house.x1337.app.smb3.service;

import house.x1337.app.smb3.enumeration.LevelSceneType;
import house.x1337.app.smb3.game.level.scene.LevelScene;
import house.x1337.app.smb3.model.game.LevelSceneDimensions;
import house.x1337.app.smb3.model.repository.LevelSceneRecord;
import house.x1337.app.smb3.repository.LevelSceneRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** A saved scene is a fortress or a plain scene, as the editor says; the Toad House stays the Toad House. */
class LevelSceneServiceTypeTest {
    private final LevelSceneRepository repository = mock(LevelSceneRepository.class);
    private final LevelSceneService service = new LevelSceneService(
        repository,
        mock(TileService.class),
        mock(PortalService.class),
        mock(LevelObjectService.class)
    );

    @ParameterizedTest
    @CsvSource({
        ", FORTRESS, FORTRESS",
        ", DEFAULT, DEFAULT",
        "DEFAULT, FORTRESS, FORTRESS",
        "FORTRESS, DEFAULT, DEFAULT",
        "TOAD_HOUSE, FORTRESS, TOAD_HOUSE",
        "TOAD_HOUSE, DEFAULT, TOAD_HOUSE"
    })
    @DisplayName("The type saved follows the editor's choice, except for the Toad House")
    void theSavedType(final LevelSceneType stored, final LevelSceneType chosen, final LevelSceneType saved) {
        // Prepare
        final LevelScene levelScene = mock(LevelScene.class);
        when(levelScene.getId()).thenReturn("scene");
        when(levelScene.getTitle()).thenReturn("1-F");
        when(levelScene.getDimensions()).thenReturn(new LevelSceneDimensions(16, 15));
        when(levelScene.getType()).thenReturn(chosen);
        when(repository.findById("scene")).thenReturn(Optional.ofNullable(stored).map(type -> LevelSceneRecord.builder()
            .id("scene")
            .type(type)
            .build()));

        // Execute
        service.save(levelScene);

        // Verify
        final ArgumentCaptor<LevelSceneRecord> record = ArgumentCaptor.forClass(LevelSceneRecord.class);
        verify(repository).upsert(record.capture());
        assertThat(record.getValue().getType()).isEqualTo(saved);
        assertThat(service.findTypeOf("scene")).isEqualTo(stored == null ? LevelSceneType.DEFAULT : stored);
    }
}
