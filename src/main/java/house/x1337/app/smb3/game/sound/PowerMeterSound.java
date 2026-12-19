package house.x1337.app.smb3.game.sound;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.enumeration.SoundEffect;
import house.x1337.app.smb3.event.GameEventBus;
import house.x1337.app.smb3.model.event.GameplayHaltedEvent;
import house.x1337.app.smb3.model.event.GameplayResumedEvent;
import house.x1337.app.smb3.model.event.PlayerPowerLostEvent;
import house.x1337.app.smb3.model.event.PlayerPowerReachedEvent;
import lombok.RequiredArgsConstructor;

import static house.x1337.app.smb3.enumeration.SoundEffect.POWER_ON;

/**
 * Loops {@link SoundEffect#POWER_ON} while the P-meter is full and gameplay runs. A halt (a death, a pipe, a suit
 * change, a blocking fade) silences it with the meter still full, and it starts again when gameplay resumes.
 *
 * <p>It follows four events: {@link PlayerPowerReachedEvent} and {@link PlayerPowerLostEvent} for the meter,
 * {@link GameplayHaltedEvent} and {@link GameplayResumedEvent} for the halt. It is a singleton that outlives each
 * engine, so it subscribes through {@link #subscribe()} once per engine, as an engine's {@code destroy()} purges the
 * bus.
 */
@Singleton
@RequiredArgsConstructor
public final class PowerMeterSound {
    private final GameEventBus gameEventBus;
    private final SoundPlayer soundPlayer;

    private boolean full;
    private boolean halted;

    /** Listens for the meter and the halt, from an empty meter and running gameplay. Called once per engine. */
    public void subscribe() {
        full = false;
        halted = false;
        gameEventBus.subscribe(PlayerPowerReachedEvent.class, event -> onMeterChanged(true));
        gameEventBus.subscribe(PlayerPowerLostEvent.class, event -> onMeterChanged(false));
        gameEventBus.subscribe(GameplayHaltedEvent.class, event -> onHaltChanged(true));
        gameEventBus.subscribe(GameplayResumedEvent.class, event -> onHaltChanged(false));
    }

    private void onMeterChanged(final boolean nowFull) {
        full = nowFull;
        refresh();
    }

    private void onHaltChanged(final boolean nowHalted) {
        halted = nowHalted;
        refresh();
    }

    private void refresh() {
        if (full && !halted) {
            soundPlayer.loop(POWER_ON);
        } else {
            soundPlayer.stopLoop(POWER_ON);
        }
    }
}
