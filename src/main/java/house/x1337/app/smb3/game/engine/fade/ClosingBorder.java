package house.x1337.app.smb3.game.engine.fade;

import static house.x1337.app.smb3.GameConstants.HUD_TILES_Y;
import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;

/**
 * The black border that closes in over the game area when a Level is entered from the world map: each tick paints one
 * more band of {@value #BAND_PIXELS} pixels on one side, top, bottom, right and left in turn, {@value #BANDS} bands in
 * all. Over the last {@link #HUD_ROWS} bands, the HUD's rows of {@value #BAND_PIXELS} pixels also go black, one a band
 * from the top, the bottom one with the last band. See kb/screen-fades.md, "The closing border".
 */
public final class ClosingBorder {
    public static final int BAND_PIXELS = 8;
    public static final int HUD_ROWS = HUD_TILES_Y * TILE_SPRITE_SIZE / BAND_PIXELS;
    static final int BANDS = 49;
    private static final int SIDES = 4;
    private static final int TOP = 0;
    private static final int BOTTOM = 1;
    private static final int RIGHT = 2;
    private static final int LEFT = 3;

    private int bandsPainted;

    public void advance() {
        if (bandsPainted < BANDS) {
            bandsPainted++;
        }
    }

    public boolean isClosed() {
        return bandsPainted == BANDS;
    }

    public int getTopPixels() {
        return pixelsOf(TOP);
    }

    public int getBottomPixels() {
        return pixelsOf(BOTTOM);
    }

    public int getRightPixels() {
        return pixelsOf(RIGHT);
    }

    public int getLeftPixels() {
        return pixelsOf(LEFT);
    }

    /** @param row a HUD row, 0 at its top */
    public boolean isHudRowBlack(final int row) {
        return bandsPainted > BANDS - HUD_ROWS + row;
    }

    private int pixelsOf(final int side) {
        return (bandsPainted - side + SIDES - 1) / SIDES * BAND_PIXELS;
    }
}
