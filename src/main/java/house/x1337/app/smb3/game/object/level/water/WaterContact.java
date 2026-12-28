package house.x1337.app.smb3.game.object.level.water;

import house.x1337.app.smb3.enumeration.WaterProbe;
import lombok.Getter;

import static house.x1337.app.smb3.enumeration.WaterProbe.OPEN;
import static house.x1337.app.smb3.enumeration.WaterProbe.SOLID;
import static house.x1337.app.smb3.enumeration.WaterProbe.WATER;

/**
 * Whether an object is in water, from what its water probe finds each tick. A probe in solid ground changes nothing,
 * and an object coming out of solid ground into water or out of it makes no splash.
 */
@Getter
public final class WaterContact {
    private boolean inWater;
    private WaterProbe lastProbe = OPEN;

    /** @return whether the object went into or out of the water with a splash on this probe */
    public boolean update(final WaterProbe probe) {
        boolean splashed = false;
        if (probe != SOLID) {
            final boolean nowInWater = probe == WATER;
            if (nowInWater != inWater) {
                splashed = lastProbe != SOLID;
                inWater = nowInWater;
            }
        }
        lastProbe = probe;
        return splashed;
    }
}
