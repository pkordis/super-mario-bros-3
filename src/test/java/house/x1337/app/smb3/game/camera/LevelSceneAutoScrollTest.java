package house.x1337.app.smb3.game.camera;

import house.x1337.app.smb3.enumeration.ScrollMode;
import house.x1337.app.smb3.game.level.scene.LevelScene;
import house.x1337.app.smb3.jme3.core.CameraState;
import house.x1337.app.smb3.model.game.LevelSceneDimensions;
import house.x1337.app.smb3.model.game.camera.CameraTimeline;
import house.x1337.app.smb3.model.game.camera.CameraTimelineEntry;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.List;

import static house.x1337.app.smb3.enumeration.ScrollMode.XY_TO_TIME_FUNCTION;
import static house.x1337.app.smb3.enumeration.ScrollMode.X_AXIS_AUTO_NORMAL;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * A scene's camera scrolling by itself: the horizontal ramp up to the cruise speed and the stop at the scene's right
 * end, and the timeline's corners by tick. The view is 256 by 192 px; the scene is 40 columns by 20 rows (640 by
 * 320 px), so the bottom-locked top is 128.
 */
class LevelSceneAutoScrollTest {
    private static final int COLUMNS = 40;
    private static final int ROWS = 20;
    private static final int VIEW_WIDTH = 256;
    private static final int BOTTOM_LOCKED_TOP = 128;
    private static final int[] RAMP_POSITIONS = {0, 1, 2, 3, 4, 6, 8, 10, 12, 15, 18, 21, 24};

    private LevelSceneVerticalScroll verticalScroll;

    @Test
    @DisplayName("A horizontal auto-scroll speeds up by one sixteenth every four ticks, from the scene's left end")
    void theHorizontalRampAcceleratesEveryFourTicks() {
        // Prepare
        final LevelSceneAutoScroll scroll = scroll(X_AXIS_AUTO_NORMAL, COLUMNS, null);

        // Execute & Verify
        assertThat(scroll.getLeft()).as("Starts at the left end").isZero();
        for (int tick = 0; tick < RAMP_POSITIONS.length; tick++) {
            scroll.tick();
            assertThat(scroll.getPosition16()).as("Sixteenths after tick %d", tick).isEqualTo(RAMP_POSITIONS[tick]);
            assertThat(scroll.getLeft()).as("Left after tick %d", tick).isEqualTo(RAMP_POSITIONS[tick] / 16);
            assertThat(scroll.getTop()).as("Bottom-locked").isEqualTo(BOTTOM_LOCKED_TOP);
        }
    }

    @ParameterizedTest
    @EnumSource(value = ScrollMode.class, names = {"X_AXIS_AUTO_FAST", "X_AXIS_AUTO_NORMAL", "X_AXIS_AUTO_SLOW"})
    @DisplayName("A horizontal auto-scroll takes its top from the player's vertical scroll, which follows a flight")
    void aHorizontalAutoScrollFollowsThePlayerVertically(final ScrollMode mode) {
        // Prepare
        final LevelSceneAutoScroll scroll = scroll(mode, COLUMNS, null);
        final int restingTop = scroll.getTop();

        // Execute
        for (int tick = 0; tick < 30; tick++) {
            verticalScroll.update(ROWS - 1, true);
            scroll.tick();
        }

        // Verify
        assertThat(scroll.drivesTheVerticalAxis()).isFalse();
        assertThat(restingTop).as("At rest").isEqualTo(BOTTOM_LOCKED_TOP);
        assertThat(scroll.getTop()).as("After the flight").isEqualTo(verticalScroll.getViewTop()).isLessThan(restingTop);
        assertThat(scroll.getBottom()).isEqualTo(scroll.getTop() + LevelSceneAutoScroll.VIEW_HEIGHT_PIXELS);
    }

    @Test
    @DisplayName("A horizontal auto-scroll's speed is its ramp's, and nothing once it has stopped")
    void theHorizontalSpeedFollowsTheRamp() {
        // Prepare
        final LevelSceneAutoScroll scroll = scroll(X_AXIS_AUTO_NORMAL, 17, null);

        // Execute & Verify
        for (int tick = 0; tick < 13; tick++) {
            scroll.tick();
            assertThat(scroll.getHorizontalVelocity16()).as("After tick %d", tick).isEqualTo(scroll.getVelocity());
        }
        for (int tick = 13; tick < 200; tick++) {
            scroll.tick();
        }
        assertThat(scroll.getLeft()).as("Stopped at the right end").isEqualTo(17 * 16 - VIEW_WIDTH);
        assertThat(scroll.getHorizontalVelocity16()).isZero();
        assertThat(scroll.getHorizontalStep()).isZero();
    }

