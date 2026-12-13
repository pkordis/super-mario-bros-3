package house.x1337.app.smb3.util.converter;

import house.x1337.app.smb3.enumeration.WorldMapLayerType;
import house.x1337.app.smb3.game.map.WorldMap;
import house.x1337.app.smb3.model.game.enemy.EnemyPlacement;
import house.x1337.app.smb3.model.repository.EnemyPlacementRecord;
import house.x1337.app.smb3.model.repository.WorldMapRecord;
import house.x1337.app.smb3.model.repository.WorldMapRecord.WorldMapLayerData;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.util.provider.TilesProvider;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static house.x1337.app.smb3.GameConstants.NULL_TILE;
import static house.x1337.app.smb3.enumeration.MusicTrack.WORLD_2_DESERT_LAND;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.ACTIVE_MAP_OBJECTS;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.BACKGROUND;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.DECORATIONS;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.PATHS_AND_LEVELS;
import static org.assertj.core.api.Assertions.assertThat;

class WorldMapConverterTest {
    private static final Tile LAND = Tile.builder().id(1001).build();
    private static final Tile PATH = Tile.builder().id(1002).build();
    private static final int UNKNOWN_TILE = 9999;

    private final WorldMapConverter converter = new WorldMapConverter() {
        private final Map<Integer, Tile> tiles = Map.of(LAND.getId(), LAND, PATH.getId(), PATH);

        @Override
        public TilesProvider getTilesProvider() {
            return id -> Optional.ofNullable(tiles.get(id));
        }
    };

    @Test
    @DisplayName("A stored map becomes a map with every layer as a full grid of its tiles")
    void aRecordBecomesAMap() {
        // Prepare
        final WorldMapRecord record = WorldMapRecord.builder()
            .id("world-2")
            .title("World 2")
            .description("Desert Land")
            .rows(2)
            .columns(2)
            .updatedAt(42L)
            .backgroundMusic(WORLD_2_DESERT_LAND)
            .layer(BACKGROUND.name(), layer(BACKGROUND, List.of(), 1001, 1001, 1001, 1001))
            .layer(PATHS_AND_LEVELS.name(), layer(PATHS_AND_LEVELS, List.of(), 0, 1002, UNKNOWN_TILE))
            .layer(ACTIVE_MAP_OBJECTS.name(), layer(
                ACTIVE_MAP_OBJECTS,
                List.of(new EnemyPlacementRecord("hammer-bro", 20, 4))
            ))
            .build();

        // Execute
        final WorldMap map = converter.toWorldMap(record);

        // Verify
        assertThat(map.getId()).isEqualTo("world-2");
        assertThat(map.getTitle()).isEqualTo("World 2");
        assertThat(map.getDescription()).isEqualTo("Desert Land");
        assertThat(map.getUpdatedAt()).isEqualTo(42L);
        assertThat(map.getBackgroundMusic()).isEqualTo(WORLD_2_DESERT_LAND);
        assertThat(map.getDimensions().columns()).isEqualTo(2);
        assertThat(map.getDimensions().rows()).isEqualTo(2);
        assertThat(map.getLayers()).containsOnlyKeys(WorldMapLayerType.values());
        assertThat(cells(map, BACKGROUND)).containsOnly(LAND);
        assertThat(cells(map, PATHS_AND_LEVELS))
            .as("An empty cell, a missing cell and a tile that no longer resolves all become the empty tile")
            .containsExactly(NULL_TILE, PATH, NULL_TILE, NULL_TILE);
        assertThat(cells(map, DECORATIONS)).as("A layer missing from the record is empty").containsOnly(NULL_TILE);
        assertThat(map.getLayer(ACTIVE_MAP_OBJECTS).getEnemyPlacements())
            .containsExactly(new EnemyPlacement("hammer-bro", 20, 4));
        assertThat(map.getLayer(BACKGROUND).isVisible()).isTrue();
    }

