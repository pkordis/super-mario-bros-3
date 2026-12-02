package house.x1337.app.smb3.ui.editor.map.browse;

import house.x1337.app.smb3.game.map.WorldMap;
import house.x1337.app.smb3.model.game.WorldMapDimensions;
import house.x1337.app.smb3.service.WorldMapService;
import house.x1337.app.smb3.ui.editor.map.tab.WorldMapTabs;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Browse Maps lists what the world map service stores, opens a map through the world map tabs and deletes it
 * through the service.
 */
class WorldMapCatalogTest {
    private final WorldMapService worldMapService = mock(WorldMapService.class);
    private final WorldMapTabs worldMapTabs = mock(WorldMapTabs.class);
    private final WorldMapCatalog catalog = new WorldMapCatalog(worldMapService, worldMapTabs);
    private final WorldMap worldMap = WorldMap.builder()
        .id("world-1")
        .title("World 1")
        .dimensions(new WorldMapDimensions(64, 9))
        .build();

    @Test
    @DisplayName("A page is the service's page, in the service's order, newest first")
    void aPageComesFromTheService() {
        // Prepare
        final WorldMap older = WorldMap.builder().id("world-2").build();
        when(worldMapService.findPage(25, 25)).thenReturn(List.of(worldMap, older));

        // Execute
        final List<WorldMap> page = catalog.findPage(25, 25);

        // Verify
        assertThat(page).containsExactly(worldMap, older);
    }

    @Test
    @DisplayName("Open goes through the world map tabs, Delete and edits through the service")
    void theButtonsReachTheTabsAndTheService() {
        // Execute
        catalog.open(worldMap);
        catalog.delete(worldMap);
        catalog.save(worldMap);

        // Verify
        verify(worldMapTabs).open(worldMap);
        verify(worldMapService).delete("world-1");
        verify(worldMapService).save(worldMap);
    }

    @Test
    @DisplayName("A map is named Map, its size reads columns by rows, and its preview is a world map one")
    void theTableAndPreview() {
        // Execute & Verify
        assertThat(catalog.getEntryName()).isEqualTo("Map");
        assertThat(catalog.describeSize(worldMap)).isEqualTo("64 × 9");
        assertThat(catalog.createPreviewPanel()).isInstanceOf(WorldMapPreviewPanel.class);
    }
}