    @Test
    @DisplayName("A timeline's speed is the slope to its next entry, and its step the pixels the view moved")
    void theTimelineSpeedIsTheSlopeToTheNextEntry() {
        // Prepare - a pixel every four ticks, then a two-pixel move back left in two ticks
        final CameraTimeline timeline = new CameraTimeline(List.of(
            new CameraTimelineEntry(0, 10, BOTTOM_LOCKED_TOP),
            new CameraTimelineEntry(4, 11, BOTTOM_LOCKED_TOP),
            new CameraTimelineEntry(8, 12, BOTTOM_LOCKED_TOP),
            new CameraTimelineEntry(10, 10, BOTTOM_LOCKED_TOP)
        ));
        final LevelSceneAutoScroll scroll = scroll(XY_TO_TIME_FUNCTION, COLUMNS, timeline);

        // Execute & Verify
        scroll.tick();
        assertThat(scroll.getHorizontalVelocity16()).as("Tick 0").isEqualTo(4);
        for (int tick = 1; tick < 4; tick++) {
            scroll.tick();
            assertThat(scroll.getHorizontalStep()).as("Step on tick %d", tick).isZero();
        }
        scroll.tick();
        assertThat(scroll.getHorizontalStep()).as("Step on tick 4").isEqualTo(1);
        assertThat(scroll.getHorizontalVelocity16()).as("Tick 4").isEqualTo(4);
        for (int tick = 5; tick <= 8; tick++) {
            scroll.tick();
        }
        assertThat(scroll.getHorizontalVelocity16()).as("Tick 8").isEqualTo(-16);
        scroll.tick();
        scroll.tick();
        assertThat(scroll.getHorizontalStep()).as("Step on tick 10").isEqualTo(-2);
        assertThat(scroll.getHorizontalVelocity16()).as("Held after the last entry").isZero();
    }

    @ParameterizedTest
    @CsvSource({"16, 1", "17, 0", "60, 0"})
    @DisplayName("A timeline held longer than its slowest possible step stands still rather than creeping")
    void aLongHoldStandsStill(final int gap, final int velocity16) {
        // Prepare
        final CameraTimeline timeline = new CameraTimeline(List.of(
            new CameraTimelineEntry(0, 10, BOTTOM_LOCKED_TOP),
            new CameraTimelineEntry(gap, 11, BOTTOM_LOCKED_TOP)
        ));
        final LevelSceneAutoScroll scroll = scroll(XY_TO_TIME_FUNCTION, COLUMNS, timeline);

        // Execute
        scroll.tick();

        // Verify
        assertThat(scroll.getHorizontalVelocity16()).isEqualTo(velocity16);
    }

    @Test
    @DisplayName("A camera timeline keeps its own top, whatever the player's vertical scroll does")
    void aTimelineKeepsItsOwnTop() {
        // Prepare
        final LevelSceneAutoScroll scroll = scroll(XY_TO_TIME_FUNCTION, COLUMNS, null);

        // Execute
        for (int tick = 0; tick < 30; tick++) {
            verticalScroll.update(ROWS - 1, true);
            scroll.tick();
        }

        // Verify
        assertThat(scroll.drivesTheVerticalAxis()).isTrue();
        assertThat(scroll.getTop()).isEqualTo(BOTTOM_LOCKED_TOP);
    }

    @Test
    @DisplayName("The normal auto-scroll reaches its cruise of 8 on tick 28, 112 sixteenths in, and keeps it")
    void theCruiseIsReachedOnTickTwentyEight() {
        // Prepare
        final LevelSceneAutoScroll scroll = scroll(X_AXIS_AUTO_NORMAL, COLUMNS, null);

        // Execute
        for (int tick = 0; tick <= 27; tick++) {
            scroll.tick();
        }
        final int velocityBefore = scroll.getVelocity();
        scroll.tick();
        final int positionOnTickTwentyEight = scroll.getPosition16();
        for (int tick = 29; tick < 60; tick++) {
            scroll.tick();
        }

        // Verify
        assertThat(velocityBefore).as("Before tick 28").isEqualTo(7);
        assertThat(positionOnTickTwentyEight).isEqualTo(112);
        assertThat(scroll.getVelocity()).as("Never past the cruise").isEqualTo(8);
    }

    @ParameterizedTest
    @CsvSource({"X_AXIS_AUTO_SLOW, 4", "X_AXIS_AUTO_NORMAL, 8", "X_AXIS_AUTO_FAST, 15"})
    @DisplayName("Each horizontal auto-scroll cruises at its own speed")
    void eachModeCruisesAtItsSpeed(final ScrollMode mode, final int cruise) {
        // Prepare
        final LevelSceneAutoScroll scroll = scroll(mode, 400, null);

        // Execute
        for (int tick = 0; tick < 100; tick++) {
            scroll.tick();
        }

        // Verify
        assertThat(scroll.getVelocity()).isEqualTo(cruise);
    }

