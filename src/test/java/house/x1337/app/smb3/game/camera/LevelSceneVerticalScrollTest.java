package house.x1337.app.smb3.game.camera;

import house.x1337.app.smb3.enumeration.VerticalScrollMode;
import house.x1337.app.smb3.game.level.scene.LevelScene;
import house.x1337.app.smb3.model.game.LevelSceneDimensions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static house.x1337.app.smb3.enumeration.VerticalScrollMode.BOTTOM_LOCKED;
import static house.x1337.app.smb3.enumeration.VerticalScrollMode.FREE;
import static house.x1337.app.smb3.enumeration.VerticalScrollMode.LOCKED;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Pins {@link LevelSceneVerticalScroll} in its three modes. Most fixtures are bottom-locked, as World 1-1: the camera
 * rests at the bottom of the level and only scrolls vertically while the player is flying or climbing, capped at
 * 3&nbsp;px/frame upward and returning to the bottom afterwards.
 *
 * <p>Fixtures use a 20-tile-tall level and the real frustum half-height (6), so
 * the camera centre is bounded to {@code [6, 14]} and the dead-zone band offsets
 * are {@code [1.6, 3.6]} tiles above the camera centre.
 */
class LevelSceneVerticalScrollTest {

    private static final float TOLERANCE = 1.0e-4f;
    private static final float HALF_VIEW = 6.0f;
    private static final int ROWS = 20;
    private static final float BOTTOM = HALF_VIEW;              // 6
    private static final float MAX_UP_PER_TICK = 3.0f / 16.0f;  // 0.1875

    /**
     * Builds a scroll model for a level of the given tile height. The model
     * derives its half-view from {@code FRUSTUM} (= {@link #HALF_VIEW}) and its
     * bounds from the level dimensions.
     *
     * <p>The scene is a mock because the row count is the only thing the scroll model reads from it,
     * while constructing a real {@link LevelScene} resolves the {@code LevelSceneVibration} singleton
     * out of the Spring container — a dependency this unit test has no reason to bootstrap.
     */
    private static LevelSceneVerticalScroll scrollForRows(final int rows) {
        final LevelScene levelScene = mock(LevelScene.class);
        when(levelScene.getDimensions()).thenReturn(new LevelSceneDimensions(100, rows));
        when(levelScene.getVerticalScrollMode()).thenReturn(BOTTOM_LOCKED);
        return new LevelSceneVerticalScroll(levelScene);
    }

    @Test
    @DisplayName("Scrolled up from outside, the view's top moves up by the pixels asked, eased like any move, and "
        + "stops at the level's top")
    void anOutsideScrollUpStopsAtTheTop() {
        // Prepare - 20 rows: the view's top starts at line 128
        final LevelSceneVerticalScroll scroll = scrollForRows(ROWS);
        final int start = scroll.getViewTop();

        // Execute & Verify
        scroll.hold();
        scroll.scrollUp(3);
        assertThat(start).isEqualTo(128);
        assertThat(scroll.getViewTop()).isEqualTo(125);
        assertThat(scroll.interpolate(0.5)).as("Half-way between the ticks").isCloseTo(BOTTOM + 1.5f / 16,
            within(TOLERANCE));
        for (int tick = 0; tick < 100; tick++) {
            scroll.hold();
            scroll.scrollUp(3);
        }
        assertThat(scroll.getViewTop()).as("The level's top").isZero();
    }

    @Test
    @DisplayName("Locked at the bottom during normal play — jumping never scrolls the camera")
    void lockedAtBottomWhenNotFlying() {
        // Prepare
        final LevelSceneVerticalScroll scroll = scrollForRows(ROWS);

        // Execute & Verify — the player jumps high (world Y rises) but no
        // flight/climb override is active, so the camera stays pinned.
        for (final float playerY : new float[] {6f, 9f, 12f, 15f, 10f, 6f}) {
            final float cameraY = scroll.update(playerY, false);
            assertThat(cameraY).as("camera stays locked at the bottom").isCloseTo(BOTTOM, within(TOLERANCE));
        }
    }

