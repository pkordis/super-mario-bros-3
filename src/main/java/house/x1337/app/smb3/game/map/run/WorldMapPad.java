package house.x1337.app.smb3.game.map.run;

import java.util.Optional;
import java.util.Set;

/**
 * The D-pad on one tick of the world map: the directions held, and whether one of them was pressed on this tick.
 */
public record WorldMapPad(Set<WorldMapDirection> held, boolean directionPressed) {
    public static final WorldMapPad RELEASED = new WorldMapPad(Set.of(), false);

    public boolean isHeld() {
        return !held.isEmpty();
    }

    /** The direction held, when exactly one is: two at once move nowhere. */
    public Optional<WorldMapDirection> single() {
        return held.size() == 1 ? Optional.of(held.iterator().next()) : Optional.empty();
    }
}
