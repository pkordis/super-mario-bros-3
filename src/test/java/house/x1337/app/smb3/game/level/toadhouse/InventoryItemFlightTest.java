package house.x1337.app.smb3.game.level.toadhouse;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class InventoryItemFlightTest {
    @Test
    @DisplayName("From 144 down to 208 the item rises 3 px a frame at first, turns and lands after 65 frames")
    void theItemLandsOnItsSlot() {
        // Prepare
        final InventoryItemFlight flight = new InventoryItemFlight(72, 144, 136, 208);
        double highest = 144;
        int frames = 0;

        // Execute
        flight.step();
        final double firstY = flight.getY();
        frames++;
        while (!flight.step()) {
            highest = Math.min(highest, flight.getY());
            frames++;
        }
        frames++;

        // Verify
        assertThat(firstY).isCloseTo(141, within(1e-9));
        assertThat(highest).as("37.5 px up at the top of the arc").isCloseTo(106.5, within(1e-9));
        assertThat(frames).isEqualTo(65);
        assertThat(flight.getX()).isCloseTo(136, within(1e-9));
        assertThat(flight.getY()).isCloseTo(208, within(1e-9));
        assertThat(flight.isLanded()).isTrue();
    }

    @Test
    @DisplayName("The item moves sideways at one speed, one pixel a frame over 65 frames")
    void theItemMovesSidewaysAtOneSpeed() {
        // Prepare
        final InventoryItemFlight flight = new InventoryItemFlight(0, 144, 65, 208);

        // Execute
        for (int frame = 0; frame < 32; frame++) {
            flight.step();
        }

        // Verify
        assertThat(flight.getX()).isCloseTo(32, within(1e-9));
    }
}
