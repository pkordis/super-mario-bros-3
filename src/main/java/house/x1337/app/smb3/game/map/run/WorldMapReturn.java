package house.x1337.app.smb3.game.map.run;

import house.x1337.app.smb3.enumeration.SoundEffect;
import house.x1337.app.smb3.model.game.Coordinates;
import lombok.Getter;

import java.util.Optional;

import static house.x1337.app.smb3.game.map.run.WorldMapReturnStage.MARCH;
import static house.x1337.app.smb3.game.map.run.WorldMapReturnStage.OVER;
import static house.x1337.app.smb3.game.map.run.WorldMapReturnStage.WAIT_BEFORE_THE_CLEAR_EFFECT;

/**
 * The map's sequence on coming back from a Level, one tick at a time. After a clear: a wait, the clear effect, the lock
 * and bonus stages (one tick each, nothing built yet), another wait, the brothers' march and a last wait. After a
 * death only the march and the last wait. The player waits throughout, and the brothers animate on their cells
 * outside the march. See kb/world-map-runtime.md, "After a level".
 */
@Getter
public final class WorldMapReturn {
    static final int LAST_WAIT_TICKS = 8;
    static final int WAIT_TICKS = 14;

    private final boolean cleared;
    private final boolean turnLost;
    private final WorldMapPatrol patrol;
    private final WorldMapClearEffect clearEffect;
    private WorldMapReturnStage stage;
    private int stageTicks;

    public WorldMapReturn(
        final boolean cleared,
        final boolean turnLost,
        final WorldMapClearEffect clearEffect,
        final WorldMapPatrol patrol
    ) {
        this.cleared = cleared;
        this.turnLost = turnLost;
        this.clearEffect = clearEffect;
        this.patrol = patrol;
        this.stage = cleared ? WAIT_BEFORE_THE_CLEAR_EFFECT : MARCH;
    }

    /** @return a sound to play on this tick: the clear effect's, or the march's */
    public Optional<SoundEffect> tick(final Coordinates playerCell) {
        if (stage == OVER) {
            return Optional.empty();
        }
        stageTicks++;
        return switch (stage) {
            case WAIT_BEFORE_THE_CLEAR_EFFECT, WAIT_BEFORE_THE_MARCH -> waitFor(WAIT_TICKS);
            case CLEAR_EFFECT -> playTheClearEffect();
            case LOCKS, BONUSES -> waitFor(1);
            case MARCH -> march(playerCell);
            case LAST_WAIT -> waitFor(LAST_WAIT_TICKS);
            case OVER -> Optional.empty();
        };
    }

    public boolean isUnderway() {
        return stage != OVER;
    }

    /** @return whether the map keeps its music back: the whole way after a clear */
    public boolean isClearUnderway() {
        return cleared && isUnderway();
    }

    private Optional<SoundEffect> waitFor(final int ticks) {
        patrol.animateInPlace();
        if (stageTicks == ticks) {
            nextStage();
        }
        return Optional.empty();
    }

    private Optional<SoundEffect> playTheClearEffect() {
        patrol.animateInPlace();
        if (clearEffect == null) {
            nextStage();
            return Optional.empty();
        }
        final Optional<SoundEffect> sound = clearEffect.tick();
        if (clearEffect.isOver()) {
            nextStage();
        }
        return sound;
    }

    private Optional<SoundEffect> march(final Coordinates playerCell) {
        if (stageTicks == 1 && turnLost) {
            patrol.marchAfterTheTurn();
        }
        if (!patrol.isMarchUnderway()) {
            patrol.animateInPlace();
            nextStage();
            return Optional.empty();
        }
        final Optional<SoundEffect> sound = patrol.tick(playerCell);
        if (!patrol.isMarchUnderway()) {
            nextStage();
        }
        return sound;
    }

    private void nextStage() {
        stage = stage.next();
        stageTicks = 0;
    }
}
