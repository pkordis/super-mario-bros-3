package house.x1337.app.smb3.game.map.run;

import house.x1337.app.smb3.enumeration.SoundEffect;
import house.x1337.app.smb3.game.map.Level;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Optional;
import java.util.OptionalInt;

import static house.x1337.app.smb3.enumeration.SoundEffect.INVENTORY_FLIP;

/**
 * A cleared Level panel turning over, back on the map: a card flips over it, wide, edge-on, wide, for
 * {@value #FRAME_TICKS} ticks each, and the panel then shows its {@link ClearedPanel}. The map waits meanwhile.
 */
@Getter
@RequiredArgsConstructor
public final class WorldMapPanelFlip implements WorldMapClearEffect {
    private static final int[] FRAMES = {0, 1, 0};
    static final int FRAME_TICKS = 4;

    private final Level level;
    private final ClearedPanel clearedPanel;
    private int ticks;

    /** @return the flip's sound, on its first tick */
    @Override
    public Optional<SoundEffect> tick() {
        if (isOver()) {
            return Optional.empty();
        }
        ticks++;
        return ticks == 1 ? Optional.of(INVENTORY_FLIP) : Optional.empty();
    }

    @Override
    public boolean isOver() {
        return ticks > FRAMES.length * FRAME_TICKS;
    }

    /** The card is opaque, so it hides the badge while it shows. */
    @Override
    public boolean coversTheBadge() {
        return getFrame().isPresent();
    }

    /** @return the flipping card's frame while it shows; empty before the first tick and once it is over */
    public OptionalInt getFrame() {
        if (ticks == 0 || isOver()) {
            return OptionalInt.empty();
        }
        return OptionalInt.of(FRAMES[(ticks - 1) / FRAME_TICKS]);
    }
}
