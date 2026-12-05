package house.x1337.app.smb3.game.map;

import house.x1337.app.smb3.enumeration.WorldMapLevelFont;

import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;

import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static java.awt.Color.BLACK;
import static java.awt.Color.WHITE;
import static java.awt.image.BufferedImage.TYPE_INT_ARGB;

/**
 * Draws a Level number, {@value #LOWEST_NUMBER} to {@value #HIGHEST_NUMBER}, as a transparent tile-sized image to lay
 * over a numbered level tile: white digits with a one pixel black outline in the tile's lower right. Images are
 * cached per number. See kb/world-map-editor.md, "The level number".
 */
public class LevelNumberOverlay {
    public static final int LOWEST_NUMBER = 1;
    public static final int HIGHEST_NUMBER = 99;
    static final int ONES_LEFT = 9;
    static final int TENS_LEFT = 4;
    static final int TOP = 8;
    static final int DIGIT_COLOUR = WHITE.getRGB();
    static final int OUTLINE_COLOUR = BLACK.getRGB();

    private final Map<Integer, BufferedImage> images = new HashMap<>();

    public boolean isDrawable(final int number) {
        return number >= LOWEST_NUMBER && number <= HIGHEST_NUMBER;
    }

    public BufferedImage imageOf(final int number) {
        if (!isDrawable(number)) {
            throw new IllegalArgumentException("A level number is between 1 and 99: " + number);
        }
        return images.computeIfAbsent(number, this::draw);
    }

    private BufferedImage draw(final int number) {
        final boolean[][] lit = new boolean[TILE_SPRITE_SIZE][TILE_SPRITE_SIZE];
        if (number >= 10) {
            light(lit, WorldMapLevelFont.values()[number / 10], TENS_LEFT);
        }
        light(lit, WorldMapLevelFont.values()[number % 10], ONES_LEFT);
        final BufferedImage image = new BufferedImage(TILE_SPRITE_SIZE, TILE_SPRITE_SIZE, TYPE_INT_ARGB);
        for (int y = 0; y < TILE_SPRITE_SIZE; y++) {
            for (int x = 0; x < TILE_SPRITE_SIZE; x++) {
                if (lit[y][x]) {
                    image.setRGB(x, y, DIGIT_COLOUR);
                } else if (touchesLitPixel(lit, x, y)) {
                    image.setRGB(x, y, OUTLINE_COLOUR);
                }
            }
        }
        return image;
    }

    private void light(final boolean[][] lit, final WorldMapLevelFont digit, final int left) {
        for (int y = 0; y < WorldMapLevelFont.HEIGHT; y++) {
            for (int x = 0; x < WorldMapLevelFont.WIDTH; x++) {
                lit[TOP + y][left + x] = digit.isLit(x, y);
            }
        }
    }

    private boolean touchesLitPixel(final boolean[][] lit, final int x, final int y) {
        for (int dy = -1; dy <= 1; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                final int nx = x + dx;
                final int ny = y + dy;
                if (nx >= 0 && ny >= 0 && nx < TILE_SPRITE_SIZE && ny < TILE_SPRITE_SIZE && lit[ny][nx]) {
                    return true;
                }
            }
        }
        return false;
    }
}
