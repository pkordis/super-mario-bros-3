package house.x1337.app.smb3.game.engine.map;

import com.jme3.material.MatParamTexture;
import com.jme3.material.Material;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.shape.Quad;
import com.jme3.texture.Image;
import com.jme3.texture.Texture;
import com.jme3.texture.Texture2D;
import com.jme3.texture.image.ColorSpace;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;

import static com.jme3.texture.Image.Format.RGBA8;
import static com.jme3.util.BufferUtils.createByteBuffer;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** The map turns grey by giving its quads grey copies of their textures, alpha kept, and turns back to colour. */
class WorldMapMonochromeTest {
    @Test
    @DisplayName("A grey copy has every pixel at its colour's brightness, and keeps its transparency")
    void aGreyCopy() {
        // Prepare
        final Texture colour = textureOf(255, 0, 0, 128);
        final WorldMapMonochrome monochrome = new WorldMapMonochrome(new Node());

        // Execute
        final ByteBuffer grey = monochrome.greyCopyOf(colour).getImage().getData(0);

        // Verify
        assertThat(grey.get(0) & 255).as("Red").isEqualTo(76);
        assertThat(grey.get(1) & 255).as("Green").isEqualTo(76);
        assertThat(grey.get(2) & 255).as("Blue").isEqualTo(76);
        assertThat(grey.get(3) & 255).as("Alpha").isEqualTo(128);
    }

    @Test
    @DisplayName("Each quad shows its grey copy, then its own texture again")
    void greyAndBack() {
        // Prepare
        final Texture colour = textureOf(0, 255, 0, 255);
        final Texture[] shown = {colour};
        final Material material = mock(Material.class);
        final MatParamTexture parameter = mock(MatParamTexture.class);
        when(material.getTextureParam("ColorMap")).thenReturn(parameter);
        when(parameter.getTextureValue()).thenAnswer(invocation -> shown[0]);
        doAnswer(invocation -> {
            shown[0] = invocation.getArgument(1);
            return null;
        }).when(material).setTexture(eq("ColorMap"), any(Texture.class));
        final Geometry quad = new Geometry("quad", new Quad(1, 1));
        quad.setMaterial(material);
        final Node node = new Node();
        node.attachChild(quad);
        final WorldMapMonochrome monochrome = new WorldMapMonochrome(node);

        // Execute
        monochrome.show(true);
        final Texture inGrey = shown[0];
        monochrome.show(false);

        // Verify
        assertThat(inGrey).isNotSameAs(colour);
        assertThat(inGrey.getImage().getData(0).get(0) & 255).isEqualTo(150);
        assertThat(shown[0]).isSameAs(colour);
    }

    private Texture textureOf(final int red, final int green, final int blue, final int alpha) {
        final ByteBuffer buffer = createByteBuffer(4);
        buffer.put((byte) red).put((byte) green).put((byte) blue).put((byte) alpha).flip();
        return new Texture2D(new Image(RGBA8, 1, 1, buffer, ColorSpace.Linear));
    }
}