    @Test
    @DisplayName("Flight scrolls the camera up, capped at 3 px/frame")
    void flightScrollsUpCappedAtThreePixelsPerFrame() {
        // Prepare
        final LevelSceneVerticalScroll scroll = scrollForRows(ROWS);
        final float highPlayer = 15f; // well above the dead-zone band

        // Execute & Verify — each flying tick raises the camera by exactly the cap.
        float previous = BOTTOM;
        for (int tick = 0; tick < 4; tick++) {
            final float cameraY = scroll.update(highPlayer, true);
            assertThat(cameraY)
                .as("camera rises by the 3px/frame cap each tick")
                .isCloseTo(previous + MAX_UP_PER_TICK, within(TOLERANCE));
            previous = cameraY;
        }
    }

    @Test
    @DisplayName("Player inside the dead-zone band does not move the camera")
    void deadZoneHoldsCameraStill() {
        // Prepare — raise the camera off the bottom via flight so free-scroll is active.
        final LevelSceneVerticalScroll scroll = scrollForRows(ROWS);
        for (int tick = 0; tick < 10; tick++) {
            scroll.update(15f, true);
        }
        final float raised = scroll.getCameraY();
        assertThat(raised).as("flight raised the camera above the bottom").isGreaterThan(BOTTOM);

        // Execute — place the player squarely inside the band ([1.6, 3.6] above centre).
        final float inBandPlayer = raised + 2.5f;
        final float cameraY = scroll.update(inBandPlayer, false);

        // Verify
        assertThat(cameraY).as("no scroll while the player sits within the dead zone")
            .isCloseTo(raised, within(TOLERANCE));
    }

    @Test
    @DisplayName("After flight, the camera returns to the bottom as the player descends and then re-locks")
    void returnsToBottomAfterFlight() {
        // Prepare — fly up for a while to lift the camera.
        final LevelSceneVerticalScroll scroll = scrollForRows(ROWS);
        for (int tick = 0; tick < 20; tick++) {
            scroll.update(15f, true);
        }
        assertThat(scroll.getCameraY()).as("camera lifted by flight").isGreaterThan(BOTTOM);

        // Execute — flight ends and the player falls back to the ground. Even
        // with the override off, free-scroll persists until the bottom is
        // reached.
        float cameraY = scroll.getCameraY();
        for (int tick = 0; tick < 200 && cameraY > BOTTOM + TOLERANCE; tick++) {
            cameraY = scroll.update(BOTTOM, false); // player back near the bottom
        }

        // Verify — the camera settles exactly at the bottom and stays there.
        assertThat(cameraY).as("camera eases back to the bottom").isCloseTo(BOTTOM, within(TOLERANCE));
        assertThat(scroll.update(6f, false)).as("and re-locks at the bottom").isCloseTo(BOTTOM, within(TOLERANCE));
    }

    @Test
    @DisplayName("Downward return is not capped to 3 px/frame")
    void downwardReturnIsNotRateCapped() {
        // Prepare — lift the camera high via flight.
        final LevelSceneVerticalScroll scroll = scrollForRows(ROWS);
        for (int tick = 0; tick < 30; tick++) {
            scroll.update(20f, true);
        }
        final float raised = scroll.getCameraY();

        // Execute — a single tick with the player at the bottom.
        final float afterOneTick = scroll.update(BOTTOM, false);

        // Verify — the drop far exceeds the 3px/frame upward cap.
        assertThat(raised - afterOneTick)
            .as("downward correction is unclamped")
            .isGreaterThan(MAX_UP_PER_TICK * 2);
    }

    @Test
    @DisplayName("A level no taller than the viewport locks the camera to its centre")
    void shortLevelLocksToCentre() {
        // Prepare — 10-tile level with a 12-tile view (2 * HALF_VIEW).
        final int shortRows = 10;
        final LevelSceneVerticalScroll scroll = scrollForRows(shortRows);
        final float centre = shortRows / 2.0f;

        // Execute & Verify — neither flight nor jumps move the locked centre.
        assertThat(scroll.update(9f, true)).isCloseTo(centre, within(TOLERANCE));
        assertThat(scroll.update(2f, false)).isCloseTo(centre, within(TOLERANCE));
    }

