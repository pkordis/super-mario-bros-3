package house.x1337.app.smb3.game.player.level.death;

import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.model.event.PlayerDeathFallEndedEvent;
import house.x1337.app.smb3.model.event.PlayerTimerExpiredEvent;
import house.x1337.app.smb3.model.event.TimeUpEndedEvent;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * The death when the clock runs out: every player in the level dies by time-up. Once the body has fallen off the
 * level, the TIME-UP message rises from below the view, faster on every tick, stops above {@value #STOP_LINE} and
 * holds there for {@value #HOLD_TICKS} ticks; then {@link TimeUpEndedEvent} ends the death. See kb/time-up.md.
 */
@Getter
@Prototype
@RequiredArgsConstructor
public final class TimeUp {
    static final int HOLD_TICKS = 112;
    static final int START_Y = 255;
    static final int STOP_LINE = 96;
    static final int X = 96;

    private final GameEngine gameEngine;
    private boolean underway;
    private boolean shown;
    private boolean over;
    private int y;
    private int velocity;
    private int holdTicksLeft;

    public void subscribe() {
        gameEngine.getGameEventBus().subscribe(PlayerTimerExpiredEvent.class, event -> onTimerExpired());
        gameEngine.getGameEventBus().subscribe(PlayerDeathFallEndedEvent.class, event -> onBodyGone());
    }

    void onTimerExpired() {
        gameEngine.getAllPlayers().stream()
            .filter(LevelScenePlayer.class::isInstance)
            .map(LevelScenePlayer.class::cast)
            .forEach(LevelScenePlayer::dieByTimeUp);
        underway = true;
    }

    void onBodyGone() {
        if (!underway || shown) {
            return;
        }
        shown = true;
        y = START_Y;
        velocity = -1;
    }

    /** Moves the message on one tick, halted gameplay or not. */
    public void tick() {
        if (!shown || over) {
            return;
        }
        velocity--;
        if (y >= STOP_LINE) {
            y += velocity;
            holdTicksLeft = HOLD_TICKS;
            return;
        }
        holdTicksLeft--;
        if (holdTicksLeft == 0) {
            over = true;
            gameEngine.publish(new TimeUpEndedEvent());
        }
    }


    public void reset() {
        underway = false;
        shown = false;
        over = false;
        holdTicksLeft = 0;
    }
}
