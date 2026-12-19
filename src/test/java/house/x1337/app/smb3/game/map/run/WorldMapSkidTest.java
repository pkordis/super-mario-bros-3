package house.x1337.app.smb3.game.map.run;

import house.x1337.app.smb3.model.game.Coordinates;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;

/** The skid back: a straight line to the target over 32 ticks whatever the distance, both axes at once. */
class WorldMapSkidTest {

    @Test
    @DisplayName("Both axes move at once, in whole pixels, and the skid lands on the target on its 32nd tick")
    void aStraightLineIn32Ticks() {
        // Prepare
        final Coordinates player = of(96, 32);
        final WorldMapSkid skid = new WorldMapSkid(player, of(32, 80));

        // Execute
        tick(skid, 1);
        final Coordinates afterOneTick = of(player.x(), player.y());
        tick(skid, 15);
        final Coordinates halfway = of(player.x(), player.y());
        tick(skid, 15);
        final boolean overBeforeTheLastTick = skid.isOver();
        tick(skid, 1);

        // Verify
        assertThat(afterOneTick).as("-64 / 32 and 48 / 32 rounded towards the start").isEqualTo(of(94, 33));
        assertThat(halfway).isEqualTo(of(64, 56));
        assertThat(overBeforeTheLastTick).isFalse();
        assertThat(player).isEqualTo(of(32, 80));
        assertThat(skid.isOver()).isTrue();
    }

    @Test
    @DisplayName("A long skid takes as long as a short one")
    void theDistanceDoesNotChangeTheLength() {
        // Prepare
        final Coordinates player = of(320, 0);
        final WorldMapSkid skid = new WorldMapSkid(player, of(0, 0));

        // Execute
        tick(skid, 31);
        final boolean overAfter31 = skid.isOver();
        tick(skid, 1);

        // Verify
        assertThat(overAfter31).isFalse();
        assertThat(skid.isOver()).isTrue();
        assertThat(player).isEqualTo(of(0, 0));
    }

    @Test
    @DisplayName("A skid to where the player stands still lasts 32 ticks, and it stops moving once over")
    void aSkidInPlace() {
        // Prepare
        final Coordinates player = of(64, 64);
        final WorldMapSkid skid = new WorldMapSkid(player, of(64, 64));

        // Execute
        tick(skid, 31);
        final boolean overAfter31 = skid.isOver();
        tick(skid, 5);

        // Verify
        assertThat(overAfter31).isFalse();
        assertThat(skid.isOver()).isTrue();
        assertThat(player).isEqualTo(of(64, 64));
    }

    private void tick(
        final WorldMapSkid skid,
        final int ticks
    ) {
        for (int tick = 0; tick < ticks; tick++) {
            skid.tick();
        }
    }
}
