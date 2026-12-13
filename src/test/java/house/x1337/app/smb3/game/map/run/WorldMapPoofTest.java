package house.x1337.app.smb3.game.map.run;

import house.x1337.app.smb3.enumeration.SoundEffect;
import house.x1337.app.smb3.game.map.Level;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static house.x1337.app.smb3.enumeration.PlayerIdentityType.LUIGI;
import static house.x1337.app.smb3.enumeration.PlayerIdentityType.MARIO;
import static house.x1337.app.smb3.enumeration.SoundEffect.BREAKING_BLOCK;
import static house.x1337.app.smb3.enumeration.SoundEffect.TANOOKI;
import static house.x1337.app.smb3.game.map.run.ClearedPanelColour.GREEN;
import static house.x1337.app.smb3.game.map.run.ClearedPanelColour.ORANGE;
import static house.x1337.app.smb3.game.map.run.ClearedPanelColour.RED;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * A cleared tile's puff of smoke: six steps of four ticks over five pictures, the first one twice, then the tile's
 * picture. A poof sounds on its first tick; a fortress's puff is silent and crumbles on the tick it ends.
 */
class WorldMapPoofTest {
    @Test
    @DisplayName("The puff shows frames 0, 0, 1, 2, 3, 4 for four ticks each, then the poof is over on tick 25")
    void thePuffShrinksInTwentyFourTicks() {
        // Prepare
        final WorldMapPoof poof = poof(false);
        final List<Integer> frames = new ArrayList<>();
        final boolean underwayBefore = poof.isUnderway();
        final boolean frameBefore = poof.getFrame().isPresent();

        // Execute
        for (int tick = 0; tick < 24; tick++) {
            poof.tick();
            frames.add(poof.getFrame().orElse(-1));
        }
        final boolean underwayAfter24 = poof.isUnderway();
        poof.tick();

        // Verify
        assertThat(underwayBefore).isTrue();
        assertThat(frameBefore).as("Nothing shows before the first tick").isFalse();
        assertThat(frames).containsExactly(
            0, 0, 0, 0, 0, 0, 0, 0, 1, 1, 1, 1, 2, 2, 2, 2, 3, 3, 3, 3, 4, 4, 4, 4
        );
        assertThat(underwayAfter24).isTrue();
        assertThat(poof.isOver()).isTrue();
        assertThat(poof.getFrame()).isEmpty();
        assertThat(poof.coversTheBadge()).as("The badge shows through the puff").isFalse();
    }

    @Test
    @DisplayName("A poof sounds on its first tick only")
    void aPoofSoundsOnItsFirstTick() {
        // Execute
        final Map<Integer, SoundEffect> sounds = soundsOf(poof(false));

        // Verify
        assertThat(sounds).containsExactly(Map.entry(1, TANOOKI));
    }

    @Test
    @DisplayName("A crumbling puff is silent until the crumble, on the tick it ends")
    void aCrumblingPuffSoundsAsItEnds() {
        // Execute
        final Map<Integer, SoundEffect> sounds = soundsOf(poof(true));

        // Verify
        assertThat(sounds).containsExactly(Map.entry(25, BREAKING_BLOCK));
    }

    @Test
    @DisplayName("The pictures are the clearer's initial or rubble, in the tile's colour")
    void thePicturesAreInTheTilesColour() {
        // Execute & Verify
        assertThat(new ClearedPanel(MARIO, ORANGE, false).path()).isEqualTo("sprites/map/level/cleared/orange/m.png");
        assertThat(new ClearedPanel(LUIGI, GREEN, false).path()).isEqualTo("sprites/map/level/cleared/green/l.png");
        assertThat(new ClearedPanel(null, RED, true).path()).isEqualTo("sprites/map/level/cleared/red/rubble.png");
    }

    private Map<Integer, SoundEffect> soundsOf(final WorldMapPoof poof) {
        final Map<Integer, SoundEffect> sounds = new HashMap<>();
        for (int tick = 1; tick <= 30; tick++) {
            final int current = tick;
            poof.tick().ifPresent(sound -> sounds.put(current, sound));
        }
        return sounds;
    }

    private WorldMapPoof poof(final boolean crumbling) {
        return new WorldMapPoof(Level.builder().build(), new ClearedPanel(MARIO, ORANGE, crumbling), crumbling);
    }
}
