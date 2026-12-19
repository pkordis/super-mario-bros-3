package house.x1337.app.smb3.game.bonus.spade;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static house.x1337.app.smb3.game.bonus.spade.RouletteBandState.BOUNCING;
import static house.x1337.app.smb3.game.bonus.spade.RouletteBandState.DONE;
import static house.x1337.app.smb3.game.bonus.spade.RouletteBandState.LOCKING;
import static house.x1337.app.smb3.game.bonus.spade.RouletteBandState.SLOWING;
import static house.x1337.app.smb3.game.bonus.spade.RouletteBandState.WAITING;
import static org.assertj.core.api.Assertions.assertThat;

/** A roulette band: spinning, the stop's wait, the slow-down, the catch, the bounce and the picture it settles on. */
class RouletteBandTest {

    @Test
    @DisplayName("A spinning band moves its speed in sixteenths of a pixel every tick and wraps round the strip")
    void spinningWrapsRoundTheStrip() {
        // Prepare
        final RouletteBand forwards = new RouletteBand(112);
        final RouletteBand backwards = new RouletteBand(-112);

        // Execute
        tick(forwards, 74);
        tick(backwards, 1);

        // Verify
        assertThat(forwards.getPixel()).as("74 x 7 = 518, past the 512-pixel strip").isEqualTo(6);
        assertThat(backwards.getPixel()).isEqualTo(505);
    }

    @Test
    @DisplayName("A stopped band spins on for its delay, then slows by two sixteenths a tick")
    void theDelayThenTheSlowDown() {
        // Prepare
        final RouletteBand band = new RouletteBand(112);
        band.stop(3);

        // Execute
        tick(band, 2);
        final RouletteBandState waiting = band.getState();
        final int speedWhileWaiting = band.getSpeed();
        tick(band, 1);
        final RouletteBandState afterTheDelay = band.getState();
        tick(band, 5);

        // Verify
        assertThat(waiting).isEqualTo(WAITING);
        assertThat(speedWhileWaiting).isEqualTo(112);
        assertThat(afterTheDelay).isEqualTo(SLOWING);
        assertThat(band.getSpeed()).isEqualTo(102);
    }

    @Test
    @DisplayName("Once slow enough the band is caught on the next slot, bounces, and settles on its picture")
    void theCatchTheBounceAndThePicture() {
        // Prepare
        final RouletteBand band = new RouletteBand(112);
        band.stop(1);
        final List<RouletteBandTick> ticks = new ArrayList<>();

        // Execute
        RouletteBandState state = band.getState();
        int guard = 0;
        while (state != DONE && guard++ < 1000) {
            ticks.add(band.tick());
            state = band.getState();
        }

        // Verify
        assertThat(ticks).containsOnlyOnce(RouletteBandTick.HIT_THE_LOCK, RouletteBandTick.SETTLED);
        final int hit = ticks.indexOf(RouletteBandTick.HIT_THE_LOCK);
        assertThat(ticks.size() - 1 - hit).as("Seventeen bounces between the catch and the settling").isEqualTo(18);
        assertThat(band.getPixel() % RouletteBand.SLOT_WIDTH).isZero();
        assertThat(band.getPicture()).isEqualTo(RouletteBand.SLOTS.get(band.getPixel() / RouletteBand.SLOT_WIDTH));
    }

    @Test
    @DisplayName("The band is caught only within the first pixels of a slot, and snaps to the slot")
    void theLockWindow() {
        // Prepare
        final RouletteBand band = new RouletteBand(112);
        band.stop(1);
        tick(band, 1);
        while (band.getState() == SLOWING) {
            tick(band, 1);
        }
        final RouletteBandState locking = band.getState();

        // Execute
        RouletteBandTick tick = RouletteBandTick.MOVED;
        int pixelBefore = band.getPixel();
        while (tick != RouletteBandTick.HIT_THE_LOCK) {
            pixelBefore = band.getPixel();
            tick = band.tick();
        }

        // Verify
        assertThat(locking).isEqualTo(LOCKING);
        assertThat(pixelBefore & RouletteBand.LOCK_WINDOW).isZero();
        assertThat(band.getState()).isEqualTo(BOUNCING);
        assertThat(Math.abs(band.getPixel() - pixelBefore / 128 * 128))
            .as("Snapped to the slot, then moved by its speed")
            .isLessThanOrEqualTo(4);
    }

    private void tick(
        final RouletteBand band,
        final int ticks
    ) {
        for (int tick = 0; tick < ticks; tick++) {
            band.tick();
        }
    }
}
