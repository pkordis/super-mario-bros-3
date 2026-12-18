package house.x1337.app.smb3.game.player.map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class WorldMapPowerUpPoofTest {
    @Test
    @DisplayName("The puff shows frame 1 for 5 ticks, frames 2 to 4 for 4 ticks each and frame 5 for 3, then is over")
    void thePuffLastsTwentyTicks() {
        // Prepare
        final WorldMapPowerUpPoof poof = new WorldMapPowerUpPoof();
        final List<Integer> frames = new ArrayList<>();

        // Execute
        while (!poof.isOver()) {
            frames.add(poof.getFrame());
            poof.tick();
        }

        // Verify
        assertThat(frames).containsExactly(0, 0, 0, 0, 0, 1, 1, 1, 1, 2, 2, 2, 2, 3, 3, 3, 3, 4, 4, 4);
        assertThat(poof.getTicks()).isEqualTo(20);
    }
}
