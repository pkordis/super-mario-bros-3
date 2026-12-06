package house.x1337.app.smb3.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** A tile is replaced in every stored level scene, then every stored world map, telling the count done after each. */
class TileReferenceReplacementTest {
    private static final int FROM = 1170;
    private static final int TO = 1223;

    private final LevelSceneService levelSceneService = mock(LevelSceneService.class);
    private final WorldMapService worldMapService = mock(WorldMapService.class);
    private final TileReferenceReplacement replacement =
        new TileReferenceReplacement(levelSceneService, worldMapService);

    @BeforeEach
    void prepare() {
        final Map<String, String> scenes = new LinkedHashMap<>();
        scenes.put("scene-1", "W01-L01");
        scenes.put("scene-2", "W01-L02");
        when(levelSceneService.findTitlesById()).thenReturn(scenes);
        when(worldMapService.findTitlesById()).thenReturn(Map.of("map-1", "World 1"));
        when(levelSceneService.replaceTile("scene-2", FROM, TO)).thenReturn(3);
        when(worldMapService.replaceTile("map-1", FROM, TO)).thenReturn(4);
    }

    @Test
    @DisplayName("Every scene and map is updated in turn, and the count done is told after each one")
    void everyAreaIsUpdated() {
        // Prepare
        final List<Integer> progress = new ArrayList<>();

        // Execute
        final int cells = replacement.replace(FROM, TO, progress::add);

        // Verify
        assertThat(replacement.countAreas()).isEqualTo(3);
        assertThat(cells).isEqualTo(7);
        assertThat(progress).containsExactly(1, 2, 3);
        final InOrder order = inOrder(levelSceneService, worldMapService);
        order.verify(levelSceneService).replaceTile("scene-1", FROM, TO);
        order.verify(levelSceneService).replaceTile("scene-2", FROM, TO);
        order.verify(worldMapService).replaceTile("map-1", FROM, TO);
    }
}
