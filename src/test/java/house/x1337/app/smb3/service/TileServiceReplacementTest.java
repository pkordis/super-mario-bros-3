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
import static house.x1337.app.smb3.enumeration.TileType.SOLID;
import static java.awt.image.BufferedImage.TYPE_INT_ARGB;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * A replaced tile names the tile that replaced it: it leaves the Tiles palette, and an import of its pixels gets the
 * end of its chain of replacements, in its own context.
 */
class TileServiceReplacementTest {
    private static final int FIRST = 1100;
    private static final int SECOND = 1200;
    private static final int THIRD = 1300;
    private static final int OTHER_CONTEXT = 1400;
    private static final int LOOP_A = 1500;
    private static final int LOOP_B = 1600;
    private static final int SPARE = 1700;
    private static final int RED = 0xFFFF0000;
    private static final int GREEN = 0xFF00FF00;
    private static final int BLUE = 0xFF0000FF;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int BLACK = 0xFF000000;
    private static final int GREY = 0xFF808080;
    private static final int YELLOW = 0xFFFFFF00;

    private final TileRepository tileRepository = mock(TileRepository.class);
    private TileService tileService;

    @BeforeEach
    void prepare() {
        when(tileRepository.findAll()).thenReturn(List.of(
            stored(FIRST, RED, LEVEL_SCENE, SECOND),
            stored(SECOND, GREEN, LEVEL_SCENE, THIRD),
            stored(THIRD, BLUE, LEVEL_SCENE, null),
            stored(OTHER_CONTEXT, WHITE, WORLD_MAP, THIRD),
            stored(LOOP_A, BLACK, LEVEL_SCENE, LOOP_B),
            stored(LOOP_B, GREY, LEVEL_SCENE, LOOP_A),
            stored(SPARE, YELLOW, LEVEL_SCENE, null)
        ));
        tileService = new TileService(tileRepository);
        tileService.initCache();
    }

    @Test
    @DisplayName("A replacement is the end of the chain, in the tile's own context; a loop leads nowhere")
    void findsTheEndOfTheChain() {
        // Execute & Verify
        assertThat(tileService.findReplacement(tile(FIRST))).map(Tile::getId).contains(THIRD);
        assertThat(tileService.findReplacement(tile(SECOND))).map(Tile::getId).contains(THIRD);
        assertThat(tileService.findReplacement(tile(THIRD))).as("Never replaced").isEmpty();
        assertThat(tileService.findReplacement(tile(OTHER_CONTEXT))).as("Another context").isEmpty();
        assertThat(tileService.findReplacement(tile(LOOP_A))).as("A loop").isEmpty();
    }

    @Test
    @DisplayName("A replaced tile is not offered in the Tiles palette")
    void aReplacedTileLeavesThePalette() {
        // Execute & Verify
        assertThat(tileService.getClassifiedTiles(LEVEL_SCENE))
            .extracting(Tile::getId)
            .as("The tiles of a loop replace nothing")
            .containsExactly(THIRD, LOOP_A, LOOP_B, SPARE);
    }

    @Test
    @DisplayName("An import of a replaced tile's pixels gets its replacement and makes no new tile")
    void anImportGetsTheReplacement() {
        // Prepare
        final BufferedImage image = new BufferedImage(TILE_SPRITE_SIZE, TILE_SPRITE_SIZE, TYPE_INT_ARGB);
        image.setRGB(0, 0, TILE_SPRITE_SIZE, TILE_SPRITE_SIZE, pixelsOf(RED), 0, TILE_SPRITE_SIZE);

        // Execute
        final TileImportResult result = tileService.importFromImage(image, LEVEL_SCENE);

        // Verify
        assertThat(result.grid()[0][0].getId()).isEqualTo(THIRD);
        assertThat(result.newTiles()).isEmpty();
    }

    @Test
    @DisplayName("Marking a tile replaced stores the replacement and takes it out of the palette")
    void markingStoresTheReplacement() {
        // Prepare
        final Tile third = tile(THIRD);

        // Execute
        tileService.markReplaced(third, tile(SPARE));

        // Verify
        assertThat(third.getReplacedByTileId()).isEqualTo(SPARE);
        verify(tileRepository).updateReplacedBy(THIRD, SPARE);
        assertThat(tileService.findReplacement(tile(FIRST))).map(Tile::getId).as("The chain goes on").contains(SPARE);
        assertThat(tileService.getClassifiedTiles(LEVEL_SCENE)).extracting(Tile::getId).doesNotContain(THIRD);
    }

    private Tile tile(final int id) {
        return tileService.findById(id).orElseThrow();
    }

    private TileRecord stored(
        final int id,
        final int argb,
        final GameContext context,
        final Integer replacedBy
    ) {
        final int[] pixels = pixelsOf(argb);
        return TileRecord.builder()
            .id(id)
            .sha256(sha256Of(pixels))
            .context(context)
            .type(SOLID)
            .replacedByTileId(replacedBy)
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
