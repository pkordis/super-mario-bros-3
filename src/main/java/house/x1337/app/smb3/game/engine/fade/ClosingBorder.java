package house.x1337.app.smb3.game.engine.fade;

/**
 * The black border that closes in over the game area when a Level is entered from the world map: each tick paints one
 * more band of {@value #BAND_PIXELS} pixels on one side, top, bottom, right and left in turn, {@value #BANDS} bands in
 * all. See kb/screen-fades.md, "The closing border".
 */
public final class ClosingBorder {
    public static final int BAND_PIXELS = 8;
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

    private int pixelsOf(final int side) {
        return (bandsPainted - side + SIDES - 1) / SIDES * BAND_PIXELS;
    }
}
