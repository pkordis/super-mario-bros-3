package house.x1337.app.smb3.model.game;

import house.x1337.app.smb3.enumeration.SoundEffect;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

import static house.x1337.app.smb3.enumeration.SoundEffect.CANNONBALL;

/**
 * A rectangle of a scene's tiles that goes down and back up again and again, as a crushing ceiling does. The corners
 * are tile cells, both included. Speeds are in sixteenths of a pixel per frame. Whether a sound plays is its own flag,
 * not a missing sound: a stored null would come back as the default. See kb/moving-area.md.
 */
@Data
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class MovingArea implements Serializable {
    public static final int DEFAULT_TRAVEL_PIXELS = 115;
    public static final int DEFAULT_TOP_SPEED = 8;
    public static final int DEFAULT_ACCELERATION = 1;
    public static final int DEFAULT_ACCELERATION_FRAMES = 8;
    public static final int DEFAULT_PAUSE_FRAMES = 32;

    private Coordinates upperLeft;
    private Coordinates lowerRight;
    @Builder.Default
    private int travelPixels = DEFAULT_TRAVEL_PIXELS;
    @Builder.Default
    private int topSpeed = DEFAULT_TOP_SPEED;
    @Builder.Default
    private int acceleration = DEFAULT_ACCELERATION;
    @Builder.Default
    private int accelerationFrames = DEFAULT_ACCELERATION_FRAMES;
    @Builder.Default
    private int pauseFrames = DEFAULT_PAUSE_FRAMES;
    @Builder.Default
    private boolean playLimitSound = true;
    @Builder.Default
    private SoundEffect limitSound = CANNONBALL;
    private boolean soundAtHighest;
    @Builder.Default
    private boolean soundAtLowest = true;
    @Builder.Default
    private boolean shake = true;

    public int columns() {
        return lowerRight.x() - upperLeft.x() + 1;
    }

    public int rows() {
        return lowerRight.y() - upperLeft.y() + 1;
    }

    /** Whether the cell lies inside the rectangle. */
    public boolean covers(final int column, final int row) {
        return column >= upperLeft.x() && column <= lowerRight.x() && row >= upperLeft.y() && row <= lowerRight.y();
    }

    /** Whether the whole rectangle lies inside a scene of these dimensions. */
    public boolean fitsIn(final LevelSceneDimensions dimensions) {
        return upperLeft != null
            && lowerRight != null
            && upperLeft.x() >= 0
            && upperLeft.y() >= 0
            && lowerRight.x() >= upperLeft.x()
            && lowerRight.y() >= upperLeft.y()
            && lowerRight.x() < dimensions.columns()
            && lowerRight.y() < dimensions.rows();
    }
}
