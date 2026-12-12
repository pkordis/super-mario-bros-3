package house.x1337.app.smb3.service;

import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.repository.TileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.util.Arrays;

import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.enumeration.GameContext.LEVEL_SCENE;
import static house.x1337.app.smb3.enumeration.TileType.SOLID;
import static java.awt.image.BufferedImage.TYPE_INT_ARGB;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

/** A tile with a type taking the pixels of an unresolved one, which is deleted. */
class TileServiceReplacePixelsTest {
    private static final int OLD_PIXEL = Color.GREEN.getRGB();
    private static final int NEW_PIXEL = Color.RED.getRGB();

    private final TileRepository repository = mock(TileRepository.class);
    private final TileService tileService = new TileService(repository);

    private Tile target;
    private Tile source;

    @BeforeEach
    void prepare() {
        target = importTile(OLD_PIXEL);
        target.setType(SOLID);
        target.setArgbData(pixels(OLD_PIXEL));
        tileService.updateTile(target);
        source = importTile(NEW_PIXEL);
    }

    @Test
    @DisplayName("The typed tile takes the sha256, the original pixels and the given pixels, and is stored")
    void theTargetTakesThePixels() {
        // Prepare
        final String newSha256 = source.getSha256();
        final int[] drawn = pixels(0);

        // Execute
        tileService.replacePixels(target, source, drawn);

        // Verify
        assertThat(target.getSha256()).isEqualTo(newSha256);
        assertThat(target.getOriginalArgbData()).isEqualTo(pixels(NEW_PIXEL));
        assertThat(target.getArgbData()).isEqualTo(drawn);
        assertThat(target.getType()).as("The type is kept").isEqualTo(SOLID);
        final InOrder order = inOrder(repository);
        order.verify(repository).delete(source.getId());
        order.verify(repository).updatePixels(target.getId(), newSha256, pixels(NEW_PIXEL), drawn);
    }

    @Test
    @DisplayName("The unresolved tile is gone from the store and from the unresolved tiles")
    void theSourceIsDeleted() {
        // Execute
        tileService.replacePixels(target, source, pixels(NEW_PIXEL));

        // Verify
        assertThat(tileService.getUnresolvedTiles()).isEmpty();
        assertThat(tileService.findById(source.getId())).isEmpty();
        assertThat(tileService.findById(target.getId())).containsSame(target);
    }

    @Test
    @DisplayName("A later import of the new pixels gets the typed tile, and one of its old pixels a new tile")
    void laterImportsFollowThePixels() {
        // Prepare
        tileService.replacePixels(target, source, pixels(NEW_PIXEL));

        // Execute
        final Tile newPixels = importTile(NEW_PIXEL);
        final Tile oldPixels = importTile(OLD_PIXEL);

        // Verify
        assertThat(newPixels).isSameAs(target);
        assertThat(oldPixels.getId()).isNotIn(target.getId(), source.getId());
        verify(repository, times(3)).insert(any());
    }

    private Tile importTile(final int argb) {
        final BufferedImage image = new BufferedImage(TILE_SPRITE_SIZE, TILE_SPRITE_SIZE, TYPE_INT_ARGB);
        image.setRGB(0, 0, TILE_SPRITE_SIZE, TILE_SPRITE_SIZE, pixels(argb), 0, TILE_SPRITE_SIZE);
        return tileService.importFromImage(image, LEVEL_SCENE).grid()[0][0];
    }

    private int[] pixels(final int argb) {
        final int[] pixels = new int[TILE_SPRITE_SIZE * TILE_SPRITE_SIZE];
        Arrays.fill(pixels, argb);
        return pixels;
    }
}
