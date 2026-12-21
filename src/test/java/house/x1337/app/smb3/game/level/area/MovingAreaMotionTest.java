package house.x1337.app.smb3.game.level.area;

import house.x1337.app.smb3.model.game.MovingArea;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static house.x1337.app.smb3.game.level.area.MovingAreaMotion.Limit.HIGHEST;
import static house.x1337.app.smb3.game.level.area.MovingAreaMotion.Limit.LOWEST;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;

/** The moving area's travel with the preset movement: 115 px down, faster by a sixteenth every 8 frames, up to half. */
class MovingAreaMotionTest {
    private final MovingArea preset = MovingArea.builder().upperLeft(of(0, 0)).lowerRight(of(3, 1)).build();

    @Test
    @DisplayName("It starts at rest and gains a sixteenth of a pixel a frame every 8 frames, up to half a pixel")
    void itSpeedsUpToItsTopSpeed() {
        // Prepare
        final MovingAreaMotion motion = new MovingAreaMotion(preset);

        // Execute
        final List<Integer> offsets = new ArrayList<>();
        for (int tick = 0; tick < 200; tick++) {
            motion.tick();
            offsets.add(motion.offsetPixels());
        }

        // Verify
        assertThat(offsets.subList(0, 8)).as("At rest until the first speed-up").containsOnly(0);
        assertThat(offsets.get(199) - offsets.get(189))
            .as("Half a pixel a frame once at top speed")
            .isEqualTo(5);
    }

    @Test
    @DisplayName("It stops 115 px down, shakes a pixel up and back for the pause, then comes back to the top")
    void itStopsShakesAndComesBack() {
        // Prepare
        final MovingAreaMotion motion = new MovingAreaMotion(preset);

        // Execute
        int tick = 0;
        while (motion.getLimitReached() != LOWEST) {
            motion.tick();
            tick++;
        }
        final int lowest = motion.offsetPixels();
        final List<Integer> pause = new ArrayList<>();
        for (int frame = 0; frame < 32; frame++) {
            motion.tick();
            pause.add(motion.offsetPixels());
        }
        int ticksUp = 0;
        while (motion.getLimitReached() != HIGHEST) {
            motion.tick();
            ticksUp++;
        }

        // Verify
        assertThat(lowest).isEqualTo(115);
        assertThat(pause).containsOnly(114, 115);
        assertThat(pause.get(31)).as("Back in place when the pause ends").isEqualTo(115);
        assertThat(motion.offsetPixels()).isZero();
        assertThat(ticksUp).as("The way up mirrors the way down").isEqualTo(tick);
    }

    @Test
    @DisplayName("Without the shake it stays still for the whole pause")
    void withoutTheShakeThePauseIsStill() {
        // Prepare
        final MovingAreaMotion motion = new MovingAreaMotion(preset.toBuilder().shake(false).build());
        while (motion.getLimitReached() != LOWEST) {
            motion.tick();
        }

        // Execute
        final List<Integer> pause = new ArrayList<>();
        for (int frame = 0; frame < 32; frame++) {
            motion.tick();
            pause.add(motion.offsetPixels());
        }

        // Verify
        assertThat(pause).containsOnly(115);
    }
}
