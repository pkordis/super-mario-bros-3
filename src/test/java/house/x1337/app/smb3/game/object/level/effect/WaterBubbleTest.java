package house.x1337.app.smb3.game.object.level.effect;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static house.x1337.app.smb3.GameConstants.Z_DEPTH_WATER_BUBBLE;
import static house.x1337.app.smb3.GameConstants.Z_OFFSET_CARRIED_IN_FRONT_OF_PLAYER;
import static house.x1337.app.smb3.enumeration.PlayerVisibility.FOREGROUND;
import static org.assertj.core.api.Assertions.assertThat;

/** A bubble rising through water. */
class WaterBubbleTest {
    @Test
    @DisplayName("A bubble is drawn over the player and over what they hold out in front")
    void aBubbleIsDrawnOverThePlayer() {
        // Execute & Verify
        assertThat(Z_DEPTH_WATER_BUBBLE).isGreaterThan(FOREGROUND.getPlayerZ() + Z_OFFSET_CARRIED_IN_FRONT_OF_PLAYER);
    }

    @Test
    @DisplayName("A bubble rises a pixel a tick for 48 counts in 64 and waits for the other 16")
    void rising() {
        // Prepare
        final WaterBubble bubble = new WaterBubble(10, 200, 128);

        // Execute
        for (int tick = 0; tick < 64; tick++) {
            bubble.rise();
        }

        // Verify
        assertThat(bubble.getY()).isEqualTo(200 - 48);
    }

    @Test
    @DisplayName("An object's bubble waits 15 ticks before it starts to rise")
    void theObjectBubbleWaits() {
        // Prepare
        final WaterBubble bubble = new WaterBubble(10, 200, 128);

        // Execute
        for (int tick = 0; tick < 15; tick++) {
            bubble.rise();
        }
        final int waited = bubble.getY();
        bubble.rise();

        // Verify
        assertThat(waited).isEqualTo(200);
        assertThat(bubble.getY()).isEqualTo(199);
    }

    @Test
    @DisplayName("It wobbles 0, 1, 0, -1 px, four ticks each, and is probed 10 px below")
    void wobbleAndProbe() {
        // Prepare
        final WaterBubble bubble = new WaterBubble(10, 200, 144);
        final List<Integer> wobbles = new ArrayList<>();

        // Execute
        for (int ticks = 0; ticks < 16; ticks += 4) {
            wobbles.add(bubble.wobble(ticks));
        }

        // Verify
        assertThat(wobbles).containsExactly(0, 1, 0, -1);
        assertThat(bubble.popProbeY()).isEqualTo(210);
    }
}