    @Test
    @DisplayName("A map turned into a record and back is the same map, world number included")
    void aMapSurvivesTheRoundTrip() {
        // Prepare
        final WorldMap original = converter.toWorldMap(WorldMapRecord.builder()
            .id("world-2")
            .number(2)
            .title("World 2")
            .rows(1)
            .columns(3)
            .updatedAt(7L)
            .layer(BACKGROUND.name(), layer(BACKGROUND, List.of(), 1001, 1001, 1002))
            .layer(ACTIVE_MAP_OBJECTS.name(), layer(
                ACTIVE_MAP_OBJECTS,
                List.of(new EnemyPlacementRecord("airship", 32, 0)),
                0, 0, 0
            ))
            .build());

        // Execute
        final WorldMapRecord record = converter.toWorldMapRecord(original);
        final WorldMap copy = converter.toWorldMap(record);

        // Verify
        assertThat(record.getUpdatedAt()).isEqualTo(7L);
        assertThat(record.getNumber()).isEqualTo(2);
        assertThat(copy.getNumber()).isEqualTo(2);
        assertThat(record.getLayers()).containsOnlyKeys(
            BACKGROUND.name(),
            DECORATIONS.name(),
            PATHS_AND_LEVELS.name(),
            ACTIVE_MAP_OBJECTS.name()
        );
        assertThat(record.getLayers().get(BACKGROUND.name()).getTileIds()).containsExactly(1001, 1001, 1002);
        assertThat(record.getLayers().get(DECORATIONS.name()).getTileIds()).containsExactly(0, 0, 0);
        assertThat(record.getLayers().get(ACTIVE_MAP_OBJECTS.name()).getEnemyPlacements())
            .containsExactly(new EnemyPlacementRecord("airship", 32, 0));
        for (final WorldMapLayerType type : WorldMapLayerType.values()) {
            assertThat(cells(copy, type)).as("The %s layer", type).isEqualTo(cells(original, type));
        }
        assertThat(copy.getLayer(ACTIVE_MAP_OBJECTS).getEnemyPlacements())
            .isEqualTo(original.getLayer(ACTIVE_MAP_OBJECTS).getEnemyPlacements());
    }

    @Test
    @DisplayName("Normalizing keeps the world number and fills every layer, sharing no array with the record")
    void normalizingFillsEveryLayer() {
        // Prepare
        final int[] background = {1001, 1002};
        final WorldMapRecord record = WorldMapRecord.builder()
            .id("world-3")
            .number(3)
            .rows(2)
            .columns(2)
            .layer(BACKGROUND.name(), WorldMapLayerData.builder().type(BACKGROUND).tileIds(background).build())
            .build();

        // Execute
        final WorldMapRecord normalized = converter.normalize(record);

        // Verify
        assertThat(normalized.getNumber()).as("Kept, as every field of the record").isEqualTo(3);
        assertThat(normalized.getLayers()).hasSize(WorldMapLayerType.values().length);
        assertThat(normalized.getLayers().get(BACKGROUND.name()).getTileIds()).containsExactly(1001, 1002, 0, 0);
        assertThat(normalized.getLayers().get(BACKGROUND.name()).getTileIds()).isNotSameAs(background);
        assertThat(normalized.getLayers().values()).allSatisfy(layer -> {
            assertThat(layer.getTileIds()).hasSize(4);
            assertThat(layer.getEnemyPlacements()).isNotNull();
        });
        assertThat(normalized.getLayers().get(PATHS_AND_LEVELS.name()).getType()).isEqualTo(PATHS_AND_LEVELS);
    }

    private WorldMapLayerData layer(
        final WorldMapLayerType type,
        final List<EnemyPlacementRecord> placements,
        final int... tileIds
    ) {
        return WorldMapLayerData.builder().type(type).tileIds(tileIds).enemyPlacements(placements).build();
    }

    private List<Tile> cells(final WorldMap map, final WorldMapLayerType type) {
        return Arrays.stream(map.getLayer(type).getTiles()).flatMap(Arrays::stream).toList();
    }
}
