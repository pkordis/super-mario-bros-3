package house.x1337.app.smb3.service;

import house.x1337.app.smb3.enumeration.LevelSceneLayerType;
import house.x1337.app.smb3.model.repository.EnemyPlacementRecord;
import house.x1337.app.smb3.model.repository.LevelSceneRecord;
import house.x1337.app.smb3.model.repository.LevelSceneRecord.LevelSceneLayerData;
import house.x1337.app.smb3.model.repository.ObjectPlacementRecord;
import house.x1337.app.smb3.repository.LevelSceneRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.DECORATIONS_LAND;
import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.NON_PLAYABLE_CHARACTERS;
import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.STATIC_ENVIRONMENT;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * A tile an enemy or object stamp was made from leaves every stored scene: its cells are emptied and the stamp is
 * placed on the NPC layer at each of them, once.
 */
class LevelSceneServiceTileStampTest {
    private static final int TILE = 1042;
    private static final int OTHER = 1043;

    private final LevelSceneRepository repository = mock(LevelSceneRepository.class);
    private final LevelSceneService service = new LevelSceneService(
        repository,
        mock(TileService.class),
        mock(PortalService.class),
        mock(LevelObjectService.class)
    );

    @Test
    @DisplayName("Each cell of the tile is emptied and gets the enemy, on the NPC layer, once even if already there")
    void theEnemyTakesTheTilesCells() {
        // Prepare
        final LevelSceneLayerData npcs = layer(NON_PLAYABLE_CHARACTERS, 0, 0, 0, 0);
        npcs.setEnemyPlacements(new ArrayList<>(List.of(new EnemyPlacementRecord("goomba", 48, 0))));
        when(repository.findById("scene")).thenReturn(Optional.of(record(
            layer(STATIC_ENVIRONMENT, TILE, OTHER, 0, 0),
            layer(DECORATIONS_LAND, 0, 0, 0, TILE),
            npcs
        )));

        // Execute
        final int cells = service.replaceTileWithStamp("scene", TILE, "goomba", null);

        // Verify
        final LevelSceneRecord saved = saved();
        assertThat(cells).isEqualTo(2);
        assertThat(saved.getLayers().get(STATIC_ENVIRONMENT.name()).getTileIds()).containsExactly(0, OTHER, 0, 0);
        assertThat(saved.getLayers().get(DECORATIONS_LAND.name()).getTileIds()).containsExactly(0, 0, 0, 0);
        assertThat(saved.getLayers().get(NON_PLAYABLE_CHARACTERS.name()).getEnemyPlacements())
            .containsExactlyInAnyOrder(
                new EnemyPlacementRecord("goomba", 0, 0),
                new EnemyPlacementRecord("goomba", 48, 0)
            );
    }

    @Test
    @DisplayName("An object stamp is placed on the cell; a scene without the tile is not saved")
    void anObjectTakesTheCellAndOtherScenesStay() {
        // Prepare
        when(repository.findById("with")).thenReturn(Optional.of(record(
            layer(STATIC_ENVIRONMENT, 0, TILE, 0, 0),
            layer(NON_PLAYABLE_CHARACTERS, 0, 0, 0, 0)
        )));
        when(repository.findById("without")).thenReturn(Optional.of(record(
            layer(STATIC_ENVIRONMENT, OTHER, 0, 0, 0),
            layer(NON_PLAYABLE_CHARACTERS, 0, 0, 0, 0)
        )));

        // Execute
        final int without = service.replaceTileWithStamp("without", TILE, null, "platform");
        verify(repository, never()).upsert(any());
        service.replaceTileWithStamp("with", TILE, null, "platform");

        // Verify
        assertThat(without).isZero();
        assertThat(saved().getLayers().get(NON_PLAYABLE_CHARACTERS.name()).getObjectPlacements())
            .containsExactly(new ObjectPlacementRecord("platform", 1, 0, null));
    }

    private LevelSceneRecord saved() {
        final ArgumentCaptor<LevelSceneRecord> saved = ArgumentCaptor.forClass(LevelSceneRecord.class);
        verify(repository).upsert(saved.capture());
        return saved.getValue();
    }

    private LevelSceneRecord record(final LevelSceneLayerData... layers) {
        final LevelSceneRecord.LevelSceneRecordBuilder builder = LevelSceneRecord.builder()
            .id("scene")
            .rows(1)
            .columns(4);
        for (final LevelSceneLayerData layer : layers) {
            builder.layer(layer.getType().name(), layer);
        }
        return builder.build();
    }

    private LevelSceneLayerData layer(final LevelSceneLayerType type, final int... tileIds) {
        return LevelSceneLayerData.builder().type(type).tileIds(tileIds).build();
    }
}