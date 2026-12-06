package house.x1337.app.smb3.service;

import house.x1337.app.smb3.enumeration.GameContext;
import house.x1337.app.smb3.model.repository.TileRecord;
import house.x1337.app.smb3.model.service.TileImportResult;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.repository.TileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;
import java.nio.ByteBuffer;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;

import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.enumeration.GameContext.LEVEL_SCENE;
import static house.x1337.app.smb3.enumeration.GameContext.WORLD_MAP;
import static house.x1337.app.smb3.enumeration.TileType.MAP_BUSH_TREE;
import static java.awt.image.BufferedImage.TYPE_INT_ARGB;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * A tile linked to another tile's object has been merged into that tile: it leaves the Tiles palettes, and an import
 * of its pixels gets the tile it was merged into.
 */
class TileServiceMergeTest {
    private static final int MERGED = 1170;
    private static final int OBJECT_TILE = 1223;
    private static final int OWN_OBJECT_TILE = 1300;
    private static final int OTHER_CONTEXT_TILE = 1400;
    private static final int GREEN = 0xFF00FF00;
    private static final int BLUE = 0xFF0000FF;
    private static final int RED = 0xFFFF0000;

    private TileService tileService;

    @BeforeEach
    void prepare() {
        final TileRepository tileRepository = mock(TileRepository.class);
        when(tileRepository.findAll()).thenReturn(List.of(
            stored(MERGED, GREEN, WORLD_MAP, OBJECT_TILE),
            stored(OBJECT_TILE, BLUE, WORLD_MAP, null),
            stored(OWN_OBJECT_TILE, RED, WORLD_MAP, OWN_OBJECT_TILE),
            stored(OTHER_CONTEXT_TILE, RED, LEVEL_SCENE, OBJECT_TILE)
        ));
        tileService = new TileService(tileRepository);
        tileService.initCache();
    }

    @Test
    @DisplayName("Only a tile linked to another tile of its context has been merged into it")
    void findsTheMergeTarget() {
        // Execute & Verify
        assertThat(tileService.findMergeTarget(tile(MERGED))).map(Tile::getId).contains(OBJECT_TILE);
        assertThat(tileService.findMergeTarget(tile(OBJECT_TILE))).as("Not linked").isEmpty();
        assertThat(tileService.findMergeTarget(tile(OWN_OBJECT_TILE))).as("Linked to its own object").isEmpty();
        assertThat(tileService.findMergeTarget(tile(OTHER_CONTEXT_TILE))).as("Another context").isEmpty();
    }

    @Test
    @DisplayName("A merged tile is not offered in the Tiles palette")
    void aMergedTileLeavesThePalette() {
        // Execute & Verify
        assertThat(tileService.getClassifiedTiles(WORLD_MAP))
            .extracting(Tile::getId)
            .containsExactlyInAnyOrder(OBJECT_TILE, OWN_OBJECT_TILE);
    }

    @Test
    @DisplayName("An import of a merged tile's pixels gets the tile it was merged into")
    void anImportGetsTheMergeTarget() {
        // Prepare
        final BufferedImage image = new BufferedImage(TILE_SPRITE_SIZE, TILE_SPRITE_SIZE, TYPE_INT_ARGB);
        image.setRGB(0, 0, TILE_SPRITE_SIZE, TILE_SPRITE_SIZE, pixelsOf(GREEN), 0, TILE_SPRITE_SIZE);

        // Execute
        final TileImportResult result = tileService.importFromImage(image, WORLD_MAP);

        // Verify
        assertThat(result.grid()[0][0].getId()).isEqualTo(OBJECT_TILE);
        assertThat(result.newTiles()).isEmpty();
    }

    private Tile tile(final int id) {
        return tileService.findById(id).orElseThrow();
    }

    private TileRecord stored(final int id, final int argb, final GameContext context, final Integer linkedTo) {
        final int[] pixels = pixelsOf(argb);
        return TileRecord.builder()
            .id(id)
            .sha256(sha256Of(pixels))
            .context(context)
            .type(MAP_BUSH_TREE)
            .levelObjectId(linkedTo)
            .originalArgbData(pixels)
            .argbData(pixels)
            .build();
    }

    private String sha256Of(final int[] pixels) {
        final ByteBuffer bytes = ByteBuffer.allocate(pixels.length * Integer.BYTES);
        for (final int pixel : pixels) {
            bytes.putInt(pixel);
        }
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes.array()));
        } catch (final NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private int[] pixelsOf(final int argb) {
        final int[] pixels = new int[TILE_SPRITE_SIZE * TILE_SPRITE_SIZE];
        Arrays.fill(pixels, argb);
        return pixels;
    }
}
