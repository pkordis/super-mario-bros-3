package house.x1337.app.smb3.game.map.run;

import house.x1337.app.smb3.enumeration.SoundEffect;
import house.x1337.app.smb3.game.map.Level;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Optional;
import java.util.OptionalInt;

import static house.x1337.app.smb3.enumeration.SoundEffect.BREAKING_BLOCK;
import static house.x1337.app.smb3.enumeration.SoundEffect.TANOOKI;

/**
 * A cleared Level tile other than a numbered panel going up in a shrinking puff of smoke, back on the map, then
 * showing its {@link ClearedPanel}. A Toad House or a spade panel poofs with a sound; a fortress puffs silently and
 * crumbles to rubble, with the crumbling sound, as the puff goes. See kb/world-map-runtime.md, "The poof and the
 * rubble".
 */
@Getter
@RequiredArgsConstructor
public final class WorldMapPoof implements WorldMapClearEffect {
    private static final int[] FRAMES = {0, 0, 1, 2, 3, 4};
    static final int STEP_TICKS = 4;

    private final Level level;
    private final ClearedPanel clearedPanel;
    private final boolean crumbling;
    private int ticks;

    @Override
    public Optional<SoundEffect> tick() {
        if (isOver()) {
            return Optional.empty();
        }
        ticks++;
        if (ticks == 1 && !crumbling) {
            return Optional.of(TANOOKI);
        }
        if (isOver() && crumbling) {
            return Optional.of(BREAKING_BLOCK);
        }
        return Optional.empty();
    }

    @Override
    public boolean isOver() {
        return ticks > FRAMES.length * STEP_TICKS;
    }

    /** The puff is drawn over the badge, so the badge shows through its gaps. */
    @Override
    public boolean coversTheBadge() {
        return false;
    }

    /** @return the puff's frame while it shows; empty before the first tick and once it is over */
    public OptionalInt getFrame() {
        if (ticks == 0 || isOver()) {
            return OptionalInt.empty();
        }
        return OptionalInt.of(FRAMES[(ticks - 1) / STEP_TICKS]);
    }
}
