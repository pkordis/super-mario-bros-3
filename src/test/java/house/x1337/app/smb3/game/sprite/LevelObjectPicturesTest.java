package house.x1337.app.smb3.game.sprite;

import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.converter.ImageResourceConverter;
import house.x1337.app.smb3.enumeration.LevelObjectTypeSingleTiled;
import house.x1337.app.smb3.enumeration.TileType;
import house.x1337.app.smb3.model.ImageResource;
import house.x1337.app.smb3.model.game.ColorVariant;
import house.x1337.app.smb3.model.repository.LevelObjectRecord;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.service.LevelObjectService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static house.x1337.app.smb3.enumeration.LevelObjectTypeSingleTiled.EMPTY_BLOCK;
import static house.x1337.app.smb3.enumeration.LevelObjectTypeSingleTiled.QUESTION_BLOCK;
import static house.x1337.app.smb3.enumeration.LevelObjectTypeSingleTiled.SOLID_OBJECT;
import static house.x1337.app.smb3.enumeration.LevelObjectTypeSingleTiled.SUPER_LEAF;
import static house.x1337.app.smb3.enumeration.TileType.OBJECT_INTERACTIVE_SINGLE;
import static house.x1337.app.smb3.enumeration.TileType.SOLID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

/** A level object tile is drawn in the game with its type's extracted sprite, in its record's color variant. */
class LevelObjectPicturesTest {
    private static final String EMPTY = "classpath:/sprites/object/block/empty/0/frame_0.png";
    private static final String EMPTY_VARIANT_1 = "classpath:/sprites/object/block/empty/1/frame_0.png";
    private static final String LEAF = "classpath:/sprites/reward/leaf/0/leaf_normal.png";
    private static final int[] AUTHORS_PIXELS = new int[256];

    private final LevelObjectService levelObjectService = mock(LevelObjectService.class);
    private MockedStatic<StaticBeanFactory> staticBeanFactory;
    private LevelObjectPictures pictures;

    @BeforeEach
    void prepare() {
        staticBeanFactory = mockStatic(StaticBeanFactory.class);
        staticBeanFactory.when(() -> StaticBeanFactory.getBean(ImageResource.class))
            .thenAnswer(invocation -> new ImageResource());
        pictures = new LevelObjectPictures(levelObjectService, new ColorVariantSprites());
    }

    @AfterEach
    void tearDown() {
        staticBeanFactory.close();
    }

    @Test
    @DisplayName("An empty block tile shows the extracted empty block of its record's color variant")
    void anObjectTileShowsTheSpriteOfItsVariant() {
        // Execute
        final Optional<int[]> plain = pictures.pixelsFor(tileOf(OBJECT_INTERACTIVE_SINGLE, EMPTY_BLOCK, 0));
        final Optional<int[]> variant1 = pictures.pixelsFor(tileOf(OBJECT_INTERACTIVE_SINGLE, EMPTY_BLOCK, 1));

        // Verify
        assertThat(plain).hasValueSatisfying(pixels -> assertThat(pixels).isEqualTo(pixelsOf(EMPTY)));
        assertThat(variant1).hasValueSatisfying(pixels -> assertThat(pixels).isEqualTo(pixelsOf(EMPTY_VARIANT_1)));
        assertThat(pixelsOf(EMPTY_VARIANT_1)).isNotEqualTo(pixelsOf(EMPTY));
    }

    @Test
    @DisplayName("A tile of another kind, or of a type with no picture, keeps its own pixels")
    void otherTilesKeepTheirPixels() {
        // Execute & Verify
        assertThat(pictures.pixelsFor(tileOf(SOLID, EMPTY_BLOCK, 0))).isEmpty();
        assertThat(pictures.pixelsFor(tileOf(OBJECT_INTERACTIVE_SINGLE, SOLID_OBJECT, 0))).isEmpty();
        assertThat(pictures.pixelsFor(null)).isEmpty();
    }

    @Test
    @DisplayName("The 16 x 14 Super Leaf stands on the tile's bottom edge, with two clear rows above it")
    void aSmallerPictureStandsOnTheBottomEdge() {
        // Execute
        final int[] pixels = pictures.pixelsFor(tileOf(OBJECT_INTERACTIVE_SINGLE, SUPER_LEAF, 0)).orElseThrow();

        // Verify
        assertThat(pixels).hasSize(256);
        assertThat(Arrays.copyOfRange(pixels, 0, 32)).containsOnly(0);
        assertThat(Arrays.copyOfRange(pixels, 32, 256)).isEqualTo(pixelsOf(LEAF));
    }

    @Test
    @DisplayName("A color variant whose sprite is missing fails, naming the object type, the variant and the file")
    void aMissingVariantSpriteFails() {
        // Prepare
        final Tile tile = tileOf(OBJECT_INTERACTIVE_SINGLE, QUESTION_BLOCK, 14);

        // Execute & Verify
        assertThatThrownBy(() -> pictures.pixelsFor(tile))
            .isInstanceOfSatisfying(MissingColorVariantSpritesException.class, missing -> {
                assertThat(missing.getObjectType()).isEqualTo(QUESTION_BLOCK.getLabel());
                assertThat(missing.getVariant()).isEqualTo(new ColorVariant(14));
            })
            .hasMessageContaining("sprites/object/block/question/14/frame_0.png");
    }

    @Test
    @DisplayName("Each picture of a variant is read once")
    void aVariantPictureIsReadOnce() {
        // Execute
        final Optional<ImageResource> first = pictures.pictureOf(EMPTY_BLOCK, new ColorVariant(1));
        final Optional<ImageResource> second = pictures.pictureOf(EMPTY_BLOCK, new ColorVariant(1));

        // Verify
        assertThat(first).isPresent();
        assertThat(second.orElseThrow()).isSameAs(first.orElseThrow());
    }

    private Tile tileOf(
        final TileType type,
        final LevelObjectTypeSingleTiled objectType,
        final int variant
    ) {
        final Tile tile = Tile.builder().id(7).type(type).argbData(AUTHORS_PIXELS).build();
        final LevelObjectRecord record = LevelObjectRecord.builder()
            .id(7)
            .type(objectType.name())
            .colorVariant(variant)
            .build();
        when(levelObjectService.findByTile(any())).thenReturn(Optional.of(record));
        return tile;
    }

    private int[] pixelsOf(final String path) {
        return new ImageResourceConverter().convert(path).getRgbData();
    }
}