    @Test
    @DisplayName("Snapping puts the camera straight at the wanted centre, with nothing to ease in from")
    void snapToSetsAllThreeValues() {
        // Prepare
        final LevelSceneVerticalScroll scroll = scrollForRows(ROWS);

        // Execute - the player's top 2.5 above the centre, inside the band
        final float cameraY = scroll.snapTo(10f, 12.5f);

        // Verify
        assertThat(cameraY).isCloseTo(10f, within(TOLERANCE));
        assertThat(scroll.getCameraY()).isCloseTo(10f, within(TOLERANCE));
        assertThat(scroll.getPreviousCameraY()).isCloseTo(10f, within(TOLERANCE));
        assertThat(scroll.getInterpolatedCameraY()).isCloseTo(10f, within(TOLERANCE));
        assertThat(scroll.interpolate(0.5)).as("No easing between ticks").isCloseTo(10f, within(TOLERANCE));
        assertThat(scroll.update(12.5f, false))
            .as("Above the bottom, the scroll is free and the player in the band holds it")
            .isCloseTo(10f, within(TOLERANCE));
    }

    @Test
    @DisplayName("Snapping keeps the camera inside the level at both ends")
    void snapToClampsToTheLevel() {
        // Prepare
        final LevelSceneVerticalScroll scroll = scrollForRows(ROWS);

        // Execute & Verify
        assertThat(scroll.snapTo(19f, 21.5f)).as("Top").isCloseTo(ROWS - HALF_VIEW, within(TOLERANCE));
        assertThat(scroll.snapTo(2f, 4.5f)).as("Bottom").isCloseTo(BOTTOM, within(TOLERANCE));
        assertThat(scroll.update(4.5f, false)).as("Locked at the bottom again").isCloseTo(BOTTOM, within(TOLERANCE));
    }

    @Test
    @DisplayName("Snapping moves the centre just enough to keep the player inside the band, so the next tick holds")
    void snapToKeepsThePlayerInTheBand() {
        // Prepare
        final LevelSceneVerticalScroll low = scrollForRows(ROWS);
        final LevelSceneVerticalScroll high = scrollForRows(ROWS);

        // Execute - a player level with the wanted centre, and one 5 above it
        final float belowBand = low.snapTo(10f, 10f);
        final float aboveBand = high.snapTo(10f, 15f);

        // Verify
        assertThat(belowBand).as("Player 1.6 above the centre").isCloseTo(8.4f, within(TOLERANCE));
        assertThat(low.update(10f, false)).isCloseTo(8.4f, within(TOLERANCE));
        assertThat(aboveBand).as("Player 3.6 above the centre").isCloseTo(11.4f, within(TOLERANCE));
        assertThat(high.update(15f, false)).isCloseTo(11.4f, within(TOLERANCE));
    }

    @Test
    @DisplayName("Holding after a scrolling tick leaves nothing to ease across, so the camera rests between frames")
    void holdingLeavesTheCameraAtRest() {
        // Prepare - two flying ticks, so the last one moved the camera up by the cap
        final LevelSceneVerticalScroll scroll = scrollForRows(ROWS);
        scroll.update(15f, true);
        final float cameraY = scroll.update(15f, true);
        assertThat(scroll.interpolate(0.5))
            .as("Between two scrolling ticks the camera eases")
            .isCloseTo(cameraY - MAX_UP_PER_TICK / 2, within(TOLERANCE));

        // Execute - a tick that does not scroll, as a pause
        scroll.hold();

        // Verify
        for (final double alpha : new double[] {0, 0.25, 0.5, 0.75, 1}) {
            assertThat(scroll.interpolate(alpha)).as("Alpha %s", alpha).isCloseTo(cameraY, within(TOLERANCE));
        }
        assertThat(scroll.getCameraY()).as("The camera itself does not move").isCloseTo(cameraY, within(TOLERANCE));
    }

    @Test
    @DisplayName("A rendering starter starts the view with its bottom row on the starter's row")
    void aRenderingStarterSetsTheStartingView() {
        // Prepare - 20 rows, the starter on row 14: the 12-row view spans rows 3 to 14
        final LevelSceneVerticalScroll scroll = scroll(BOTTOM_LOCKED, 14);

        // Execute & Verify
        assertThat(scroll.getViewTop()).isEqualTo(3 * 16);
        assertThat(scroll.interpolate(0.5)).as("Nothing to ease from").isCloseTo(scroll.getCameraY(),
            within(TOLERANCE));
    }

