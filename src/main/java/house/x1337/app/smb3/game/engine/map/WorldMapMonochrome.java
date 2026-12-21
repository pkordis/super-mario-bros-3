package house.x1337.app.smb3.game.engine.map;

import com.jme3.material.MatParamTexture;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.texture.Image;
import com.jme3.texture.Texture;
import com.jme3.texture.Texture2D;
import lombok.RequiredArgsConstructor;

import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.Map;

import static com.jme3.texture.Image.Format.ABGR8;
import static com.jme3.texture.Image.Format.RGBA8;
import static com.jme3.util.BufferUtils.createByteBuffer;

/**
 * Shows the world map in grey or back in colour, by giving every textured quad under its node a grey copy of its
 * texture, made once, and putting the colour one back. A quad whose texture has changed since keeps the new one.
 */
@RequiredArgsConstructor
public final class WorldMapMonochrome {
    private static final String COLOUR_MAP = "ColorMap";
    private static final float RED_WEIGHT = 0.299f;
    private static final float GREEN_WEIGHT = 0.587f;
    private static final float BLUE_WEIGHT = 0.114f;

    private final Node node;
    private final Map<Texture, Texture> greyCopies = new HashMap<>();
    private final Map<Geometry, Texture> colourTextures = new HashMap<>();
    private boolean grey;

    public void show(final boolean inGrey) {
        if (inGrey == grey) {
            return;
        }
        grey = inGrey;
        node.depthFirstTraversal(spatial -> {
            if (spatial instanceof final Geometry geometry) {
                if (inGrey) {
                    toGrey(geometry);
                } else {
                    toColour(geometry);
                }
            }
        });
        if (!inGrey) {
            colourTextures.clear();
        }
    }

    private void toGrey(final Geometry geometry) {
        final MatParamTexture parameter = geometry.getMaterial().getTextureParam(COLOUR_MAP);
        if (parameter == null || parameter.getTextureValue() == null) {
            return;
        }
        final Texture colour = parameter.getTextureValue();
        final Texture greyCopy = greyCopies.computeIfAbsent(colour, this::greyCopyOf);
        if (greyCopy != colour) {
            colourTextures.put(geometry, colour);
            geometry.getMaterial().setTexture(COLOUR_MAP, greyCopy);
        }
    }

    private void toColour(final Geometry geometry) {
        final Texture colour = colourTextures.get(geometry);
        final MatParamTexture parameter = geometry.getMaterial().getTextureParam(COLOUR_MAP);
        if (colour != null && parameter != null && parameter.getTextureValue() == greyCopies.get(colour)) {
            geometry.getMaterial().setTexture(COLOUR_MAP, colour);
        }
    }

    /** @return a grey copy of {@code colour}, or {@code colour} itself when its pixels cannot be read */
    Texture greyCopyOf(final Texture colour) {
        final Image image = colour.getImage();
        if (image == null || image.getData(0) == null || image.getFormat() != RGBA8 && image.getFormat() != ABGR8) {
            return colour;
        }
        final boolean alphaFirst = image.getFormat() == ABGR8;
        final ByteBuffer source = image.getData(0).duplicate();
        source.rewind();
        final ByteBuffer copy = createByteBuffer(source.remaining());
        while (source.remaining() >= 4) {
            final int first = source.get() & 255;
            final int second = source.get() & 255;
            final int third = source.get() & 255;
            final int fourth = source.get() & 255;
            final int red = alphaFirst ? fourth : first;
            final int green = alphaFirst ? third : second;
            final int blue = alphaFirst ? second : third;
            final byte level = (byte) Math.round(red * RED_WEIGHT + green * GREEN_WEIGHT + blue * BLUE_WEIGHT);
            if (alphaFirst) {
                copy.put((byte) first).put(level).put(level).put(level);
            } else {
                copy.put(level).put(level).put(level).put((byte) fourth);
            }
        }
        copy.flip();
        final Texture2D greyTexture = new Texture2D(new Image(
            image.getFormat(), image.getWidth(), image.getHeight(), copy, image.getColorSpace()));
        greyTexture.setMagFilter(colour.getMagFilter());
        greyTexture.setMinFilter(colour.getMinFilter());
        greyTexture.setWrap(Texture.WrapAxis.S, colour.getWrap(Texture.WrapAxis.S));
        greyTexture.setWrap(Texture.WrapAxis.T, colour.getWrap(Texture.WrapAxis.T));
        return greyTexture;
    }
}
