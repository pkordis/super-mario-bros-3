package house.x1337.app.smb3.game.map.run;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;

import static house.x1337.app.smb3.enumeration.PlayerMode.FIRE;
import static house.x1337.app.smb3.enumeration.PlayerMode.NORMAL;
import static house.x1337.app.smb3.enumeration.PlayerMode.RACCOON;
import static house.x1337.app.smb3.enumeration.PlayerMode.TANOOKI;
import static house.x1337.app.smb3.game.map.run.WorldMapIntroCard.HEIGHT;
import static house.x1337.app.smb3.game.map.run.WorldMapIntroCard.WIDTH;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * The intro card writes the world, the player's name and lives in the outlined font, puts in the player's icon, and
 * leaves the wiped strips transparent.
 */
class WorldMapIntroCardTest {
    private final WorldMapIntroCard card = new WorldMapIntroCard();

    @Test
    @DisplayName("The world, the name and the lives are written in their cells, the tens of 4 lives blank")
    void theTextIsWritten() throws IOException {
        // Execute
        final int[] pixels = card.draw("MARIO", 1, 4, NORMAL, 0);

        // Verify
        assertThat(cell(pixels, 80, 16)).as("World").isEqualTo(glyph("1"));
        final String[] letters = {"m", "a", "r", "i", "o"};
        for (int index = 0; index < letters.length; index++) {
            assertThat(cell(pixels, 16 + 8 * index, 40)).as("Letter %d", index).isEqualTo(glyph(letters[index]));
        }
        assertThat(cell(pixels, 96, 40)).as("Tens of the lives").isEqualTo(glyph("space"));
        assertThat(cell(pixels, 104, 40)).as("Ones of the lives").isEqualTo(glyph("4"));
    }

    @Test
    @DisplayName("Lives of ten or more fill both cells, and the other player's name is written as well")
    void twoDigitLivesAndAnotherName() throws IOException {
        // Execute
        final int[] pixels = card.draw("LUIGI", 2, 12, NORMAL, 0);

        // Verify
        assertThat(cell(pixels, 16, 40)).isEqualTo(glyph("l"));
        assertThat(cell(pixels, 24, 40)).isEqualTo(glyph("u"));
        assertThat(cell(pixels, 96, 40)).isEqualTo(glyph("1"));
        assertThat(cell(pixels, 104, 40)).isEqualTo(glyph("2"));
    }

    @Test
    @DisplayName("Fire Mario shows the fire icon, Tanooki its own and every other suit Super Mario's")
    void theIconOfEachSuit() {
        // Execute & Verify
        assertThat(card.iconOf(FIRE)).isEqualTo("fire");
        assertThat(card.iconOf(TANOOKI)).isEqualTo("tanooki");
        assertThat(card.iconOf(NORMAL)).isEqualTo("normal");
        assertThat(card.iconOf(RACCOON)).isEqualTo("normal");
        assertThat(card.draw("MARIO", 1, 4, FIRE, 0)).isNotEqualTo(card.draw("MARIO", 1, 4, NORMAL, 0));
    }

    @Test
    @DisplayName("The icon follows the power-up")
    void theIconFollowsThePowerUp() {
        // Execute
        final int[] normal = card.draw("MARIO", 1, 4, NORMAL, 0);
        final int[] tanooki = card.draw("MARIO", 1, 4, TANOOKI, 0);

        // Verify
        assertThat(region(normal, 68, 32, 16)).isNotEqualTo(region(tanooki, 68, 32, 16));
    }

    @Test
    @DisplayName("Wiped strips, 16 pixels each from the left, are transparent; the rest of the card stays")
    void wipedStripsAreTransparent() {
        // Prepare
        final int[] whole = card.draw("MARIO", 1, 4, NORMAL, 0);

        // Execute
        final int[] wiped = card.draw("MARIO", 1, 4, NORMAL, 3);

        // Verify
        for (int y = 0; y < HEIGHT; y++) {
            for (int x = 0; x < WIDTH; x++) {
                final int index = y * WIDTH + x;
                assertThat(wiped[index]).as("(%d, %d)", x, y).isEqualTo(x < 48 ? 0 : whole[index]);
            }
        }
    }

    @Test
    @DisplayName("A character the font does not have is refused")
    void anUnknownCharacterIsRefused() {
        // Execute & Verify
        assertThatThrownBy(() -> card.draw("BOB", 1, 4, NORMAL, 0)).isInstanceOf(IllegalArgumentException.class);
    }

    private int[] cell(final int[] pixels, final int x, final int y) {
        return region(pixels, x, y, 8);
    }

    private int[] region(final int[] pixels, final int x, final int y, final int size) {
        final int[] region = new int[size * size];
        for (int row = 0; row < size; row++) {
            System.arraycopy(pixels, (y + row) * WIDTH + x, region, row * size, size);
        }
        return region;
    }

    private int[] glyph(final String name) throws IOException {
        try (InputStream input = getClass().getClassLoader().getResourceAsStream("font/outlined/" + name + ".png")) {
            assertThat(input).as("The glyph %s", name).isNotNull();
            final BufferedImage image = ImageIO.read(input);
            return image.getRGB(0, 0, 8, 8, null, 0, 8);
        }
    }
}
