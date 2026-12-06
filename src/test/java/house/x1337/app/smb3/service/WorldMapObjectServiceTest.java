package house.x1337.app.smb3.service;

import house.x1337.app.smb3.model.repository.WorldMapObjectRecord;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.repository.WorldMapObjectRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static house.x1337.app.smb3.enumeration.WorldMapObjectTypeSingleTiled.DANCING_BUSH;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** A world map tile stands for its linked map object, or else the one with its own id. */
class WorldMapObjectServiceTest {
    private final WorldMapObjectRepository repository = mock(WorldMapObjectRepository.class);
    private final WorldMapObjectService service = new WorldMapObjectService(repository);
    private final WorldMapObjectRecord bush = record(10, DANCING_BUSH.name(), "Left");
    private final WorldMapObjectRecord otherBush = record(20, DANCING_BUSH.name(), "Right");
    private final WorldMapObjectRecord gone = record(30, "GONE", null);

    @BeforeEach
    void prepare() {
        when(repository.findAll()).thenReturn(List.of(otherBush, gone, bush));
        service.initCache();
    }

    @Test
    @DisplayName("A tile stands for its linked map object first, then for the one with its own id")
    void findsByTile() {
        // Prepare
        final Tile linked = Tile.builder().id(10).levelObjectId(20).build();
        final Tile own = Tile.builder().id(10).build();
        final Tile none = Tile.builder().id(99).build();

        // Execute & Verify
        assertThat(service.findByTile(linked)).contains(otherBush);
        assertThat(service.findByTile(own)).contains(bush);
        assertThat(service.findByTile(none)).isEmpty();
        assertThat(service.findAllByTiles(List.of(linked, none))).containsOnlyKeys(10);
    }

    @Test
    @DisplayName("The map objects listed are those of a known type, by label and then id")
    void listsTheKnownMapObjects() {
        // Execute & Verify
        assertThat(service.getWorldMapObjects()).containsExactly(bush, otherBush);
    }

    @Test
    @DisplayName("An upserted map object is stored and found at once")
    void upsertStoresAndCaches() {
        // Prepare
        final WorldMapObjectRecord created = record(40, DANCING_BUSH.name(), null);

        // Execute
        service.upsert(created);

        // Verify
        verify(repository).upsert(created);
        assertThat(service.findByTile(Tile.builder().id(40).build())).contains(created);
    }

    private WorldMapObjectRecord record(final int id, final String type, final String description) {
        return WorldMapObjectRecord.builder().id(id).type(type).description(description).build();
    }
}
