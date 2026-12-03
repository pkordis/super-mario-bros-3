package house.x1337.app.smb3.ui.editor.map.menu;

import house.x1337.app.smb3.model.service.TileImportResult;
import house.x1337.app.smb3.repository.TileRepository;
import house.x1337.app.smb3.service.TileService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.awt.image.BufferedImage;
import java.util.List;

import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.enumeration.GameContext.WORLD_MAP;
import static java.awt.image.BufferedImage.TYPE_INT_ARGB;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * A world map image is cut into {@code WORLD_MAP} tiles only when it fits the map bounds; otherwise nothing is stored.
 */
class WorldMapImageImporterTest {
    private TileRepository tileRepository;
    private WorldMapImageImporter importer;

    @BeforeEach
    void prepare() {
        tileRepository = mock(TileRepository.class);
        when(tileRepository.findAll()).thenReturn(List.of());
        final TileService tileService = new TileService(tileRepository);
        tileService.initCache();
        importer = new WorldMapImageImporter(tileService, new WorldMapSizeRules());
    }

    @Test
    @DisplayName("An image within the bounds becomes a grid of its size, every new tile of the world map context")
    void anImageWithinTheBoundsIsImported() {
        // Prepare
        final BufferedImage image = imageOf(64, 9);
        image.setRGB(0, 0, 0xFF00FF00);

        // Execute
        final TileImportResult result = importer.importImage(image);

        // Verify
        assertThat(result.columns()).isEqualTo(64);
        assertThat(result.rows()).isEqualTo(9);
        assertThat(result.newTiles())
            .as("The plain tile and the one with a green pixel")
            .hasSize(2)
            .allSatisfy(tile -> assertThat(tile.getContext()).isEqualTo(WORLD_MAP));
        verify(tileRepository, times(2)).insert(any());
    }

    @ParameterizedTest(name = "{0} x {1} tiles")
    @CsvSource({"63, 9", "64, 8", "257, 9", "64, 257"})
    @DisplayName("An image outside the bounds is refused with the bounds named, and no tile is stored")
    void anImageOutsideTheBoundsIsRefused(final int columns, final int rows) {
        // Prepare
        final BufferedImage image = imageOf(columns, rows);

        // Execute & Verify
        assertThatThrownBy(() -> importer.importImage(image))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("The image is " + columns + " x " + rows
                + " tiles, outside the map bounds: 64 to 256 columns, 9 to 256 rows.");
        verify(tileRepository, never()).insert(any());
    }

    @Test
    @DisplayName("An image whose sides are not multiples of the tile size is refused and no tile is stored")
    void aWrongSizedImageIsRefused() {
        // Prepare
        final BufferedImage image = new BufferedImage(64 * TILE_SPRITE_SIZE + 3, 9 * TILE_SPRITE_SIZE, TYPE_INT_ARGB);

        // Execute & Verify
        assertThatThrownBy(() -> importer.importImage(image))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("are not multiples of");
        verify(tileRepository, never()).insert(any());
    }

    private BufferedImage imageOf(final int columns, final int rows) {
        return new BufferedImage(columns * TILE_SPRITE_SIZE, rows * TILE_SPRITE_SIZE, TYPE_INT_ARGB);
    }
}
