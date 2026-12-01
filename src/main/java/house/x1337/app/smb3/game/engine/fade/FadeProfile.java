package house.x1337.app.smb3.game.engine.fade;

import house.x1337.app.smb3.annotation.GameEnum;
import lombok.Getter;

/**
 * How long a fade takes and whether the game waits for it.
 *
 * <p>Every fade darkens or brightens the whole palette one brightness row per step, so only the timing changes
 * from one context to another. Four steps cover the four rows from full colour to black; a profile with
 * more steps holds at black (or at full colour) for the rest.
 */
@Getter
@GameEnum
public enum FadeProfile {
    STANDARD,
    TOAD_AND_KING,
    TITLE;

    static final int BRIGHTNESS_ROWS = 4;

    private boolean blocking;
    private int framesPerStep;
    private int steps;

    int totalFrames() {
        return steps * framesPerStep;
    }
}
