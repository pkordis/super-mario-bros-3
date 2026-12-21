package house.x1337.app.smb3.game.map.run;

import house.x1337.app.smb3.enumeration.SoundEffect;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static house.x1337.app.smb3.enumeration.SoundEffect.TANOOKI;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * A lock opening: 32 ticks of the screen flashing between colour and grey in steps of 4, the first tick in colour,
 * then the lock gone and the puff, with the poof sound, frame 0 for 8 ticks and frames 1 to 4 for 4 each.
 */
class WorldMapLockBustTest {
    @Test
    @DisplayName("The flash starts in colour for a tick, then turns grey and back every 4 ticks for 32 ticks")
    void theFlash() {
        // Prepare
        final WorldMapLockBust lockBust = new WorldMapLockBust(of(3, 3));
        final List<Integer> greyTicks = new ArrayList<>();

        // Execute
        for (int tick = 1; tick <= 40; tick++) {
            lockBust.tick();
            if (lockBust.isGrey()) {
                greyTicks.add(tick);
            }
        }

        // Verify
        assertThat(greyTicks).containsExactly(2, 3, 4, 5, 10, 11, 12, 13, 18, 19, 20, 21, 26, 27, 28, 29);
    }

    @Test
    @DisplayName("The lock shows through the flash, then the puff takes its place with the poof sound")
    void thePuffAfterTheFlash() {
        // Prepare
        final WorldMapLockBust lockBust = new WorldMapLockBust(of(3, 3));
        final Map<Integer, SoundEffect> sounds = new HashMap<>();
        final List<Integer> frames = new ArrayList<>();
        int lastTickWithTheLock = 0;

        // Execute
        for (int tick = 1; !lockBust.isOver(); tick++) {
            final int current = tick;
            lockBust.tick().ifPresent(sound -> sounds.put(current, sound));
            lockBust.getPuffFrame().ifPresent(frames::add);
            if (lockBust.showsTheLock()) {
                lastTickWithTheLock = tick;
            }
        }

        // Verify
        assertThat(lastTickWithTheLock).isEqualTo(32);
        assertThat(sounds).containsExactly(Map.entry(33, TANOOKI));
        assertThat(frames).as("Ticks 33 to 56").hasSize(24).startsWith(0, 0, 0, 0, 0, 0, 0, 0, 1).endsWith(4);
        assertThat(lockBust.getTicks()).as("Over on tick 57").isEqualTo(57);
    }
}
