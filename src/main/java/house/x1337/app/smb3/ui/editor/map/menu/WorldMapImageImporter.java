package house.x1337.app.smb3.ui.editor.map.menu;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.model.service.TileImportResult;
import house.x1337.app.smb3.service.TileService;
import lombok.RequiredArgsConstructor;

import java.awt.image.BufferedImage;

import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.enumeration.GameContext.WORLD_MAP;

/**
 * Cuts a world map image into tiles of the {@code WORLD_MAP} context. An image whose sides are not multiples of the
 * tile size, or whose size in tiles is outside {@link WorldMapSizeRules}, is refused before any tile is stored.
 */
@Singleton
@RequiredArgsConstructor
public class WorldMapImageImporter {
    private final TileService tileService;
    private final WorldMapSizeRules sizeRules;

    /**
     * @throws IllegalArgumentException when the image cannot be a map, with a message for the author
     */
    public TileImportResult importImage(final BufferedImage image) {
        tileService.assertTileGridMultiples(image);
        final int columns = image.getWidth() / TILE_SPRITE_SIZE;
        final int rows = image.getHeight() / TILE_SPRITE_SIZE;
        if (sizeRules.validate(columns, rows).isPresent()) {
            throw new IllegalArgumentException(
                "The image is " + columns + " x " + rows + " tiles, outside the map bounds: " + sizeRules.describe()
            );
        }
        return tileService.importFromImage(image, WORLD_MAP);
    }
}
