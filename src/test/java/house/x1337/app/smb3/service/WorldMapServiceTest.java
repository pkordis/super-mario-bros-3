package house.x1337.app.smb3.service;

import house.x1337.app.smb3.enumeration.WorldMapLayerType;
import house.x1337.app.smb3.game.map.WorldMap;
import house.x1337.app.smb3.model.game.WorldMapDimensions;
import house.x1337.app.smb3.model.repository.WorldMapRecord;
import house.x1337.app.smb3.model.repository.WorldMapRecord.WorldMapLayerData;
import house.x1337.app.smb3.model.service.TileMoveSummary;
import house.x1337.app.smb3.repository.WorldMapRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static house.x1337.app.smb3.enumeration.MusicTrack.OVERWORLD;
import static house.x1337.app.smb3.enumeration.MusicTrack.WARP_ZONE;
import static house.x1337.app.smb3.enumeration.MusicTrack.WORLD_1_GRASS_LAND;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.BACKGROUND;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.DECORATIONS;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.PATHS_AND_LEVELS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class WorldMapServiceTest {
    private static final int TILE = 1042;
    private static final int OTHER = 1043;
    private static final long UPDATED_AT = 123_456L;

    private final WorldMapRepository repository = mock(WorldMapRepository.class);
    private final LevelService levelService = mock(LevelService.class);
    private final WorldMapService service = new WorldMapService(repository, mock(TileService.class), levelService);

    @Test
    @DisplayName("Saving stores a normalized record and stamps when it was edited")
    void savingStampsTheUpdate() {
        // Prepare
        final WorldMap map = blankMap();
        map.setBackgroundMusic(WORLD_1_GRASS_LAND);
        final long before = System.currentTimeMillis();

        // Execute
        service.save(map);

        // Verify
        final ArgumentCaptor<WorldMapRecord> saved = ArgumentCaptor.forClass(WorldMapRecord.class);
        verify(repository).upsert(saved.capture());
        assertThat(saved.getValue().getUpdatedAt()).isGreaterThanOrEqualTo(before);
        assertThat(map.getUpdatedAt()).as("The map knows it was saved").isEqualTo(saved.getValue().getUpdatedAt());
        assertThat(saved.getValue().getBackgroundMusic()).isEqualTo(WORLD_1_GRASS_LAND);
        assertThat(saved.getValue().getLayers()).hasSize(WorldMapLayerType.values().length);
    }

    @Test
    @DisplayName("A map plays a looping world map track or none")
    void onlyLoopingWorldMapMusic() {
        // Execute & Verify
        assertThat(service.isWorldMapMusic(null)).isTrue();
        assertThat(service.isWorldMapMusic(WORLD_1_GRASS_LAND)).isTrue();
        assertThat(service.isWorldMapMusic(WARP_ZONE)).isTrue();
        assertThat(service.isWorldMapMusic(OVERWORLD)).as("A level scene track").isFalse();
    }

    @Test
    @DisplayName("Saving a map with a level scene track is refused and stores nothing")
    void levelSceneMusicIsRefused() {
        // Prepare
        final WorldMap map = blankMap();
        map.setBackgroundMusic(OVERWORLD);

        // Execute & Verify
        assertThatThrownBy(() -> service.save(map)).isInstanceOf(IllegalArgumentException.class);
        verify(repository, never()).upsert(any());
    }

    @Test
    @DisplayName("The last edited map, a page and a map by id are read through the repository")
    void readsGoThroughTheRepository() {
        // Prepare
        final WorldMapRecord stored = record("world-1");
        when(repository.findLastEdited()).thenReturn(Optional.of(stored));
        when(repository.findPage(0, 10)).thenReturn(List.of(stored));
        when(repository.findById("world-1")).thenReturn(Optional.of(stored));

        // Execute & Verify
        assertThat(service.findLastEdited()).get().extracting(WorldMap::getId).isEqualTo("world-1");
        assertThat(service.findPage(0, 10)).extracting(WorldMap::getId).containsExactly("world-1");
        assertThat(service.findById("world-1")).get().extracting(WorldMap::getId).isEqualTo("world-1");
        assertThat(service.findById("missing")).isEmpty();
    }

    @Test
    @DisplayName("Deleting goes to the repository and takes the map's Levels with it")
    void deletingGoesToTheRepository() {
        // Execute
        service.delete("world-1");

        // Verify
        verify(repository).delete("world-1");
        verify(levelService).deleteByWorldMapId("world-1");
    }

    @Test
    @DisplayName("Counting finds the maps and cells a tile move changes, and saves nothing")
    void countingSavesNothing() {
        // Prepare
        storeMapsForTheMove();

        // Execute
        final TileMoveSummary summary = service.countTileCellsOutside(TILE, PATHS_AND_LEVELS);

        // Verify
        assertThat(summary).isEqualTo(new TileMoveSummary(1, 2));
        verify(repository, never()).upsert(any());
    }

    @Test
    @DisplayName("Moving a tile clears its old cells, fills the same cells of the new layer and saves only that map")
    void movingRewritesTheLayers() {
        // Prepare
        storeMapsForTheMove();

        // Execute
        final TileMoveSummary summary = service.moveTile(TILE, PATHS_AND_LEVELS);

        // Verify
        final ArgumentCaptor<WorldMapRecord> saved = ArgumentCaptor.forClass(WorldMapRecord.class);
        verify(repository, times(1)).upsert(saved.capture());
        final WorldMapRecord record = saved.getValue();
        assertThat(summary).isEqualTo(new TileMoveSummary(1, 2));
        assertThat(record.getId()).isEqualTo("with");
        assertThat(tileIds(record, DECORATIONS)).containsExactly(0, 0, 0, OTHER);
        assertThat(tileIds(record, PATHS_AND_LEVELS))
            .as("The tile overwrites what the paths layer held in that cell")
            .containsExactly(TILE, 0, TILE, 0);
        assertThat(tileIds(record, BACKGROUND)).as("Untouched layers stay empty").containsExactly(0, 0, 0, 0);
        assertThat(record.getUpdatedAt()).as("The last edited time is kept").isEqualTo(UPDATED_AT);
    }

    @Test
    @DisplayName("Replacing a tile in a map rewrites every layer's cells of it and keeps the last edited time")
    void replacingRewritesEveryLayer() {
        // Prepare
        storeMapsForTheMove();

        // Execute
        final int replaced = service.replaceTile("with", OTHER, TILE);

        // Verify
        final ArgumentCaptor<WorldMapRecord> saved = ArgumentCaptor.forClass(WorldMapRecord.class);
        verify(repository, times(1)).upsert(saved.capture());
        assertThat(replaced).isEqualTo(2);
        assertThat(tileIds(saved.getValue(), DECORATIONS)).containsExactly(TILE, 0, TILE, TILE);
        assertThat(tileIds(saved.getValue(), PATHS_AND_LEVELS)).containsExactly(0, 0, TILE, 0);
        assertThat(saved.getValue().getUpdatedAt()).isEqualTo(UPDATED_AT);
    }

    private void storeMapsForTheMove() {
        final Map<String, String> titles = new LinkedHashMap<>();
        titles.put("with", "With the tile");
        titles.put("without", "Without the tile");
        when(repository.findTitlesById()).thenReturn(titles);
        when(repository.findById("with")).thenAnswer(invocation -> Optional.of(record(
            "with",
            layer(DECORATIONS, TILE, 0, TILE, OTHER),
            layer(PATHS_AND_LEVELS, 0, 0, OTHER, 0)
        )));
        when(repository.findById("without")).thenAnswer(invocation -> Optional.of(record(
            "without",
            layer(DECORATIONS, OTHER, OTHER, 0, 0)
        )));
    }

    private WorldMap blankMap() {
        return WorldMap.builder().title("World 1").dimensions(new WorldMapDimensions(64, 9)).build();
    }

    private WorldMapRecord record(final String id, final WorldMapLayerData... layers) {
        final WorldMapRecord.WorldMapRecordBuilder builder = WorldMapRecord.builder()
            .id(id)
            .rows(1)
            .columns(4)
            .updatedAt(UPDATED_AT);
        for (final WorldMapLayerData layer : layers) {
            builder.layer(layer.getType().name(), layer);
        }
        return builder.build();
    }

    private WorldMapLayerData layer(final WorldMapLayerType type, final int... tileIds) {
        return WorldMapLayerData.builder().type(type).tileIds(tileIds).build();
    }

    private int[] tileIds(final WorldMapRecord record, final WorldMapLayerType type) {
        return record.getLayers().get(type.name()).getTileIds();
    }
}
