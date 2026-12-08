package house.x1337.app.smb3.game.map.run;

import house.x1337.app.smb3.enumeration.SoundEffect;
import house.x1337.app.smb3.model.game.Coordinates;

import java.util.List;
import java.util.Optional;

import static house.x1337.app.smb3.enumeration.SoundEffect.WORLD_START;
import static java.lang.Math.clamp;

/**
 * The world intro, tick by tick: the player's card, then the card wiped away a strip a tick while the stars come out
 * and land on the player. The map waits, and the player is not drawn, until it is over. See kb/world-map-runtime.md,
 * "The world intro".
 */
public final class WorldMapIntro {
    static final int CARD_TICKS = 128;
    public static final int CARD_STRIPS = 8;

    private int ticks;
    private WorldMapStars stars;
    private boolean over;

    /**
     * @param playerOnScreen the top left corner of the player's cell on the screen, where the stars land
     * @return the sound the stars come out with, on the tick they do
     */
    public Optional<SoundEffect> tick(final Coordinates playerOnScreen) {
        if (over) {
            return Optional.empty();
        }
        ticks++;
        if (ticks <= CARD_TICKS) {
            return Optional.empty();
        }
        if (stars == null) {
            stars = new WorldMapStars(playerOnScreen);
            return Optional.of(WORLD_START);
        }
        stars.advance();
        over = stars.isFinished();
        return Optional.empty();
    }

    public void skip() {
        over = true;
    }

    public boolean isUnderway() {
        return !over;
    }

    public boolean isCardShown() {
        return !over && getCardStripsWiped() < CARD_STRIPS;
    }

    public int getCardStripsWiped() {
        return clamp(ticks - CARD_TICKS, 0, CARD_STRIPS);
    }

    public List<Coordinates> getStars() {
        return over || stars == null ? List.of() : stars.positions();
    }

    public int getStarFrame() {
        return stars == null ? 0 : stars.getFrame();
    }
}
