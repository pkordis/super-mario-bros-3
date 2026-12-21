package house.x1337.app.smb3.service;

import house.x1337.app.smb3.enumeration.WorldMapLayerType;
import house.x1337.app.smb3.model.repository.EnemyPlacementRecord;
import house.x1337.app.smb3.model.repository.WorldMapRecord;
import house.x1337.app.smb3.model.repository.WorldMapRecord.WorldMapLayerData;
import house.x1337.app.smb3.repository.WorldMapRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.Optional;

import static house.x1337.app.smb3.enumeration.WorldMapLayerType.ACTIVE_MAP_OBJECTS;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.PATHS_AND_LEVELS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** A tile a map NPC was made from leaves every stored map: its cells are emptied and the NPC placed on each. */
class WorldMapServiceTileNpcTest {
    private static final int TILE = 2042;

    private final WorldMapRepository repository = mock(WorldMapRepository.class);
    private final WorldMapService service = new WorldMapService(
        repository, mock(TileService.class), mock(LevelService.class));

    @Test
    @DisplayName("Each cell of the tile is emptied and gets the NPC on Active Map Objects")
    void theNpcTakesTheTilesCells() {
        // Prepare
        when(repository.findById("map")).thenReturn(Optional.of(WorldMapRecord.builder()
            .id("map")
            .rows(2)
            .columns(2)
            .layer(PATHS_AND_LEVELS.name(), layer(PATHS_AND_LEVELS, 0, 0, 0, TILE))
            .layer(ACTIVE_MAP_OBJECTS.name(), layer(ACTIVE_MAP_OBJECTS, TILE, 0, 0, 0))
            .build()));

        // Execute
        final int cells = service.replaceTileWithNpc("map", TILE, "lock");

        // Verify
        final ArgumentCaptor<WorldMapRecord> saved = ArgumentCaptor.forClass(WorldMapRecord.class);
        verify(repository).upsert(saved.capture());
        assertThat(cells).isEqualTo(2);
        assertThat(saved.getValue().getLayers().get(PATHS_AND_LEVELS.name()).getTileIds()).containsOnly(0);
        assertThat(saved.getValue().getLayers().get(ACTIVE_MAP_OBJECTS.name()).getEnemyPlacements())
            .containsExactlyInAnyOrder(
                new EnemyPlacementRecord("lock", 0, 0),
                new EnemyPlacementRecord("lock", 16, 16)
            );
    }

    private WorldMapLayerData layer(final WorldMapLayerType type, final int... tileIds) {
        return WorldMapLayerData.builder().type(type).tileIds(tileIds).build();
    }
}