    @Test
    @DisplayName("It stops when the view's right edge reaches the scene's right end, and holds there")
    void itStopsAtTheRightEnd() {
        // Prepare - 20 columns, 320 px: the view can go 64 px
        final LevelSceneAutoScroll scroll = scroll(X_AXIS_AUTO_NORMAL, 20, null);

        // Execute
        for (int tick = 0; tick < 1000; tick++) {
            scroll.tick();
        }
        final int left = scroll.getLeft();
        scroll.tick();

        // Verify
        assertThat(left).isEqualTo(64);
        assertThat(scroll.getRight()).isEqualTo(320);
        assertThat(scroll.getPreviousLeft()).as("No move on the last tick").isEqualTo(64);
    }

    @Test
    @DisplayName("A timeline puts the view on each entry's corner on its tick, and holds it after the last entry")
    void aTimelineAppliesEachEntryOnItsTick() {
        // Prepare
        final CameraTimeline timeline = new CameraTimeline(List.of(
            new CameraTimelineEntry(0, 16, 100),
            new CameraTimelineEntry(3, 48, 64),
            new CameraTimelineEntry(5, 32, 0)
        ));
        final LevelSceneAutoScroll scroll = scroll(XY_TO_TIME_FUNCTION, COLUMNS, timeline);

        // Execute & Verify
        assertThat(scroll.getLeft()).as("On the first entry from the start").isEqualTo(16);
        assertThat(scroll.getTop()).isEqualTo(100);
        final int[][] expected = {{16, 100}, {16, 100}, {16, 100}, {48, 64}, {48, 64}, {32, 0}, {32, 0}, {32, 0}};
        for (int tick = 0; tick < expected.length; tick++) {
            scroll.tick();
            assertThat(scroll.getLeft()).as("Left after tick %d", tick).isEqualTo(expected[tick][0]);
            assertThat(scroll.getTop()).as("Top after tick %d", tick).isEqualTo(expected[tick][1]);
        }
    }

    @Test
    @DisplayName("A scene scrolled by a timeline without one holds the view at the left end, bottom-locked")
    void aMissingTimelineHolds() {
        // Prepare
        final LevelSceneAutoScroll scroll = scroll(XY_TO_TIME_FUNCTION, COLUMNS, null);

        // Execute
        for (int tick = 0; tick < 10; tick++) {
            scroll.tick();
        }

        // Verify
        assertThat(scroll.getLeft()).isZero();
        assertThat(scroll.getTop()).isEqualTo(BOTTOM_LOCKED_TOP);
    }

    @Test
    @DisplayName("The camera centre eases between the two ticks' views, in game units with Y up")
    void theCameraCentreIsInterpolated() {
        // Prepare
        final CameraTimeline timeline = new CameraTimeline(List.of(
            new CameraTimelineEntry(0, 0, 128),
            new CameraTimelineEntry(1, 32, 96)
        ));
        final LevelSceneAutoScroll scroll = scroll(XY_TO_TIME_FUNCTION, COLUMNS, timeline);
        scroll.tick();
        scroll.tick();

        // Execute
        scroll.interpolate(0.5);

        // Verify - left 16 and top 112 half-way: centre X (16 + 128) / 16, centre Y 20 - (112 + 96) / 16
        assertThat(scroll.getInterpolatedCameraX()).isCloseTo(9f, within(1e-5f));
        assertThat(scroll.getInterpolatedCameraY()).isCloseTo(7f, within(1e-5f));

        // Execute & Verify - a held tick has nothing to ease across
        scroll.hold();
        scroll.interpolate(0.5);
        assertThat(scroll.getInterpolatedCameraX()).isCloseTo(10f, within(1e-5f));
    }

    private LevelSceneAutoScroll scroll(
        final ScrollMode mode,
        final int columns,
        final CameraTimeline timeline
    ) {
        final LevelScene levelScene = mock(LevelScene.class);
        when(levelScene.getScrollMode()).thenReturn(mode);
        when(levelScene.getCameraTimeline()).thenReturn(timeline);
        when(levelScene.getDimensions()).thenReturn(new LevelSceneDimensions(columns, ROWS));
        final CameraState cameraState = mock(CameraState.class);
        when(cameraState.getViewWidthPixels()).thenReturn(VIEW_WIDTH);
        verticalScroll = new LevelSceneVerticalScroll(levelScene);
        return new LevelSceneAutoScroll(levelScene, cameraState, verticalScroll);
    }
}
