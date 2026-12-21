package house.x1337.app.smb3.game.map.run;

import house.x1337.app.smb3.enumeration.SoundEffect;
import house.x1337.app.smb3.model.game.Coordinates;
import lombok.Getter;

import java.util.Optional;

import static house.x1337.app.smb3.game.map.run.WorldMapReturnStage.MARCH;
import static house.x1337.app.smb3.game.map.run.WorldMapReturnStage.OVER;
import static house.x1337.app.smb3.game.map.run.WorldMapReturnStage.SKID_BACK;
import static house.x1337.app.smb3.game.map.run.WorldMapReturnStage.WAIT_BEFORE_THE_CLEAR_EFFECT;

/**
 * The map's sequence on coming back from a Level, one tick at a time. After a clear: a wait, the clear effect, the lock
 * its fortress opens, the bonus stage (one tick, nothing built yet), another wait, the brothers' march and a last wait.
 * After a death: the player's skid back, then the march and the last wait. The player waits throughout, and the
 * brothers animate on their cells outside the march. See kb/world-map-runtime.md, "After a level".
 */
@Getter
public final class WorldMapReturn {
    static final int LAST_WAIT_TICKS = 8;
    static final int WAIT_TICKS = 14;

    private final boolean cleared;
    private final boolean turnLost;
    private final WorldMapPatrol patrol;
    private final WorldMapClearEffect clearEffect;
    private final WorldMapSkid skid;
    private final WorldMapLockBust lockBust;
    private WorldMapReturnStage stage;
    private int stageTicks;

    /**
     * @param clearEffect what plays on the cleared Level, {@code null} for none or after a death
     * @param skid        the skid back after a death, {@code null} after a clear or for none
     * @param lockBust    the lock the cleared fortress opens, {@code null} for none
     */
    public WorldMapReturn(
        final boolean cleared,
        final boolean turnLost,
        final WorldMapClearEffect clearEffect,
        final WorldMapPatrol patrol,
        final WorldMapSkid skid,
        final WorldMapLockBust lockBust
    ) {
        this.cleared = cleared;
        this.turnLost = turnLost;
        this.clearEffect = clearEffect;
        this.patrol = patrol;
        this.skid = skid;
        this.lockBust = lockBust;
        if (cleared) {
            stage = WAIT_BEFORE_THE_CLEAR_EFFECT;
        } else {
            stage = skid != null ? SKID_BACK : MARCH;
        }
    }

    /** @return a sound to play on this tick: the clear effect's or the march's */
    public Optional<SoundEffect> tick(final Coordinates playerCell) {
        if (stage == OVER) {
            return Optional.empty();
        }
        stageTicks++;
        return switch (stage) {
            case WAIT_BEFORE_THE_CLEAR_EFFECT, WAIT_BEFORE_THE_MARCH -> waitFor(WAIT_TICKS);
            case CLEAR_EFFECT -> playTheClearEffect();
            case LOCKS -> bustTheLock();
            case BONUSES -> waitFor(1);
            case SKID_BACK -> skidBack();
            case MARCH -> march(playerCell);
            case LAST_WAIT -> waitFor(LAST_WAIT_TICKS);
            case OVER -> Optional.empty();
        };
    }

    public boolean isUnderway() {
        return stage != OVER;
    }

    /** @return whether the player is skidding back after a death, the skid sound looping meanwhile */
    public boolean isSkidding() {
        return stage == SKID_BACK;
    }

    /** @return whether the player shows as a badge: all through a clear's sequence, and after a death's skid */
    public boolean showsTheBadge() {
        return isUnderway() && stage != SKID_BACK;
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

    private Optional<SoundEffect> bustTheLock() {
        patrol.animateInPlace();
        if (lockBust == null) {
            nextStage();
            return Optional.empty();
        }
        final Optional<SoundEffect> sound = lockBust.tick();
        if (lockBust.isOver()) {
            nextStage();
        }
        return sound;
    }

    private Optional<SoundEffect> skidBack() {
        patrol.animateInPlace();
        skid.tick();
        if (skid.isOver()) {
            nextStage();
        }
        return Optional.empty();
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
