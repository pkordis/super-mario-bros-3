package house.x1337.app.smb3.game.camera;

import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static java.lang.Math.clamp;

/**
 * Horizontal camera scroll for a level: the screen holds still while the player moves inside a band from the screen's
 * centre to {@value #WINDOW_PIXELS} px left of it, and scrolls only to keep the player inside that band. See
 * kb/camera.md, "Horizontal scroll window".
 */
public final class LevelSceneHorizontalScroll {
    static final int WINDOW_PIXELS = 16;
    private static final float WINDOW_WIDTH = (float) WINDOW_PIXELS / TILE_SPRITE_SIZE;

    private float cameraX;
    private boolean placed;

    /**
     * @param playerX  the player's left edge, in game units
     * @param minimumX the lowest camera centre the level allows, in game units
     * @param maximumX the highest camera centre the level allows, in game units
     * @return the camera centre X, in game units
     */
    public float follow(
        final float playerX,
        final float minimumX,
        final float maximumX
    ) {
        final float keepsPlayerInWindow = placed ? clamp(cameraX, playerX, playerX + WINDOW_WIDTH) : playerX;
        cameraX = clamp(keepsPlayerInWindow, minimumX, maximumX);
        placed = true;
        return cameraX;
    }

    public void reset() {
        placed = false;
    }
}
