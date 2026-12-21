package house.x1337.app.smb3.game.map.run;

import house.x1337.app.smb3.enumeration.SoundEffect;
import house.x1337.app.smb3.model.game.Coordinates;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Optional;
import java.util.OptionalInt;

import static house.x1337.app.smb3.enumeration.SoundEffect.TANOOKI;

/**
 * A lock opened by its cleared fortress, back on the map: the screen flashes between colour and grey, then the lock
 * goes up in a puff of smoke, with the poof sound, and leaves the way through. See kb/world-map-runtime.md, "Locks".
 */
@Getter
@RequiredArgsConstructor
public final class WorldMapLockBust {
    static final int FLASH_TICKS = 32;
    static final int FLASH_STEP_TICKS = 4;
    private static final int[] PUFF_FRAMES = {0, 0, 1, 2, 3, 4};

    private final Coordinates cell;
    private int ticks;

    public Optional<SoundEffect> tick() {
        if (isOver()) {
            return Optional.empty();
        }
        ticks++;
        return ticks == FLASH_TICKS + 1 ? Optional.of(TANOOKI) : Optional.empty();
    }

    public boolean isOver() {
        return ticks > FLASH_TICKS + PUFF_FRAMES.length * WorldMapPoof.STEP_TICKS;
    }

    public boolean isFlashing() {
        return ticks >= 1 && ticks <= FLASH_TICKS;
    }

    /** @return whether the screen shows grey on this tick: every other step of the flash, starting in colour */
    public boolean isGrey() {
        return isFlashing() && (FLASH_TICKS + 1 - ticks) / FLASH_STEP_TICKS % 2 == 1;
    }

    /** @return whether the lock still shows: until the flash is over */
    public boolean showsTheLock() {
        return ticks <= FLASH_TICKS;
    }

    /** @return the puff's frame while it shows; empty during the flash and once it is over */
    public OptionalInt getPuffFrame() {
        if (ticks <= FLASH_TICKS || isOver()) {
            return OptionalInt.empty();
        }
        return OptionalInt.of(PUFF_FRAMES[(ticks - FLASH_TICKS - 1) / WorldMapPoof.STEP_TICKS]);
    }
}
