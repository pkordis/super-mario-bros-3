package house.x1337.app.smb3.game.level.scene;

import com.jme3.scene.Geometry;
import com.jme3.scene.Spatial;
import com.jme3.texture.Image;
import com.jme3.texture.Texture2D;
import house.x1337.app.smb3.model.game.LevelSceneDimensions;

import java.nio.ByteBuffer;

import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static java.lang.Math.clamp;

/**
 * Clears part of a tile layer's baked texture to transparent, so a sprite drawn over it in its place shows, through
 * its own transparent pixels, the layers behind rather than the tiles it replaces. A rebuilt level bakes the layer
 * again, whole.
 */
public final class BakedLayerEraser {
    static final int RGBA_BYTES = 4;

    /**
     * @param layer the layer's geometry; anything else, or {@code null}, is left alone
     * @param left  the rectangle's left edge, in scene pixels
     * @param top   the rectangle's top edge, in scene pixels from the scene's top
     */
    public void erase(
        final Spatial layer,
        final LevelSceneDimensions dimensions,
        final int left,
        final int top,
        final int width,
        final int height
    ) {
        if (!(layer instanceof final Geometry geometry)
            || geometry.getMaterial() == null
            || geometry.getMaterial().getTextureParam("ColorMap") == null
            || !(geometry.getMaterial().getTextureParam("ColorMap").getTextureValue()
            instanceof final Texture2D texture)) {
            return;
        }
        final Image image = texture.getImage();
        final ByteBuffer buffer = image.getData(0);
        final int imageWidth = dimensions.columns() * TILE_SPRITE_SIZE;
        final int imageHeight = dimensions.rows() * TILE_SPRITE_SIZE;
        for (int y = clamp(top, 0, imageHeight); y < clamp(top + height, 0, imageHeight); y++) {
            // The baked image's rows run from the scene's bottom up
            final int imageRow = imageHeight - 1 - y;
            for (int x = clamp(left, 0, imageWidth); x < clamp(left + width, 0, imageWidth); x++) {
                final int index = (imageRow * imageWidth + x) * RGBA_BYTES;
                for (int channel = 0; channel < RGBA_BYTES; channel++) {
                    buffer.put(index + channel, (byte) 0);
                }
            }
        }
        image.setUpdateNeeded();
    }
}
