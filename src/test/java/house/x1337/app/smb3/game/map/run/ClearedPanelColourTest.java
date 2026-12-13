package house.x1337.app.smb3.game.map.run;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.Color;

import static house.x1337.app.smb3.game.map.run.ClearedPanelColour.GREEN;
import static house.x1337.app.smb3.game.map.run.ClearedPanelColour.ORANGE;
import static house.x1337.app.smb3.game.map.run.ClearedPanelColour.PANEL;
import static house.x1337.app.smb3.game.map.run.ClearedPanelColour.RED;
import static org.assertj.core.api.Assertions.assertThat;

/** Each tile colour counts the opaque pixels close to its own two colours. */
class ClearedPanelColourTest {
    private static final int BLACK = Color.BLACK.getRGB();
    private static final int TRANSPARENT = 0;
    private static final int CAPTURED_ORANGE = new Color(247, 164, 20).getRGB();
    private static final int CAPTURED_PEACH = new Color(255, 220, 211).getRGB();
    private static final int CAPTURED_RED = new Color(183, 41, 19).getRGB();
    private static final int WHITE = Color.WHITE.getRGB();

    @Test
    @DisplayName("An orange Toad House's pixels are orange's, not green's or red's")
    void anOrangeToadHouseIsOrange() {
        // Prepare
        final int[] pixels = {BLACK, CAPTURED_ORANGE, CAPTURED_ORANGE, CAPTURED_PEACH, TRANSPARENT};

        // Execute & Verify
        assertThat(ORANGE.pixelsIn(pixels)).isEqualTo(3);
        assertThat(GREEN.pixelsIn(pixels)).isZero();
        assertThat(RED.pixelsIn(pixels)).isZero();
    }

    @Test
    @DisplayName("A white and red fortress is red's, and black or transparent pixels count for no colour")
    void aWhiteAndRedFortressIsRed() {
        // Prepare
        final int[] pixels = {WHITE, WHITE, CAPTURED_RED, BLACK, TRANSPARENT, new Color(255, 255, 255, 0).getRGB()};

        // Execute & Verify
        assertThat(RED.pixelsIn(pixels)).isEqualTo(3);
        assertThat(ORANGE.pixelsIn(pixels)).isZero();
        assertThat(PANEL.pixelsIn(pixels)).as("The panel colour has no colours of its own").isZero();
    }
}
