package house.x1337.app.smb3.enumeration;

import house.x1337.app.smb3.annotation.GameEnum;
import lombok.Getter;

/**
 * How a wooden platform moves, picked in the editor for each placed platform. A platform moves sideways at
 * {@code horizontalVelocity} sixteenths of a pixel per tick and, if it {@code fallsOnceStoodOn}, stops and starts
 * falling on the tick a player first stands on it. One with an {@code oscillationAxis} moves back and forth along it
 * instead, holding its top speed for {@code fullSpeedTicks} ticks on each sweep.
 */
@Getter
@GameEnum
public enum WoodenPlatformBehaviour {
    DRIFT_LEFT_FALL_ONCE_STOOD_ON,
    OSCILLATE_HORIZONTALLY_LONG,
    OSCILLATE_HORIZONTALLY_SHORT,
    OSCILLATE_VERTICALLY_LONG,
    OSCILLATE_VERTICALLY_SHORT;

    private String label;
    private int horizontalVelocity;
    private boolean fallsOnceStoodOn;
    private Axis oscillationAxis;
    private int fullSpeedTicks;
}
