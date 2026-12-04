package house.x1337.app.smb3.service;

import house.x1337.app.smb3.enumeration.GameContext;
import house.x1337.app.smb3.model.repository.TileRecord;
import house.x1337.app.smb3.model.service.TileImportResult;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.repository.TileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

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
import static house.x1337.app.smb3.enumeration.TileType.ENEMY_PART;
import static house.x1337.app.smb3.enumeration.TileType.OBJECT_INTERACTIVE_SINGLE;
import static house.x1337.app.smb3.enumeration.TileType.SOLID;
import static java.awt.image.BufferedImage.TYPE_INT_ARGB;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Every tile belongs to a level scene or a world map, and only tiles of the same context are reused. */
class TileServiceGameContextTest {
    private static final int GREEN = 0xFF00FF00;
    private static final int BLUE = 0xFF0000FF;

    private TileRepository tileRepository;
    private TileService tileService;

    @BeforeEach
    void prepare() {
        tileRepository = mock(TileRepository.class);
        final List<TileRecord> stored = List.of(
            storedTile(1000, GREEN, LEVEL_SCENE),
            storedTile(1001, BLUE, WORLD_MAP)
        );
        when(tileRepository.findAll()).thenReturn(stored);
        tileService = new TileService(tileRepository);
        tileService.initCache();
    }

    @Test
    @DisplayName("A stored tile keeps its context when it is read")
    void aStoredTileKeepsItsContext() {
        // Execute & Verify
        assertThat(tileService.findById(1000)).get().extracting(Tile::getContext).isEqualTo(LEVEL_SCENE);
        assertThat(tileService.findById(1001)).get().extracting(Tile::getContext).isEqualTo(WORLD_MAP);
    }

    @Test
    @DisplayName("A level scene import creates its new tiles with the level scene context")
    void aLevelSceneImportCreatesLevelSceneTiles() {
        // Prepare
        final BufferedImage image = imageOf(0xFF123456, 0xFF654321);

        // Execute
        final TileImportResult result = tileService.importFromImage(image, LEVEL_SCENE);

        // Verify
        assertThat(result.newTiles())
            .hasSize(2)
            .allSatisfy(tile -> assertThat(tile.getContext()).isEqualTo(LEVEL_SCENE));
        assertThat(insertedRecords())
            .as("The stored records carry the context too")
            .allSatisfy(record -> assertThat(record.getContext()).isEqualTo(LEVEL_SCENE));
    }

    @Test
    @DisplayName("An import reuses a stored tile with the same pixels only when it has the same context")
    void reuseIsScopedToTheContext() {
        // Prepare
        final BufferedImage image = imageOf(GREEN, BLUE);

        // Execute
        final TileImportResult result = tileService.importFromImage(image, LEVEL_SCENE);

        // Verify
        final List<Tile> row = Arrays.asList(result.grid()[0]);
        assertThat(row.getFirst().getId()).as("The level scene tile is reused").isEqualTo(1000);
        assertThat(row.get(1).getId()).as("The world map tile is not").isNotEqualTo(1001);
        assertThat(result.newTiles()).extracting(Tile::getContext).containsExactly(LEVEL_SCENE);
    }

    @Test
    @DisplayName("A world map import never reuses a level scene tile")
    void aWorldMapImportDoesNotReuseLevelSceneTiles() {
        // Prepare
        final BufferedImage image = imageOf(GREEN, BLUE);

        // Execute
        final TileImportResult result = tileService.importFromImage(image, WORLD_MAP);

        // Verify
        final List<Tile> row = Arrays.asList(result.grid()[0]);
        assertThat(row.getFirst().getId()).as("The level scene tile is not reused").isNotEqualTo(1000);
        assertThat(row.getFirst().getContext()).isEqualTo(WORLD_MAP);
        assertThat(row.get(1).getId()).as("The world map tile is reused").isEqualTo(1001);
    }

    @Test
    @DisplayName("A custom level object tile is created with the level scene context")
    void aCustomTileIsALevelSceneTile() {
        // Prepare
        final int[] pixels = pixelsOf(0xFF777777);

        // Execute
        final TileRecord record = tileService.createCustomTile(OBJECT_INTERACTIVE_SINGLE, "Brick", pixels, pixels);

        // Verify
        assertThat(record.getContext()).isEqualTo(LEVEL_SCENE);
        assertThat(tileService.findById(record.getId())).get().extracting(Tile::getContext).isEqualTo(LEVEL_SCENE);
    }

