package house.x1337.app.smb3.game.sprite;

import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.converter.ImageResourceConverter;
import house.x1337.app.smb3.enumeration.LevelObjectTypeSingleTiled;
import house.x1337.app.smb3.enumeration.TileType;
import house.x1337.app.smb3.model.ImageResource;
import house.x1337.app.smb3.model.repository.LevelObjectRecord;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.service.LevelObjectService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.awt.Color;
import java.util.Arrays;
import java.util.Optional;

import static house.x1337.app.smb3.enumeration.LevelObjectTypeSingleTiled.SOLID_OBJECT;
import static house.x1337.app.smb3.enumeration.LevelObjectTypeSingleTiled.EMPTY_BLOCK;
import static house.x1337.app.smb3.enumeration.LevelObjectTypeSingleTiled.SUPER_LEAF;
import static house.x1337.app.smb3.enumeration.TileType.OBJECT_INTERACTIVE_SINGLE;
import static house.x1337.app.smb3.enumeration.TileType.SOLID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

/** A level object tile is drawn with its type's extracted sprite, in the default or the fortress colours. */
class LevelObjectPicturesTest {
    private static final String EMPTY = "classpath:/sprites/object/block/empty/frame_0.png";
    private static final String FORTRESS_EMPTY = "classpath:/sprites/fortress/object/block/empty/frame_0.png";
    private static final String LEAF = "classpath:/sprites/reward/leaf/leaf_normal.png";
    private static final int[] AUTHORS_PIXELS = new int[256];

    private final LevelObjectService levelObjectService = mock(LevelObjectService.class);
    private MockedStatic<StaticBeanFactory> staticBeanFactory;
    private LevelObjectPictures pictures;

    @BeforeEach
    void prepare() {
        staticBeanFactory = mockStatic(StaticBeanFactory.class);
        staticBeanFactory.when(() -> StaticBeanFactory.getBean(ImageResource.class))
            .thenAnswer(invocation -> new ImageResource());
        pictures = new LevelObjectPictures(levelObjectService);
    }

    @AfterEach
    void tearDown() {
        staticBeanFactory.close();
    }

    @Test
    @DisplayName("An empty block tile shows the extracted empty block, its fortress version in a fortress")
    void anObjectTileShowsTheSprite() {
        // Prepare
        final Tile tile = tileOf(OBJECT_INTERACTIVE_SINGLE, EMPTY_BLOCK);

        // Execute
        final Optional<int[]> byDefault = pictures.pixelsFor(tile, false);
        final Optional<int[]> inAFortress = pictures.pixelsFor(tile, true);

        // Verify
        assertThat(byDefault).hasValueSatisfying(pixels -> assertThat(pixels).isEqualTo(pixelsOf(EMPTY)));
        assertThat(inAFortress).hasValueSatisfying(pixels -> assertThat(pixels).isEqualTo(pixelsOf(FORTRESS_EMPTY)));
        assertThat(pixelsOf(FORTRESS_EMPTY)).isNotEqualTo(pixelsOf(EMPTY));
    }

    @Test
    @DisplayName("A tile of another kind, or of a type with no picture, keeps its own pixels")
    void otherTilesKeepTheirPixels() {
        // Execute & Verify
        assertThat(pictures.pixelsFor(tileOf(SOLID, EMPTY_BLOCK), false)).isEmpty();
        assertThat(pictures.pixelsFor(tileOf(OBJECT_INTERACTIVE_SINGLE, SOLID_OBJECT), false)).isEmpty();
        assertThat(pictures.pixelsFor(null, false)).isEmpty();
    }

    @Test
    @DisplayName("The 16 x 14 Super Leaf stands on the tile's bottom edge, with two clear rows above it")
    void aSmallerPictureStandsOnTheBottomEdge() {
        // Execute
        final int[] pixels = pictures.pixelsFor(tileOf(OBJECT_INTERACTIVE_SINGLE, SUPER_LEAF), false).orElseThrow();

        // Verify
        assertThat(pixels).hasSize(256);
        assertThat(Arrays.copyOfRange(pixels, 0, 32)).containsOnly(0);
        assertThat(Arrays.copyOfRange(pixels, 32, 256)).isEqualTo(pixelsOf(LEAF));
    }

    @Test
    @DisplayName("In a fortress scene the editor's stamp takes the picture's fortress colours and keeps its own marks")
    void theStampTakesTheFortressColours() {
        // Prepare - the stamp is the plain empty block with a white mark in its corner
        final int white = Color.WHITE.getRGB();
        final int[] stamp = pixelsOf(EMPTY).clone();
        stamp[0] = white;
        final Tile tile = tileOf(OBJECT_INTERACTIVE_SINGLE, EMPTY_BLOCK, stamp);

        // Execute
        final int[] recoloured = pictures.inFortressColours(tile).orElseThrow();

        // Verify
        final int[] expected = pixelsOf(FORTRESS_EMPTY).clone();
        expected[0] = white;
        assertThat(recoloured).isEqualTo(expected);
        assertThat(pictures.inFortressColours(tileOf(SOLID, EMPTY_BLOCK, stamp))).isEmpty();
    }

    private Tile tileOf(final TileType type, final LevelObjectTypeSingleTiled objectType) {
        return tileOf(type, objectType, AUTHORS_PIXELS);
    }

    private Tile tileOf(final TileType type, final LevelObjectTypeSingleTiled objectType, final int[] pixels) {
        final Tile tile = Tile.builder().id(7).type(type).argbData(pixels).build();
        final LevelObjectRecord record = LevelObjectRecord.builder().id(7).type(objectType.name()).build();
        when(levelObjectService.findByTile(any())).thenReturn(Optional.of(record));
        return tile;
    }

    private int[] pixelsOf(final String path) {
        return new ImageResourceConverter().convert(path).defaultRgbData();
    }
}
