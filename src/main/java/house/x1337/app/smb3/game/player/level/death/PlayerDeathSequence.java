package house.x1337.app.smb3.game.player.level.death;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.event.GameEventBus;
import house.x1337.app.smb3.model.event.LevelSceneResetRequestedEvent;
import house.x1337.app.smb3.model.event.PlayerDeathFallEndedEvent;
import house.x1337.app.smb3.model.event.PlayerDeathStartedEvent;
import house.x1337.app.smb3.model.event.PlayerDiedEvent;
import house.x1337.app.smb3.model.event.SoundPlayCompleteEvent;
import house.x1337.app.smb3.model.event.TimeUpEndedEvent;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import static house.x1337.app.smb3.enumeration.MusicTrack.PLAYER_DOWN;
import static house.x1337.app.smb3.enumeration.PlayerDeathKind.FELL_OFF;
import static house.x1337.app.smb3.enumeration.PlayerDeathKind.TIME_UP;

/**
 * Ends a death: publishes {@link PlayerDiedEvent} once, when the death music has played to its end
 * ({@link SoundPlayCompleteEvent} for {@code PLAYER_DOWN}) and the body is gone. A player who fell into a pit is gone
 * at once; the body of a player killed by an enemy is gone once it has fallen past the bottom of the level
 * ({@link PlayerDeathFallEndedEvent}), as is the body of a player who touched lava. The two can come in either order.
 * A time-up death ends with its message instead ({@link TimeUpEndedEvent}), whatever the music.
 *
 * <p>The R reset forgets a death in progress. It is a singleton that outlives each engine, so it subscribes through
 * {@link #subscribe()} once per engine, as an engine's {@code destroy()} purges the bus.
 */
@Getter
@Singleton
@RequiredArgsConstructor
public final class PlayerDeathSequence {
    private final GameEventBus gameEventBus;
    private boolean deathInProgress;
    private boolean bodyGone;
    private boolean musicOver;
    private boolean timeUp;

    /** Listens for a death, its music's end and its body's fall. Called once by each engine as it starts. */
    public void subscribe() {
        forget();
        gameEventBus.subscribe(PlayerDeathStartedEvent.class, this::onPlayerDeathStarted);
        gameEventBus.subscribe(SoundPlayCompleteEvent.class, this::onSoundPlayComplete);
        gameEventBus.subscribe(PlayerDeathFallEndedEvent.class, event -> onBodyGone());
        gameEventBus.subscribe(TimeUpEndedEvent.class, event -> onTimeUpEnded());
        gameEventBus.subscribe(LevelSceneResetRequestedEvent.class, event -> forget());
    }

    private void onPlayerDeathStarted(final PlayerDeathStartedEvent event) {
        deathInProgress = true;
        bodyGone = event.getKind() == FELL_OFF;
        musicOver = false;
        timeUp = event.getKind() == TIME_UP;
    }

    private void onTimeUpEnded() {
        if (deathInProgress && timeUp) {
            forget();
            gameEventBus.publish(new PlayerDiedEvent());
        }
    }

    private void onSoundPlayComplete(final SoundPlayCompleteEvent event) {
        if (event.getTrack() == PLAYER_DOWN) {
            musicOver = true;
            endIfDone();
        }
    }

    private void onBodyGone() {
        bodyGone = true;
        endIfDone();
    }

    private void endIfDone() {
        if (deathInProgress && !timeUp && bodyGone && musicOver) {
            forget();
            gameEventBus.publish(new PlayerDiedEvent());
        }
    }

    private void forget() {
        deathInProgress = false;
        bodyGone = false;
        musicOver = false;
        timeUp = false;
    }
}
