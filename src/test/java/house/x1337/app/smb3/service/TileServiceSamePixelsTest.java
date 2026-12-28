package house.x1337.app.smb3.service;

import house.x1337.app.smb3.enumeration.TileType;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.repository.TileRecord;
import house.x1337.app.smb3.model.service.TileAmbiguity;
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
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;

import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.enumeration.GameContext.LEVEL_SCENE;
import static house.x1337.app.smb3.enumeration.TileType.BACKGROUND_COLOR;
import static house.x1337.app.smb3.enumeration.TileType.CLOUD;
import static house.x1337.app.smb3.enumeration.TileType.ENEMY_PART;
import static house.x1337.app.smb3.enumeration.TileType.OBJECT_INTERACTIVE_SINGLE;
import static house.x1337.app.smb3.enumeration.TileType.SOLID;
import static house.x1337.app.smb3.enumeration.TileType.WATER;
import static java.awt.image.BufferedImage.TYPE_INT_ARGB;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Tiles with the same pixels, one per type: copies, the types left for them, and the choice an import of their pixels
 * leaves to the author.
 */
class TileServiceSamePixelsTest {
    private static final int SKY = 1100;
    private static final int SKY_COPY = 1101;
    private static final int GROUND = 1200;
    private static final int REPLACED = 1300;
    private static final int MERGED = 1400;
    private static final int STAMPED = 1500;
    private static final int UNTYPED = 1600;
    private static final int BLUE = 0xFF0000FF;
    private static final int BROWN = 0xFF804000;
    private static final int GREY = 0xFF808080;

    private final TileRepository tileRepository = mock(TileRepository.class);
    private final List<TileRecord> stored = new ArrayList<>();
    private TileService tileService;

    @BeforeEach
    void prepare() {
        stored.add(record(SKY, BLUE, BACKGROUND_COLOR).build());
        stored.add(record(GROUND, BROWN, SOLID).build());
        when(tileRepository.findAll()).thenReturn(stored);
        tileService = new TileService(tileRepository);
    }

    @Test
    @DisplayName("A copy is a new tile with the source's pixels and description, of the chosen type and with no link")
    void aCopyIsANewTileOfTheChosenType() {
        // Prepare
        stored.set(0, record(SKY, BLUE, BACKGROUND_COLOR).description("Sky").levelObjectId(SKY).build());
        tileService.initCache();
        final Tile sky = tile(SKY);

        // Execute
        final Tile copy = tileService.copyAsType(sky, WATER);

        // Verify
        assertThat(copy.getId()).isNotEqualTo(SKY);
        assertThat(copy.getType()).isEqualTo(WATER);
        assertThat(copy.getSha256()).isEqualTo(sky.getSha256());
        assertThat(copy.getArgbData()).isEqualTo(sky.getArgbData());
        assertThat(copy.getDescription()).isEqualTo("Sky");
        assertThat(copy.getLevelObjectId()).as("The link stays with the source").isNull();
        assertThat(copy.getContext()).isEqualTo(LEVEL_SCENE);
        verify(tileRepository).insert(any(TileRecord.class));
        assertThat(tile(SKY).getType()).as("The source is left as it was").isEqualTo(BACKGROUND_COLOR);
    }

