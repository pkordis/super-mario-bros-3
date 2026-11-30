package house.x1337.app.smb3.game.camera;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

/**
 * The horizontal scroll window: the player moves freely between the screen's centre and 16 px (one tile) left of it,
 * and the screen scrolls only to keep them there. Positions are in game units, one tile each.
 */
class LevelSceneHorizontalScrollTest {
    private static final float TOLERANCE = 1.0e-6f;
    private static final float ONE_PIXEL = 1.0f / 16;
    private static final float UNBOUNDED_MINIMUM = -Float.MAX_VALUE;
    private static final float UNBOUNDED_MAXIMUM = Float.MAX_VALUE;
    private static final float LEVEL_MINIMUM = 8;
    private static final float LEVEL_MAXIMUM = 92;

    private final LevelSceneHorizontalScroll scroll = new LevelSceneHorizontalScroll();

    @Test
    @DisplayName("The first follow puts the player at the screen's centre")
    void theFirstFollowCentresOnThePlayer() {
        // Execute
        final float cameraX = follow(40);

        // Verify
        assertThat(cameraX).isCloseTo(40, within(TOLERANCE));
    }

    @Test
    @DisplayName("Stepping back left by up to 16 px does not move the screen")
    void steppingBackInsideTheWindowHoldsTheScreen() {
        // Prepare
        follow(40);

        // Execute & Verify
        assertThat(follow(40 - ONE_PIXEL)).as("1 px back").isCloseTo(40, within(TOLERANCE));
        assertThat(follow(39.5f)).as("8 px back").isCloseTo(40, within(TOLERANCE));
        assertThat(follow(39)).as("16 px back, the window's left edge").isCloseTo(40, within(TOLERANCE));
        assertThat(follow(39.5f)).as("And forward again, still inside").isCloseTo(40, within(TOLERANCE));
    }

    @Test
    @DisplayName("Past the window's left edge the screen scrolls left, keeping the player 16 px left of centre")
    void walkingLeftPastTheWindowScrollsLeft() {
        // Prepare
        follow(40);

        // Execute
        final float cameraX = follow(37);

        // Verify
        assertThat(cameraX).isCloseTo(38, within(TOLERANCE));
    }

    @Test
    @DisplayName("Walking right from the window's left edge, the screen holds until the player passes the centre")
    void walkingRightScrollsOnlyPastTheCentre() {
        // Prepare - the player at the window's left edge
        follow(40);
        follow(39);

        // Execute & Verify
        assertThat(follow(39.75f)).as("Still inside the window").isCloseTo(40, within(TOLERANCE));
        assertThat(follow(40)).as("At the centre").isCloseTo(40, within(TOLERANCE));
        assertThat(follow(41)).as("Past it, followed").isCloseTo(41, within(TOLERANCE));
    }

    @Test
    @DisplayName("The level's edges hold the screen whatever the window asks for")
    void theLevelEdgesWin() {
        // Prepare
        scroll.follow(5, LEVEL_MINIMUM, LEVEL_MAXIMUM);

        // Execute & Verify
        assertThat(scroll.follow(7.5f, LEVEL_MINIMUM, LEVEL_MAXIMUM))
            .as("Near the level's start, the screen stays at its left edge")
            .isCloseTo(LEVEL_MINIMUM, within(TOLERANCE));
        assertThat(scroll.follow(9, LEVEL_MINIMUM, LEVEL_MAXIMUM))
            .as("And scrolls once the player passes the centre")
            .isCloseTo(9, within(TOLERANCE));
        assertThat(scroll.follow(95, LEVEL_MINIMUM, LEVEL_MAXIMUM))
            .as("Up to the level's right edge")
            .isCloseTo(LEVEL_MAXIMUM, within(TOLERANCE));
    }

    @Test
    @DisplayName("After a reset the next follow centres on the player again, however far they moved")
    void aResetCentresOnThePlayer() {
        // Prepare
        follow(40);
        follow(39);

        // Execute
        scroll.reset();
        final float cameraX = follow(20);

        // Verify
        assertThat(cameraX).isCloseTo(20, within(TOLERANCE));
    }

    private float follow(final float playerX) {
        return scroll.follow(playerX, UNBOUNDED_MINIMUM, UNBOUNDED_MAXIMUM);
    }
}