    @Test
    @DisplayName("Enemy parts are created with the level scene context and never reuse a world map tile")
    void enemyPartsAreLevelSceneTiles() {
        // Execute
        final int[] tileIds = tileService.createEnemyPartTiles(List.of(pixelsOf(BLUE)), "Goomba", LEVEL_SCENE);

        // Verify
        assertThat(tileIds[0]).as("The world map tile with the same pixels is not reused").isNotEqualTo(1001);
        assertThat(tileService.findById(tileIds[0])).get().extracting(Tile::getContext).isEqualTo(LEVEL_SCENE);
    }

    @Test
    @DisplayName("A map NPC part is created with the world map context and never reuses a level scene tile")
    void mapNpcPartsAreWorldMapTiles() {
        // Execute
        final int[] tileIds = tileService.createEnemyPartTiles(List.of(pixelsOf(GREEN)), "Hammer Bro", WORLD_MAP);

        // Verify
        assertThat(tileIds[0]).as("The level scene tile with the same pixels is not reused").isNotEqualTo(1000);
        assertThat(tileService.findById(tileIds[0])).get().satisfies(part -> {
            assertThat(part.getContext()).isEqualTo(WORLD_MAP);
            assertThat(part.getType()).isEqualTo(ENEMY_PART);
        });
        assertThat(tileService.getClassifiedTiles(WORLD_MAP))
            .as("A part is not a classified tile of the map palette")
            .extracting(Tile::getId)
            .containsExactly(1001);
    }

    @Test
    @DisplayName("Only an image of exactly one tile passes as a map NPC")
    void onlyASingleTileImagePassesAsAMapNpc() {
        // Prepare
        final BufferedImage single = new BufferedImage(TILE_SPRITE_SIZE, TILE_SPRITE_SIZE, TYPE_INT_ARGB);
        final BufferedImage wide = new BufferedImage(2 * TILE_SPRITE_SIZE, TILE_SPRITE_SIZE, TYPE_INT_ARGB);
        final BufferedImage small = new BufferedImage(8, 8, TYPE_INT_ARGB);

        // Execute & Verify
        assertThatCode(() -> tileService.assertSingleTile(single)).doesNotThrowAnyException();
        assertThatThrownBy(() -> tileService.assertSingleTile(wide))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("32x16");
        assertThatThrownBy(() -> tileService.assertSingleTile(small))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("exactly 16x16");
    }

    @Test
    @DisplayName("The classified tiles of a context leave out the other context's tiles")
    void classifiedTilesAreFilteredByContext() {
        // Execute & Verify
        assertThat(tileService.getClassifiedTiles(LEVEL_SCENE)).extracting(Tile::getId).containsExactly(1000);
        assertThat(tileService.getClassifiedTiles(WORLD_MAP)).extracting(Tile::getId).containsExactly(1001);
    }

    private List<TileRecord> insertedRecords() {
        final ArgumentCaptor<TileRecord> inserted = ArgumentCaptor.forClass(TileRecord.class);
        verify(tileRepository, atLeastOnce()).insert(inserted.capture());
        return inserted.getAllValues();
    }

    private TileRecord storedTile(final int id, final int argb, final GameContext context) {
        final int[] pixels = pixelsOf(argb);
        final String sha256 = sha256Of(pixels);
        return TileRecord.builder()
            .id(id)
            .sha256(sha256)
            .context(context)
            .type(SOLID)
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

    private BufferedImage imageOf(final int... argbPerTile) {
        final int width = TILE_SPRITE_SIZE * argbPerTile.length;
        final BufferedImage image = new BufferedImage(width, TILE_SPRITE_SIZE, TYPE_INT_ARGB);
        for (int index = 0; index < argbPerTile.length; index++) {
            final int[] pixels = pixelsOf(argbPerTile[index]);
            final int x = index * TILE_SPRITE_SIZE;
            image.setRGB(x, 0, TILE_SPRITE_SIZE, TILE_SPRITE_SIZE, pixels, 0, TILE_SPRITE_SIZE);
        }
        return image;
    }

    private int[] pixelsOf(final int argb) {
        final int[] pixels = new int[TILE_SPRITE_SIZE * TILE_SPRITE_SIZE];
        Arrays.fill(pixels, argb);
        return pixels;
    }
}
