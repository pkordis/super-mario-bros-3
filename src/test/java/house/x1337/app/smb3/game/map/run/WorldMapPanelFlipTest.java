package house.x1337.app.smb3.game.map.run;

import house.x1337.app.smb3.enumeration.SoundEffect;
import house.x1337.app.smb3.game.map.Level;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

import static house.x1337.app.smb3.enumeration.PlayerIdentityType.LUIGI;
import static house.x1337.app.smb3.enumeration.PlayerIdentityType.MARIO;
import static house.x1337.app.smb3.enumeration.SoundEffect.INVENTORY_FLIP;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * A cleared panel flips over: wide, edge-on, wide, four ticks each, with the flip's sound on the first, and then shows
 * its clearer's initial.
 */
class WorldMapPanelFlipTest {
    @Test
    @DisplayName("Nothing shows before the first tick")
    void nothingBeforeTheFirstTick() {
        // Prepare
        final WorldMapPanelFlip flip = new WorldMapPanelFlip(Level.builder().build(), new ClearedPanel(MARIO));

        // Execute & Verify
        assertThat(flip.getFrame()).isEmpty();
        assertThat(flip.isUnderway()).isTrue();
    }

    @Test
    @DisplayName("The card shows wide, edge-on, then wide, four ticks each, then the flip is over")
    void theCardFlipsInTwelveTicks() {
        // Prepare
        final WorldMapPanelFlip flip = new WorldMapPanelFlip(Level.builder().build(), new ClearedPanel(MARIO));
        final List<Optional<SoundEffect>> sounds = new ArrayList<>();
        final List<Integer> frames = new ArrayList<>();

        // Execute
        for (int tick = 0; tick < 12; tick++) {
            sounds.add(flip.tick());
            frames.add(flip.getFrame().orElse(-1));
        }
        final boolean underwayAfterTwelve = flip.isUnderway();
        flip.tick();

        // Verify
        assertThat(sounds.getFirst()).contains(INVENTORY_FLIP);
        assertThat(sounds.subList(1, 12)).containsOnly(Optional.empty());
        assertThat(frames).containsExactly(0, 0, 0, 0, 1, 1, 1, 1, 0, 0, 0, 0);
        assertThat(underwayAfterTwelve).isTrue();
        assertThat(flip.isOver()).isTrue();
        assertThat(flip.getFrame()).isEqualTo(OptionalInt.empty());
    }

    @Test
    @DisplayName("The cleared panel is the initial of its clearer")
    void thePanelIsTheClearersInitial() {
        // Execute & Verify
        assertThat(new ClearedPanel(MARIO).path()).isEqualTo("sprites/map/level/cleared/m.png");
        assertThat(new ClearedPanel(LUIGI).path()).isEqualTo("sprites/map/level/cleared/l.png");
    }
}
