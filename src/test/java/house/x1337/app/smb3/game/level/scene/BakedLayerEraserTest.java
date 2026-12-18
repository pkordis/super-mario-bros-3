package house.x1337.app.smb3.game.level.scene;

import com.jme3.material.MatParamTexture;
import com.jme3.material.Material;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.texture.Image;
import com.jme3.texture.Texture2D;
import com.jme3.texture.image.ColorSpace;
import com.jme3.util.BufferUtils;
import house.x1337.app.smb3.model.game.LevelSceneDimensions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;

import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.game.level.scene.BakedLayerEraser.RGBA_BYTES;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** A rectangle of a baked layer, in scene pixels from the top, becomes transparent; the rest stays. */
class BakedLayerEraserTest {
    private static final LevelSceneDimensions DIMENSIONS = new LevelSceneDimensions(4, 3);
    private static final int WIDTH = DIMENSIONS.columns() * TILE_SPRITE_SIZE;
    private static final int HEIGHT = DIMENSIONS.rows() * TILE_SPRITE_SIZE;

    private final BakedLayerEraser eraser = new BakedLayerEraser();
    private final ByteBuffer pixels = BufferUtils.createByteBuffer(WIDTH * HEIGHT * RGBA_BYTES);
    private final Geometry layer = mock(Geometry.class);

    @BeforeEach
    void prepare() {
        while (pixels.hasRemaining()) {
            pixels.put((byte) -1);
        }
        pixels.flip();
        final Material material = mock(Material.class);
        final MatParamTexture colorMap = mock(MatParamTexture.class);
        when(layer.getMaterial()).thenReturn(material);
        when(material.getTextureParam("ColorMap")).thenReturn(colorMap);
        when(colorMap.getTextureValue())
            .thenReturn(new Texture2D(new Image(Image.Format.RGBA8, WIDTH, HEIGHT, pixels, ColorSpace.Linear)));
    }

    @Test
    @DisplayName("Only the rectangle is cleared, counted from the scene's top")
    void onlyTheRectangleIsCleared() {
        // Execute - a chest's upper row at column 1, row 1: x 16-47, y 16-31
        eraser.erase(layer, DIMENSIONS, TILE_SPRITE_SIZE, TILE_SPRITE_SIZE, 2 * TILE_SPRITE_SIZE, TILE_SPRITE_SIZE);

        // Verify - the image's rows run from the bottom, so scene y 16-31 is image rows 16-31 of 48
        assertThat(alphaAt(16, 16)).as("The rectangle's corner").isZero();
        assertThat(alphaAt(31, 47)).as("The rectangle's opposite corner").isZero();
        assertThat(alphaAt(5, 20)).as("Below it").isEqualTo(255);
        assertThat(alphaAt(40, 20)).as("Above it").isEqualTo(255);
        assertThat(alphaAt(20, 48)).as("Right of it").isEqualTo(255);
    }

    @Test
    @DisplayName("A rectangle past the scene's edges is cut to the scene, and a missing layer is left alone")
    void theEdgesAreRespected() {
        // Execute & Verify
        assertThatCode(() -> eraser.erase(layer, DIMENSIONS, -8, -8, WIDTH + 16, HEIGHT + 16))
            .doesNotThrowAnyException();
        assertThat(alphaAt(0, 0)).isZero();
        assertThatCode(() -> eraser.erase(null, DIMENSIONS, 0, 0, 1, 1)).doesNotThrowAnyException();
        assertThatCode(() -> eraser.erase(new Node("Not a geometry"), DIMENSIONS, 0, 0, 1, 1))
            .doesNotThrowAnyException();
    }

    private int alphaAt(
        final int imageRow,
        final int column
    ) {
        return pixels.get((imageRow * WIDTH + column) * RGBA_BYTES + 3) & 255;
    }
}
