package house.x1337.app.smb3.game.map;

import house.x1337.app.smb3.enumeration.WorldMapLevelFont;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * A Level number is drawn in the tile's lower right in white, with a one pixel black outline, from the world map
 * level font; one digit sits where the single digit panels have it, two sit side by side.
 */
class LevelNumberOverlayTest {
    private static final int WHITE = Color.WHITE.getRGB();
    private static final int BLACK = Color.BLACK.getRGB();
    private static final int CLEAR = 0;

    private final LevelNumberOverlay overlay = new LevelNumberOverlay();

    @Test
    @DisplayName("The font holds the digits as on the level panels")
    void theFontHoldsTheDigits() {
        // Execute & Verify
        assertThat(WorldMapLevelFont.ONE.getRows()).containsExactly("..#.", ".##.", "..#.", "..#.", "..#.", "..#.");
        assertThat(WorldMapLevelFont.SEVEN.getRows())
            .containsExactly("####", "...#", "..#.", "..#.", ".#..", ".#..");
        assertThat(WorldMapLevelFont.values()).allSatisfy(digit -> {
            assertThat(digit.getRows()).hasSize(WorldMapLevelFont.HEIGHT);
            assertThat(digit.getRows()).allSatisfy(row -> assertThat(row).matches("[#.]{4}"));
        });
    }

    @Test
    @DisplayName("One digit is drawn at x 9 to 12, y 8 to 13, outlined in black, the rest left clear")
    void oneDigitSitsInTheLowerRight() {
        // Execute
        final BufferedImage image = overlay.imageOf(8);

        // Verify
        assertThat(rows(image, 7, 14, 9, 13)).containsExactly(
            ".....",
            "####.",
            "#..#.",
            "####.",
            "#..#.",
            "#..#.",
            "####.",
            "....."
        );
        assertThat(image.getRGB(9, 8)).isEqualTo(WHITE);
        assertThat(image.getRGB(8, 8)).as("Outline left of the digit").isEqualTo(BLACK);
        assertThat(image.getRGB(13, 14)).as("Outline below and right").isEqualTo(BLACK);
        assertThat(image.getRGB(10, 9)).as("Inside the eight").isEqualTo(BLACK);
        assertThat(image.getRGB(0, 0)).isEqualTo(CLEAR);
        assertThat(image.getRGB(15, 15)).isEqualTo(CLEAR);
        assertThat(image.getRGB(6, 10)).as("No tens digit").isEqualTo(CLEAR);
    }

    @Test
    @DisplayName("Two digits are drawn at x 4 to 7 and 9 to 12, a pixel apart")
    void twoDigitsSitSideBySide() {
        // Execute
        final BufferedImage image = overlay.imageOf(10);

        // Verify
        assertThat(rows(image, 8, 13, 4, 12)).containsExactly(
            "..#..####",
            ".##..#..#",
            "..#..#..#",
            "..#..#..#",
            "..#..#..#",
            "..#..####"
        );
        assertThat(image.getRGB(8, 10)).as("The gap holds the outline").isEqualTo(BLACK);
    }

    @Test
    @DisplayName("Only 1 to 99 can be drawn, and each number is drawn once")
    void onlyOneToNinetyNine() {
        // Execute & Verify
        assertThat(overlay.isDrawable(0)).isFalse();
        assertThat(overlay.isDrawable(1)).isTrue();
        assertThat(overlay.isDrawable(99)).isTrue();
        assertThat(overlay.isDrawable(100)).isFalse();
        assertThatThrownBy(() -> overlay.imageOf(0)).isInstanceOf(IllegalArgumentException.class);
        assertThat(overlay.imageOf(42)).isSameAs(overlay.imageOf(42));
    }

    /** The white pixels of a box as {@code #}, anything else as {@code .}. */
    private List<String> rows(
        final BufferedImage image,
        final int top,
        final int bottom,
        final int left,
        final int right
    ) {
        final List<String> rows = new ArrayList<>();
        for (int y = top; y <= bottom; y++) {
            final StringBuilder row = new StringBuilder();
            for (int x = left; x <= right; x++) {
                row.append(image.getRGB(x, y) == WHITE ? '#' : '.');
            }
            rows.add(row.toString());
        }
        return rows;
    }
}
