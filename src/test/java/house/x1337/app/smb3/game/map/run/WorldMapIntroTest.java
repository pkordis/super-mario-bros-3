package house.x1337.app.smb3.game.map.run;

import house.x1337.app.smb3.enumeration.SoundEffect;
import house.x1337.app.smb3.model.game.Coordinates;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static house.x1337.app.smb3.enumeration.SoundEffect.WORLD_START;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * The world intro tick by tick: 128 ticks of card, the card wiped a strip a tick as the stars come out, and the
 * stars landing on the player on tick 175.
 */
class WorldMapIntroTest {
    private static final Coordinates PLAYER = of(32, 64);

    @Test
    @DisplayName("The card shows whole for 128 ticks, with no star and no sound")
    void theCardShowsFor128Ticks() {
        // Prepare
        final WorldMapIntro intro = new WorldMapIntro();
        final List<Optional<SoundEffect>> sounds = new ArrayList<>();

        // Execute
        for (int tick = 0; tick < 128; tick++) {
            sounds.add(intro.tick(PLAYER));
        }

        // Verify
        assertThat(sounds).containsOnly(Optional.empty());
        assertThat(intro.isCardShown()).isTrue();
        assertThat(intro.getCardStripsWiped()).isZero();
        assertThat(intro.getStars()).isEmpty();
        assertThat(intro.isUnderway()).isTrue();
    }

    @Test
    @DisplayName("On tick 129 the stars sound and the first strip goes; the card is gone after tick 136")
    void theCardIsWipedAStripATick() {
        // Prepare
        final WorldMapIntro intro = ticked(128);

        // Execute
        final Optional<SoundEffect> sound = intro.tick(PLAYER);
        final int stripsAfterTheFirst = intro.getCardStripsWiped();
        tick(intro, 7);

        // Verify
        assertThat(sound).contains(WORLD_START);
        assertThat(stripsAfterTheFirst).isEqualTo(1);
        assertThat(intro.getCardStripsWiped()).isEqualTo(8);
        assertThat(intro.isCardShown()).isFalse();
    }

    @Test
    @DisplayName("On their first tick out the stars sit 4 pixels around (136, 92)")
    void theStarsComeOutOfTheMiddle() {
        // Prepare
        final WorldMapIntro intro = ticked(129);

        // Execute
        intro.tick(PLAYER);

        // Verify
        assertThat(intro.getStars()).hasSize(8).contains(of(136, 88), of(140, 92), of(136, 96), of(132, 92));
    }

    @Test
    @DisplayName("The stars widen to 92 pixels, then shrink back while sliding onto the player")
    void theStarsWidenThenLand() {
        // Prepare
        final WorldMapStars stars = new WorldMapStars(PLAYER);

        // Execute
        for (int tick = 0; tick < 23; tick++) {
            stars.advance();
        }
        final Coordinates centreAtTheWidest = stars.getCentre();
        final List<Coordinates> widest = stars.positions();
        for (int tick = 0; tick < 23; tick++) {
            stars.advance();
        }

        // Verify
        assertThat(centreAtTheWidest).isEqualTo(of(136, 92));
        assertThat(widest).allSatisfy(star -> assertThat(Math.hypot(star.x() - 136, star.y() - 92))
            .isBetween(88.0, 93.0));
        assertThat(stars.isFinished()).isTrue();
        assertThat(stars.getCentre()).as("The centre ends on the player").isEqualTo(PLAYER);
    }

    @Test
    @DisplayName("The stars' picture changes every 8 ticks")
    void theStarsTwinkle() {
        // Prepare
        final WorldMapStars stars = new WorldMapStars(PLAYER);
        final List<Integer> frames = new ArrayList<>();

        // Execute
        for (int tick = 0; tick < 17; tick++) {
            stars.advance();
            frames.add(stars.getFrame());
        }

        // Verify
        assertThat(frames).containsExactly(0, 0, 0, 0, 0, 0, 0, 1, 1, 1, 1, 1, 1, 1, 1, 0, 0);
    }

    @Test
    @DisplayName("The intro is over on tick 175, the stars gone; skipping ends it at once")
    void theIntroEndsOnTick175() {
        // Prepare
        final WorldMapIntro intro = ticked(174);
        final WorldMapIntro skipped = new WorldMapIntro();

        // Execute
        final boolean underwayBefore = intro.isUnderway();
        intro.tick(PLAYER);
        skipped.skip();

        // Verify
        assertThat(underwayBefore).isTrue();
        assertThat(intro.isUnderway()).isFalse();
        assertThat(intro.getStars()).isEmpty();
        assertThat(skipped.isUnderway()).isFalse();
        assertThat(skipped.isCardShown()).isFalse();
    }

    private WorldMapIntro ticked(final int ticks) {
        final WorldMapIntro intro = new WorldMapIntro();
        tick(intro, ticks);
        return intro;
    }

    private void tick(final WorldMapIntro intro, final int ticks) {
        for (int tick = 0; tick < ticks; tick++) {
            intro.tick(PLAYER);
        }
    }
}
