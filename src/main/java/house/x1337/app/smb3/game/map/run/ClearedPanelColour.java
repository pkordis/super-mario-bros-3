package house.x1337.app.smb3.game.map.run;

import lombok.Getter;

import java.awt.Color;

/**
 * The colors a cleared Level tile's picture comes in: the numbered panel's own, and the orange, green and red the
 * other map tiles are drawn in. Each of the three has two colors of its own; a tile takes the color whose own colors
 * cover most of its pixels, a pixel counting when it is within {@value #TOLERANCE} of one of them in RGB.
 */
@Getter
public enum ClearedPanelColour {
    GREEN("green/", new Color(100, 176, 255), new Color(92, 228, 48)),
    ORANGE("orange/", new Color(254, 204, 197), new Color(234, 158, 34)),
    PANEL(""),
    RED("red/", new Color(255, 255, 255), new Color(181, 49, 32));

    static final int TOLERANCE = 40;

    private final String folder;
    private final Color[] ownColours;

    ClearedPanelColour(final String folder, final Color... ownColours) {
        this.folder = folder;
        this.ownColours = ownColours;
    }

    /** @return how many opaque pixels of {@code argbData} are this colour's own */
    public int pixelsIn(final int[] argbData) {
        int pixels = 0;
        for (final int argb : argbData) {
            if (new Color(argb, true).getAlpha() != 0 && isOwnColour(new Color(argb))) {
                pixels++;
            }
        }
        return pixels;
    }

    private boolean isOwnColour(final Color colour) {
        for (final Color own : ownColours) {
            final int red = colour.getRed() - own.getRed();
            final int green = colour.getGreen() - own.getGreen();
            final int blue = colour.getBlue() - own.getBlue();
            if (red * red + green * green + blue * blue <= TOLERANCE * TOLERANCE) {
                return true;
            }
        }
        return false;
    }
}