    @Test
    @DisplayName("Bottom-locked and started above the bottom, the view follows the player down and locks there")
    void aViewStartedAboveTheBottomEasesDown() {
        // Prepare
        final LevelSceneVerticalScroll scroll = scroll(BOTTOM_LOCKED, 14);

        // Execute
        for (int tick = 0; tick < 100; tick++) {
            scroll.update(6f, false);
        }
        scroll.update(15f, false);

        // Verify
        assertThat(scroll.getViewTop()).as("Locked at the bottom once there").isEqualTo(128);
    }

    @Test
    @DisplayName("A rendering starter too high for a whole view starts it at the level's top")
    void aRenderingStarterIsKeptInsideTheLevel() {
        // Execute & Verify
        assertThat(scroll(BOTTOM_LOCKED, 2).getViewTop()).as("The level's top").isZero();
        assertThat(scroll(BOTTOM_LOCKED, 19).getViewTop()).as("The bottom row").isEqualTo(128);
    }

    @Test
    @DisplayName("Free, a player walking up a hill pulls the view up, 3 px a frame at most")
    void aFreeScrollFollowsAWalkingPlayerUp() {
        // Prepare
        final LevelSceneVerticalScroll scroll = scroll(FREE, null);

        // Execute & Verify
        float previous = BOTTOM;
        for (int tick = 0; tick < 4; tick++) {
            final float cameraY = scroll.update(15f, false);
            assertThat(cameraY).as("Tick %d", tick).isCloseTo(previous + MAX_UP_PER_TICK, within(TOLERANCE));
            previous = cameraY;
        }
    }

    @Test
    @DisplayName("Free, the view back at the bottom still follows the player up again")
    void aFreeScrollNeverLocksAtTheBottom() {
        // Prepare - up, then back down to the bottom
        final LevelSceneVerticalScroll scroll = scroll(FREE, null);
        for (int tick = 0; tick < 20; tick++) {
            scroll.update(15f, false);
        }
        for (int tick = 0; tick < 200; tick++) {
            scroll.update(BOTTOM, false);
        }
        assertThat(scroll.getCameraY()).as("Back at the bottom").isCloseTo(BOTTOM, within(TOLERANCE));

        // Execute
        final float cameraY = scroll.update(15f, false);

        // Verify
        assertThat(cameraY).isCloseTo(BOTTOM + MAX_UP_PER_TICK, within(TOLERANCE));
    }

    @Test
    @DisplayName("A scene without a vertical scroll mode scrolls freely")
    void noModeIsFree() {
        // Prepare
        final LevelSceneVerticalScroll scroll = scroll(null, null);

        // Execute
        final float cameraY = scroll.update(15f, false);

        // Verify
        assertThat(cameraY).isCloseTo(BOTTOM + MAX_UP_PER_TICK, within(TOLERANCE));
    }

    @ParameterizedTest
    @ValueSource(ints = {14, 19})
    @DisplayName("Locked, the view holds where it started, whether the player walks, falls or flies")
    void aLockedViewHoldsTheStartingView(final int starterRow) {
        // Prepare
        final LevelSceneVerticalScroll scroll = scroll(LOCKED, starterRow);
        final int start = scroll.getViewTop();

        // Execute & Verify
        for (final float playerY : new float[] {19f, 15f, 6f, 2f}) {
            for (int tick = 0; tick < 50; tick++) {
                scroll.update(playerY, true);
                assertThat(scroll.getViewTop()).as("Player at %s", playerY).isEqualTo(start);
            }
        }
    }

    private LevelSceneVerticalScroll scroll(final VerticalScrollMode mode, final Integer renderingStarterRow) {
        final LevelScene levelScene = mock(LevelScene.class);
        when(levelScene.getDimensions()).thenReturn(new LevelSceneDimensions(100, ROWS));
        when(levelScene.getVerticalScrollMode()).thenReturn(mode);
        if (renderingStarterRow != null) {
            when(levelScene.getRenderingStarter()).thenReturn(of(0, renderingStarterRow));
        }
        return new LevelSceneVerticalScroll(levelScene);
    }
}