    @Test
    @DisplayName("A copy cannot take a type a tile with the same pixels already has")
    void aCopyCannotTakeATakenType() {
        // Prepare
        tileService.initCache();
        final Tile copy = tileService.copyAsType(tile(SKY), WATER);

        // Execute & Verify
        assertThat(tileService.getTypesTakenBySamePixels(tile(SKY))).containsExactly(WATER);
        assertThat(tileService.getTypesTakenBySamePixels(copy)).containsExactly(BACKGROUND_COLOR);
        assertThat(tileService.getTypesTakenBySamePixels(tile(GROUND))).isEmpty();
        assertThatThrownBy(() -> tileService.copyAsType(copy, BACKGROUND_COLOR))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("Replaced, merged and stamped tiles hold no type for the tiles with their pixels")
    void hiddenTilesHoldNoType() {
        // Prepare
        stored.add(record(REPLACED, BLUE, WATER).replacedByTileId(GROUND).build());
        stored.add(record(MERGED, BLUE, CLOUD).levelObjectId(GROUND).build());
        stored.add(record(STAMPED, BLUE, SOLID).replacedByEnemyStampId("goomba").build());
        tileService.initCache();

        // Execute & Verify
        assertThat(tileService.getTypesTakenBySamePixels(tile(SKY))).isEmpty();
    }

    @Test
    @DisplayName("An import of pixels only one tile has puts it in the cell and asks nothing")
    void oneTileIsNoAmbiguity() {
        // Prepare
        tileService.initCache();

        // Execute
        final TileImportResult result = tileService.importFromImage(imageOf(BLUE, BROWN, BLUE), LEVEL_SCENE);

        // Verify
        assertThat(result.ambiguities()).isEmpty();
        assertThat(result.grid()[0]).extracting(Tile::getId).containsExactly(SKY, GROUND, SKY);
        assertThat(result.newTiles()).isEmpty();
    }

    @Test
    @DisplayName("An import of pixels several tiles have lists them once, with every cell, and takes the choice")
    void severalTilesAreOneAmbiguity() {
        // Prepare
        tileService.initCache();
        final Tile copy = tileService.copyAsType(tile(SKY), WATER);

        // Execute
        final TileImportResult result = tileService.importFromImage(imageOf(BLUE, BROWN, BLUE), LEVEL_SCENE);
        final TileAmbiguity ambiguity = result.ambiguities().getFirst();
        result.resolve(ambiguity, copy);

        // Verify
        assertThat(result.ambiguities()).hasSize(1);
        assertThat(ambiguity.candidates()).extracting(Tile::getId).containsExactly(SKY, copy.getId());
        assertThat(ambiguity.cells()).containsExactly(Coordinates.of(0, 0), Coordinates.of(2, 0));
        assertThat(result.grid()[0]).extracting(Tile::getId).containsExactly(copy.getId(), GROUND, copy.getId());
    }

    @Test
    @DisplayName("Editing a tile changes no tile the import offers, whichever was saved last")
    void savingChangesNothing() {
        // Prepare
        tileService.initCache();
        final Tile copy = tileService.copyAsType(tile(SKY), WATER);
        final Tile sky = tile(SKY);
        sky.setDescription("Sky");
        tileService.updateTile(sky);

        // Execute
        final TileImportResult result = tileService.importFromImage(imageOf(BLUE), LEVEL_SCENE);

        // Verify
        assertThat(result.ambiguities().getFirst().candidates()).extracting(Tile::getId)
            .containsExactly(SKY, copy.getId());
    }

    @Test
    @DisplayName("A replaced or merged tile stands for its target, so leading to a candidate makes no second option")
    void standInsAreNotOptionsOfTheirOwn() {
        // Prepare
        stored.add(record(REPLACED, BLUE, WATER).replacedByTileId(SKY).build());
        stored.add(record(MERGED, BLUE, CLOUD).levelObjectId(SKY).build());
        tileService.initCache();

        // Execute
        final TileImportResult result = tileService.importFromImage(imageOf(BLUE), LEVEL_SCENE);

        // Verify
        assertThat(result.ambiguities()).isEmpty();
        assertThat(result.grid()[0][0].getId()).isEqualTo(SKY);
    }

    @Test
    @DisplayName("A tile replaced by a stamp is offered beside the other tiles with its pixels")
    void aStampedTileIsAnOption() {
        // Prepare
        stored.add(record(STAMPED, BLUE, OBJECT_INTERACTIVE_SINGLE).replacedByEnemyStampId("goomba").build());
        tileService.initCache();

        // Execute
        final TileImportResult result = tileService.importFromImage(imageOf(BLUE), LEVEL_SCENE);

        // Verify
        assertThat(result.ambiguities().getFirst().candidates()).extracting(Tile::getId)
            .containsExactly(SKY, STAMPED);
    }

    @Test
    @DisplayName("A tile without a type is no option when one with a type has the same pixels")
    void anUntypedTileGivesWay() {
        // Prepare
        stored.add(record(UNTYPED, BLUE, null).build());
        tileService.initCache();

        // Execute
        final TileImportResult result = tileService.importFromImage(imageOf(BLUE), LEVEL_SCENE);

        // Verify
        assertThat(result.ambiguities()).isEmpty();
        assertThat(result.grid()[0][0].getId()).isEqualTo(SKY);
    }

    @Test
    @DisplayName("A tile cannot take pixels another tile of its type already has")
    void pixelsGoOnlyWhereTheTypeIsFree() {
        // Prepare
        stored.add(record(UNTYPED, BLUE, null).build());
        stored.add(record(SKY_COPY, GREY, BACKGROUND_COLOR).build());
        tileService.initCache();

        // Execute & Verify
        assertThat(tileService.canTakePixels(tile(GROUND), untyped())).isTrue();
        assertThat(tileService.canTakePixels(tile(SKY_COPY), untyped())).isFalse();
        assertThatThrownBy(() -> tileService.replacePixels(tile(SKY_COPY), untyped(), pixelsOf(BLUE)))
            .isInstanceOf(IllegalArgumentException.class);
        verify(tileRepository, never()).delete(UNTYPED);
    }

    @Test
    @DisplayName("A new custom tile cannot take a type a tile with the same pixels already has")
    void aCustomTileCannotTakeATakenType() {
        // Prepare
        tileService.initCache();

        // Execute & Verify
        assertThatThrownBy(() -> tileService.createCustomTile(BACKGROUND_COLOR, null, pixelsOf(BLUE), pixelsOf(BLUE)))
            .isInstanceOf(IllegalArgumentException.class);
        assertThat(tileService.createCustomTile(CLOUD, null, pixelsOf(BLUE), pixelsOf(BLUE)).getType())
            .isEqualTo(CLOUD);
    }

    @Test
    @DisplayName("An enemy part is the enemy part tile with its pixels, when there is one")
    void anEnemyPartPrefersTheEnemyPartTile() {
        // Prepare
        stored.add(record(SKY_COPY, BLUE, ENEMY_PART).build());
        tileService.initCache();

        // Execute
        final int[] ids = tileService.createEnemyPartTiles(List.of(pixelsOf(BLUE)), null, LEVEL_SCENE);

        // Verify
        assertThat(ids).containsExactly(SKY_COPY);
    }

    private Tile untyped() {
        return tileService.getUnresolvedTiles().getFirst();
    }

    private Tile tile(final int id) {
        return tileService.findById(id).orElseThrow();
    }

    private TileRecord.TileRecordBuilder record(
        final int id,
        final int argb,
        final TileType type
    ) {
        final int[] pixels = pixelsOf(argb);
        return TileRecord.builder()
            .id(id)
            .sha256(sha256Of(pixels))
            .context(LEVEL_SCENE)
            .type(type)
            .originalArgbData(pixels)
            .argbData(type == null ? null : pixels);
    }

    private BufferedImage imageOf(final int... colours) {
        final BufferedImage image = new BufferedImage(
            colours.length * TILE_SPRITE_SIZE,
            TILE_SPRITE_SIZE,
            TYPE_INT_ARGB
        );
        for (int column = 0; column < colours.length; column++) {
            image.setRGB(
                column * TILE_SPRITE_SIZE,
                0,
                TILE_SPRITE_SIZE,
                TILE_SPRITE_SIZE,
                pixelsOf(colours[column]),
                0,
                TILE_SPRITE_SIZE
            );
        }
        return image;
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
