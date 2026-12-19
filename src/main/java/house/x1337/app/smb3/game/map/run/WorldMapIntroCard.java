package house.x1337.app.smb3.game.map.run;

import house.x1337.app.smb3.enumeration.PlayerMode;
import org.springframework.core.io.DefaultResourceLoader;
import org.springframework.core.io.Resource;

import javax.imageio.ImageIO;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import static house.x1337.app.smb3.enumeration.PlayerMode.FIRE;
import static house.x1337.app.smb3.enumeration.PlayerMode.TANOOKI;
import static java.lang.Math.clamp;

/**
 * The world intro's card as ARGB pixels: the card's picture with the world number, the player's name, their map icon
 * and their lives written in, and the strips already wiped away left transparent. The text uses the outlined font,
 * whose characters are the two players' names and the digits.
 */
public final class WorldMapIntroCard {
    public static final int HEIGHT = 64;
    public static final int SCREEN_X = 64;
    public static final int SCREEN_Y = 64;
    public static final int WIDTH = 128;
    private static final String BLANK = "space";
    private static final String CARD_PATH = "classpath:/sprites/map/intro/card.png";
    private static final String FONT_PATH = "classpath:/font/outlined/%s.png";
    private static final String ICON_PATH = "classpath:/sprites/player/mario/map/icon/%s.png";
    private static final int ICON_PIXELS = 16;
    private static final int ICON_X = 68;
    private static final int ICON_Y = 32;
    private static final int LIVES_X = 96;
    private static final int NAME_X = 16;
    private static final int STRIP_PIXELS = WIDTH / WorldMapIntro.CARD_STRIPS;
    private static final int TEXT_Y = 40;
    private static final int WORLD_X = 80;
    private static final int WORLD_Y = 16;
    static final int CELL = 8;
    static final int MOST_LIVES = 99;
    static final int NAME_CELLS = 8;

    private final Map<String, int[]> images = new HashMap<>();

    public int[] draw(
        final String name,
        final int world,
        final int lives,
        final PlayerMode mode,
        final int stripsWiped
    ) {
        final int[] pixels = image(CARD_PATH, WIDTH, HEIGHT).clone();
        write(pixels, Integer.toString(world % 10), WORLD_X, WORLD_Y);
        final String shownName = name.length() > NAME_CELLS ? name.substring(0, NAME_CELLS) : name;
        write(pixels, shownName, NAME_X, TEXT_Y);
        final int shownLives = clamp(lives, 0, MOST_LIVES);
        write(pixels, shownLives < 10 ? " " + shownLives : Integer.toString(shownLives), LIVES_X, TEXT_Y);
        final String icon = ICON_PATH.formatted(iconOf(mode));
        blit(pixels, image(icon, ICON_PIXELS, ICON_PIXELS), ICON_PIXELS, ICON_X, ICON_Y);
        for (int x = 0; x < stripsWiped * STRIP_PIXELS && x < WIDTH; x++) {
            for (int y = 0; y < HEIGHT; y++) {
                pixels[y * WIDTH + x] = 0;
            }
        }
        return pixels;
    }

    /** The Tanooki and Fire suits have icons of their own; every other suit shows Super Mario's. */
    String iconOf(final PlayerMode mode) {
        if (mode == TANOOKI) {
            return "tanooki";
        }
        return mode == FIRE ? "fire" : "normal";
    }

    private void write(
        final int[] pixels,
        final String text,
        final int x,
        final int y
    ) {
        for (int index = 0; index < text.length(); index++) {
            blit(pixels, glyph(text.charAt(index)), CELL, x + index * CELL, y);
        }
    }

    private int[] glyph(final char character) {
        final String name = character == ' ' ? BLANK : String.valueOf(character).toLowerCase(Locale.ROOT);
        return image(FONT_PATH.formatted(name), CELL, CELL);
    }

    private void blit(
        final int[] pixels,
        final int[] source,
        final int size,
        final int x,
        final int y
    ) {
        for (int row = 0; row < size; row++) {
            for (int column = 0; column < size; column++) {
                final int argb = source[row * size + column];
                if (argb >>> 24 > 0) {
                    pixels[(y + row) * WIDTH + x + column] = argb;
                }
            }
        }
    }

    private int[] image(
        final String path,
        final int width,
        final int height
    ) {
        return images.computeIfAbsent(path, missing -> read(path, width, height));
    }

    private int[] read(
        final String path,
        final int width,
        final int height
    ) {
        final Resource resource = new DefaultResourceLoader().getResource(path);
        if (!resource.exists()) {
            throw new IllegalArgumentException("No picture at " + path);
        }
        try (final InputStream input = resource.getInputStream()) {
            final BufferedImage image = ImageIO.read(input);
            final int[] argb = new int[width * height];
            image.getRGB(0, 0, width, height, argb, 0, width);
            return argb;
        } catch (final IOException e) {
            throw new UncheckedIOException("Cannot read " + path, e);
        }
    }
}
