package house.x1337.app.smb3.game.camera;

import com.jme3.scene.Spatial;
import house.x1337.app.smb3.annotation.Prototype;
import lombok.Getter;

import static house.x1337.app.smb3.GameConstants.FRUSTUM;
import static java.lang.Math.round;

/**
 * The grid of screen pixels, in game units, that the camera is placed on. Every moving sprite is placed on the same
 * grid through {@link #place(Spatial, float, float, float)}, so a sprite never shimmers by a fraction of a screen
 * pixel against the background or the view's edges. Each {@code GameEngine} owns one, which its camera fits to the
 * viewport every frame. Until the viewport is known, positions pass through unchanged. See kb/rendering.md,
 * "Screen-pixel grid".
 */
@Getter
@Prototype
public class ScreenPixelGrid {
    private float pixelSize;

    public void fitViewportHeight(final float viewportHeightPixels) {
        if (viewportHeightPixels > 0f) {
            pixelSize = 2f * FRUSTUM / viewportHeightPixels;
        }
    }

    public float snap(final float gameUnits) {
        if (pixelSize <= 0f) {
            return gameUnits;
        }
        return round(gameUnits / pixelSize) * pixelSize;
    }

    /**
     * Sets the spatial's local translation with X and Y on the grid; Z is a depth and stays exact. The spatial's parent
     * must itself sit on the grid, as the root node and the fixed scene layers do.
     */
    public void place(
        final Spatial spatial,
        final float x,
        final float y,
        final float z
    ) {
        spatial.setLocalTranslation(snap(x), snap(y), z);
    }
}
