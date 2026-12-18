package house.x1337.app.smb3.service;

import house.x1337.app.smb3.enumeration.LevelSceneType;
import house.x1337.app.smb3.model.repository.LevelSceneRecord;
import house.x1337.app.smb3.repository.LevelSceneRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static house.x1337.app.smb3.enumeration.LevelSceneType.DEFAULT;
import static house.x1337.app.smb3.enumeration.LevelSceneType.TOAD_HOUSE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.entry;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** One stored scene at most is the Toad House; setting another one makes the previous a plain scene again. */
class LevelSceneServiceToadHouseTest {
    private static final long UPDATED_AT = 123_456L;

    private final LevelSceneRepository repository = mock(LevelSceneRepository.class);
    private final LevelSceneService service = new LevelSceneService(
        repository,
        mock(TileService.class),
        mock(PortalService.class),
        mock(LevelObjectService.class)
    );
    private final LevelSceneRecord previous = record("previous", TOAD_HOUSE);
    private final LevelSceneRecord next = record("next", DEFAULT);

    @BeforeEach
    void prepare() {
        when(repository.findById("previous")).thenReturn(Optional.of(previous));
        when(repository.findById("next")).thenReturn(Optional.of(next));
        when(repository.findById("missing")).thenReturn(Optional.empty());
        when(repository.findIdsByType(TOAD_HOUSE)).thenReturn(List.of("previous"));
    }

    @Test
    @DisplayName("The scenes offered as the Toad House are every stored scene but the current one")
    void theOfferedScenesLeaveTheToadHouseOut() {
        // Prepare
        when(repository.findTitlesById()).thenReturn(Map.of("previous", "Toad's", "next", "1-1", "other", "1-2"));

        // Execute
        final Map<String, String> offered = service.findDefaultTitlesById();

        // Verify
        assertThat(offered).containsOnly(entry("next", "1-1"), entry("other", "1-2"));
    }

    @Test
    @DisplayName("Setting the Toad House makes the previous one a plain scene, and neither changes its updatedAt")
    void settingReplacesThePreviousToadHouse() {
        // Execute
        final boolean set = service.setToadHouse("next");

        // Verify
        final ArgumentCaptor<LevelSceneRecord> saved = ArgumentCaptor.forClass(LevelSceneRecord.class);
        verify(repository, times(2)).upsert(saved.capture());
        assertThat(set).isTrue();
        assertThat(saved.getAllValues())
            .extracting(LevelSceneRecord::getId, LevelSceneRecord::getType, LevelSceneRecord::getUpdatedAt)
            .containsExactly(
                tuple("previous", DEFAULT, UPDATED_AT),
                tuple("next", TOAD_HOUSE, UPDATED_AT)
            );
    }

    @Test
    @DisplayName("A scene that is not stored cannot be the Toad House")
    void aMissingSceneIsNotSet() {
        // Execute
        final boolean set = service.setToadHouse("missing");

        // Verify
        assertThat(set).isFalse();
        verify(repository, never()).upsert(any());
    }

    @Test
    @DisplayName("Only the Toad House scene's type is TOAD_HOUSE, and the Toad House is found by its type")
    void theTypeOfAScene() {
        // Execute & Verify
        assertThat(service.findTypeOf("previous")).isEqualTo(TOAD_HOUSE);
        assertThat(service.findTypeOf("next")).isEqualTo(DEFAULT);
        assertThat(service.findTypeOf(null)).isEqualTo(DEFAULT);
        assertThat(service.findToadHouseId()).contains("previous");
    }

    @Test
    @DisplayName("A scene stored before scenes had a type reads as DEFAULT")
    void anUntypedSceneIsDefault() {
        // Prepare
        final LevelSceneRecord untyped = record("old", null);

        // Execute
        final LevelSceneRecord normalized = service.normalize(untyped);

        // Verify
        assertThat(normalized.getType()).isEqualTo(DEFAULT);
    }

    private LevelSceneRecord record(final String id, final LevelSceneType type) {
        return LevelSceneRecord.builder()
            .id(id)
            .title(id)
            .rows(1)
            .columns(1)
            .updatedAt(UPDATED_AT)
            .type(type)
            .build();
    }
}
