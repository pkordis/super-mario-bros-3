package house.x1337.app.smb3.enumeration;

import house.x1337.app.smb3.annotation.GameEnum;
import lombok.Getter;

/**
 * How a wooden platform moves, picked in the editor for each placed platform. A platform moves sideways at
 * {@code horizontalVelocity} sixteenths of a pixel per tick and, if it {@code fallsOnceStoodOn}, stops and starts
 * falling on the tick a player first stands on it.
 */
@Getter
@GameEnum
public enum WoodenPlatformBehaviour {
    DRIFT_LEFT_FALL_ONCE_STOOD_ON;

    private String label;
    private int horizontalVelocity;
    private boolean fallsOnceStoodOn;
}
