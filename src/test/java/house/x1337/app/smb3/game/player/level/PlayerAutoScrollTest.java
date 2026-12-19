package house.x1337.app.smb3.game.player.level;

import com.jme3.scene.Node;
import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.enumeration.PlayerMovement;
import house.x1337.app.smb3.game.camera.LevelSceneAutoScroll;
import house.x1337.app.smb3.game.camera.LevelSceneVerticalScroll;
import house.x1337.app.smb3.game.collision.StaticEnvironmentCollisionGrid;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.engine.fade.FadingEngine;
import house.x1337.app.smb3.game.level.scene.LevelScene;
import house.x1337.app.smb3.game.player.PlayerData;
import house.x1337.app.smb3.game.sound.SoundPlayer;
import house.x1337.app.smb3.game.time.PowerSwitchTimeWindow;
import house.x1337.app.smb3.jme3.core.CameraState;
import house.x1337.app.smb3.model.game.LevelSceneDimensions;
import house.x1337.app.smb3.model.game.player.PlayerPosition;
import house.x1337.app.smb3.model.game.player.PlayerRuntimeState;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleSupplier;

import static house.x1337.app.smb3.enumeration.PlayerDeathKind.FELL_OFF;
import static house.x1337.app.smb3.enumeration.PlayerDeathKind.NONE;
import static house.x1337.app.smb3.enumeration.PlayerDeathKind.THROE;
import static house.x1337.app.smb3.enumeration.PlayerMode.RACCOON;
import static house.x1337.app.smb3.enumeration.PlayerMode.SHRUNK;
import static house.x1337.app.smb3.enumeration.PlayerMovement.JUMPING;
import static house.x1337.app.smb3.enumeration.PlayerMovement.SKIDDING;
import static house.x1337.app.smb3.enumeration.PlayerMovement.STILL;
import static house.x1337.app.smb3.enumeration.PlayerMovement.WALKING;
import static house.x1337.app.smb3.enumeration.ScrollMode.X_AXIS_AUTO_NORMAL;
import static house.x1337.app.smb3.input.PlayerInputHandler.HANDLER_LEFT;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * The player in a scene whose camera scrolls by itself: kept inside the view, squeezed to death between a moving edge
 * and the terrain, carried along with the view's vertical moves while airborne, and dead on falling below the view.
 *
 * <p>The view is 256 px wide, from X 100 to 356 after this tick, and its top is at line 100.
 */
class PlayerAutoScrollTest {
    private static final double TOLERANCE = 1e-9;
    private static final int LEFT = 100;
    private static final int TOP = 100;
    private static final int VIEW_WIDTH = 256;

    private final LevelSceneAutoScroll autoScroll = mock(LevelSceneAutoScroll.class);
    private final StaticEnvironmentCollisionGrid collisionGrid = mock(StaticEnvironmentCollisionGrid.class);
    private final CameraState cameraState = mock(CameraState.class);
    private GameEngine gameEngine;
    private MockedStatic<StaticBeanFactory> staticBeanFactory;

    @BeforeEach
    void prepare() {
        final LevelScene levelScene = mock(LevelScene.class);
        when(levelScene.getSpawnPoint()).thenReturn(of(0, 0));
        when(levelScene.getDimensions()).thenReturn(new LevelSceneDimensions(40, 20));
        when(levelScene.getScrollMode()).thenReturn(X_AXIS_AUTO_NORMAL);
        gameEngine = mock(GameEngine.class);
        when(gameEngine.getSoundPlayer()).thenAnswer(invocation -> StaticBeanFactory.getBean(SoundPlayer.class));
        when(gameEngine.getLevelScene()).thenReturn(levelScene);
        when(gameEngine.getCameraState()).thenReturn(cameraState);
        when(gameEngine.getFadingEngine()).thenReturn(new FadingEngine());
        when(gameEngine.getRootNode()).thenReturn(new Node("Root"));
        when(gameEngine.getCollisionGrid()).thenReturn(collisionGrid);
        when(collisionGrid.getPowerSwitchTimeWindow()).thenReturn(new PowerSwitchTimeWindow());
        viewAt(LEFT, LEFT, TOP, TOP);

        staticBeanFactory = mockStatic(StaticBeanFactory.class, invocation -> {
            final Class<?> type = invocation.getArgument(0);
            if (type == LevelSceneAutoScroll.class) {
                return autoScroll;
            }
            return type == PlayerRuntimeState.class ? new PlayerRuntimeState() : mock(type);
        });
    }

    @AfterEach
    void tearDown() {
        staticBeanFactory.close();
    }

    @Test
    @DisplayName("A camera timeline drives both camera axes from its auto-scroll")
    void theAutoScrollDrivesTheCamera() {
        // Prepare
        final LevelScenePlayer player = player(10);
        when(autoScroll.drivesTheVerticalAxis()).thenReturn(true);
        when(autoScroll.getInterpolatedCameraX()).thenReturn(9f);
        when(autoScroll.getInterpolatedCameraY()).thenReturn(7f);

        // Execute
        player.updateInCameraState(cameraState);

        // Verify
        final ArgumentCaptor<DoubleSupplier> horizontal = ArgumentCaptor.forClass(DoubleSupplier.class);
        final ArgumentCaptor<DoubleSupplier> vertical = ArgumentCaptor.forClass(DoubleSupplier.class);
        verify(cameraState).setHorizontalScrollProvider(horizontal.capture());
        verify(cameraState).setVerticalScrollProvider(vertical.capture());
        assertThat(player.getAutoScroll()).isSameAs(autoScroll);
        assertThat(horizontal.getValue().getAsDouble()).isCloseTo(9, within(TOLERANCE));
        assertThat(vertical.getValue().getAsDouble()).isCloseTo(7, within(TOLERANCE));
    }

    @Test
    @DisplayName("A horizontal auto-scroll drives camera X, and the player's vertical scroll drives camera Y")
    void aHorizontalAutoScrollLeavesYToThePlayer() {
        // Prepare
        final LevelScenePlayer player = player(10);
        when(autoScroll.getInterpolatedCameraX()).thenReturn(9f);
        when(autoScroll.getInterpolatedCameraY()).thenReturn(7f);
        when(player.getVerticalScroll().getInterpolatedCameraY()).thenReturn(5f);

        // Execute
        player.updateInCameraState(cameraState);

        // Verify
        final ArgumentCaptor<DoubleSupplier> horizontal = ArgumentCaptor.forClass(DoubleSupplier.class);
        final ArgumentCaptor<DoubleSupplier> vertical = ArgumentCaptor.forClass(DoubleSupplier.class);
        verify(cameraState).setHorizontalScrollProvider(horizontal.capture());
        verify(cameraState).setVerticalScrollProvider(vertical.capture());
        assertThat(horizontal.getValue().getAsDouble()).isCloseTo(9, within(TOLERANCE));
        assertThat(vertical.getValue().getAsDouble()).isCloseTo(5, within(TOLERANCE));
    }

    @Test
    @DisplayName("A player-driven scene clears the horizontal provider and follows the player as before")
    void aPlayerDrivenSceneHasNoAutoScroll() {
        // Prepare
        when(gameEngine.getLevelScene().getScrollMode()).thenReturn(null);
        final LevelScenePlayer player = player(10);

        // Execute
        player.updateInCameraState(cameraState);

        // Verify
        assertThat(player.getAutoScroll()).isNull();
        verify(cameraState).setHorizontalScrollProvider(isNull());
        verify(cameraState).setTarget(player.getNode());
    }

    @Test
    @DisplayName("The view moves on only on ticks that run the player's physics, never while gameplay is halted")
    void theViewHoldsWhileGameplayIsHalted() {
        // Prepare
        final LevelScenePlayer player = player(200);
        when(gameEngine.isGameplayHalted()).thenReturn(true);

        // Execute
        player.updateFrame();

        // Verify
        verify(autoScroll).hold();
        verify(autoScroll, never()).tick();

        // Execute & Verify
        when(gameEngine.isGameplayHalted()).thenReturn(false);
        player.updateFrame();
        verify(autoScroll).tick();
    }

    @ParameterizedTest
    @CsvSource({
        "108, -1.5, 108, -0.5, 8",
        "108.9, -2.0, 108, -1.0, 8",
        "109, -1.0, 109, -1.0, 9",
        "332, 1.75, 332, 0.75, 232",
        "331.5, 1.0, 331.5, 1.0, 231",
        "100, 0.5, 100, 0.5, 0",
        "340, -1.0, 340, -1.0, 240"
    })
    @DisplayName("The side the player moves into stops its box 8 px in from the edge, keeping only its speed below a "
        + "pixel a tick")
    void theSideItMovesIntoStopsThePlayer(
        final double x,
        final double dx,
        final double expectedX,
        final double expectedDX,
        final int expectedViewX
    ) {
        // Prepare
        final LevelScenePlayer player = player(x);
        player.getPosition().setDX(dx);

        // Execute
        final int viewX = player.confineToTheView();

        // Verify
        assertThat(player.getPosition().getX()).as("X").isCloseTo(expectedX, within(TOLERANCE));
        assertThat(player.getPosition().getDX()).as("DX").isCloseTo(expectedDX, within(TOLERANCE));
        assertThat(viewX).as("X in the view").isEqualTo(expectedViewX);
    }

    @Test
    @DisplayName("Held back by a wall past the view's left side, the player dies at once, star or not")
    void theLeftSideSqueezesThePlayer() {
        // Prepare
        final LevelScenePlayer player = player(LEFT);
        player.setMode(RACCOON);
        player.getRuntimeState().startStarInvincibility();
        player.getRuntimeState().setHurtInvincibilityCounter(50);
        terrainPushesBy(-1);

        // Execute
        player.updateFrame();

        // Verify
        assertThat(player.getRuntimeState().getDeathKind()).isEqualTo(THROE);
    }

    @Test
    @DisplayName("Held back by a wall past the view's right side, the player dies at once")
    void theRightSideSqueezesThePlayer() {
        // Prepare
        final LevelScenePlayer player = player(LEFT + VIEW_WIDTH - 16);
        terrainPushesBy(9);

        // Execute
        player.updateFrame();

        // Verify
        assertThat(player.getRuntimeState().getDeathKind()).isEqualTo(THROE);
    }

    @Test
    @DisplayName("Held back by a wall inside the view, nobody is squeezed")
    void insideTheViewNobodyIsSqueezed() {
        // Prepare
        final LevelScenePlayer player = player(LEFT + 16);
        terrainPushesBy(-1);

        // Execute
        player.updateFrame();

        // Verify
        assertThat(player.getRuntimeState().getDeathKind()).isEqualTo(NONE);
    }

    @Test
    @DisplayName("Under a camera timeline an airborne player moves with the view's vertical move; a grounded one does not")
    void anAirbornePlayerFollowsTheView() {
        // Prepare - the view's top moved up from 104 to 100
        viewAt(LEFT, LEFT, TOP, TOP + 4);
        when(autoScroll.drivesTheVerticalAxis()).thenReturn(true);
        final LevelScenePlayer airborne = player(200);
        airborne.getRuntimeState().setTo(JUMPING);
        airborne.getPosition().setDY(0);
        final LevelScenePlayer grounded = player(200);
        final double startY = airborne.getPosition().getY();

        // Execute
        airborne.updateFrame();
        grounded.updateFrame();

        // Verify
        assertThat(airborne.getPosition().getY()).isCloseTo(startY - 4, within(TOLERANCE));
        assertThat(grounded.getPosition().getY()).isCloseTo(startY, within(TOLERANCE));
    }

    @Test
    @DisplayName("Under a horizontal auto-scroll the view follows the player vertically, never the other way round")
    void aHorizontalAutoScrollDoesNotCarryThePlayer() {
        // Prepare - the view's top moved up from 104 to 100
        viewAt(LEFT, LEFT, TOP, TOP + 4);
        final LevelScenePlayer airborne = player(200);
        airborne.getRuntimeState().setTo(JUMPING);
        airborne.getPosition().setDY(0);
        final double startY = airborne.getPosition().getY();

        // Execute
        airborne.updateFrame();

        // Verify
        assertThat(airborne.getPosition().getY()).isCloseTo(startY, within(TOLERANCE));
    }

    @ParameterizedTest
    @CsvSource({"291.9, false", "292, true", "-100, false", "-500, false"})
    @DisplayName("The player falls to death once its top reaches the view's bottom, never for being above the view")
    void thePitIsTheViewsBottom(final double y, final boolean dead) {
        // Prepare - the view's bottom is at line 292
        when(autoScroll.getBottom()).thenReturn(292);
        final LevelScenePlayer player = player(200);
        player.getPosition().setY(y);

        // Execute
        player.updateFrame();

        // Verify
        assertThat(player.getRuntimeState().getDeathKind()).isEqualTo(dead ? FELL_OFF : NONE);
        verify(cameraState, never()).isBelowVisibleBottom(any());
    }

    @ParameterizedTest
    @CsvSource({
        "7, 0, 0.5, 201",
        "7, 0.25, 0.5, 201",
        "7, 0.5, 0.5, 201",
        "8, -0.25, 0.5, 201",
        "9, -0.25, -0.25, 200",
        "224, 1.5, 0.5, 201",
        "230, 0.25, 0.25, 201",
        "100, 0, 0, 200"
    })
    @DisplayName("Against the left side a slower player gets the view's speed, against the right side a faster one, "
        + "and a player moving the view's way is carried by its step")
    void theViewPushesThePlayerAtItsSides(
        final int viewX,
        final double dx,
        final double expectedDX,
        final double expectedX
    ) {
        // Prepare - the view moves right at half a pixel a tick, by a pixel this tick
        viewMovesAt(8, 1);
        final LevelScenePlayer player = player(200);
        player.getPosition().setDX(dx);

        // Execute
        player.advanceAutoScroll(viewX);

        // Verify
        assertThat(player.getPosition().getDX()).as("DX").isCloseTo(expectedDX, within(TOLERANCE));
        assertThat(player.getPosition().getX()).as("X").isCloseTo(expectedX, within(TOLERANCE));
    }

    @ParameterizedTest
    @CsvSource({"1.0, 2, 202", "-1.0, 2, 200", "0, 2, 200", "1.0, 0, 200"})
    @DisplayName("A player moving the view's way is carried by the view's whole-pixel step; any other is not")
    void aPlayerMovingTheViewsWayIsCarried(final double dx, final int step, final double expectedX) {
        // Prepare
        viewMovesAt(8, step);
        final LevelScenePlayer player = player(200);
        player.getPosition().setDX(dx);

        // Execute
        player.advanceAutoScroll(100);

        // Verify
        assertThat(player.getPosition().getX()).isCloseTo(expectedX, within(TOLERANCE));
    }

    @Test
    @DisplayName("A still player the view's left side catches walks along with it, tick after tick")
    void aPushedPlayerWalksContinuously() {
        // Prepare
        final LevelScenePlayer player = player(16);
        player.setAutoScroll(realAutoScroll());
        for (int tick = 0; tick < 100; tick++) {
            player.updateFrame();
        }

        // Execute
        final List<PlayerMovement> movements = new ArrayList<>();
        for (int tick = 0; tick < 200; tick++) {
            player.updateFrame();
            movements.add(player.getRuntimeState().getMovement());
        }

        // Verify
        assertThat(movements).containsOnly(WALKING);
    }

    @ParameterizedTest
    @CsvSource({"40, false", "8, true"})
    @DisplayName("Pressing against the view as its left side pushes, the player skids for as long as it presses")
    void pressingAgainstThePushSkids(final double startX, final boolean pushedFirst) {
        // Prepare - walked into the side, or pushed along standing still, then pressing left
        final LevelScenePlayer player = player(startX);
        player.setAutoScroll(realAutoScroll());
        when(player.getInputHandler().isActive(HANDLER_LEFT)).thenReturn(!pushedFirst);
        for (int tick = 0; tick < 100; tick++) {
            player.updateFrame();
        }
        when(player.getInputHandler().isActive(HANDLER_LEFT)).thenReturn(true);
        for (int tick = 0; tick < 10; tick++) {
            player.updateFrame();
        }

        // Execute
        final List<PlayerMovement> movements = new ArrayList<>();
        final List<Double> viewXs = new ArrayList<>();
        for (int tick = 0; tick < 200; tick++) {
            player.updateFrame();
            movements.add(player.getRuntimeState().getMovement());
            viewXs.add(player.getPosition().getX() - player.getAutoScroll().getLeft());
        }

        // Verify
        assertThat(movements).containsOnly(SKIDDING);
        assertThat(viewXs).allSatisfy(viewX -> assertThat(viewX).isBetween(7.0, 9.0));
    }

    @Test
    @DisplayName("Touching a side of a view that does not move, a still player stands still")
    void aStillViewPushesNobody() {
        // Prepare
        viewMovesAt(0, 0);
        final LevelScenePlayer player = player(LEFT + 8);

        // Execute
        for (int tick = 0; tick < 10; tick++) {
            player.updateFrame();
        }

        // Verify
        assertThat(player.getRuntimeState().getMovement()).isEqualTo(STILL);
        assertThat(player.getPosition().getDX()).isZero();
    }

    private void viewMovesAt(final int velocity16, final int step) {
        when(autoScroll.getHorizontalVelocity16()).thenReturn(velocity16);
        when(autoScroll.getHorizontalStep()).thenReturn(step);
    }

    private void viewAt(final int left, final int previousLeft, final int top, final int previousTop) {
        when(autoScroll.getViewWidthPixels()).thenReturn(VIEW_WIDTH);
        when(autoScroll.getLeft()).thenReturn(left);
        when(autoScroll.getPreviousLeft()).thenReturn(previousLeft);
        when(autoScroll.getRight()).thenReturn(left + VIEW_WIDTH);
        when(autoScroll.getTop()).thenReturn(top);
        when(autoScroll.getPreviousTop()).thenReturn(previousTop);
        when(autoScroll.getBottom()).thenReturn(top + 192);
    }

    private void terrainPushesBy(final double pixels) {
        doAnswer(invocation -> {
            final PlayerPosition position = invocation.<LevelScenePlayer>getArgument(0).getPosition();
            position.setX(position.getX() + pixels);
            return true;
        }).when(collisionGrid).handleCollision(any(), anyBoolean());
    }

    private LevelSceneAutoScroll realAutoScroll() {
        final LevelScene levelScene = gameEngine.getLevelScene();
        when(cameraState.getViewWidthPixels()).thenReturn(VIEW_WIDTH);
        when(levelScene.getDimensions()).thenReturn(new LevelSceneDimensions(400, 20));
        return new LevelSceneAutoScroll(levelScene, cameraState, new LevelSceneVerticalScroll(levelScene));
    }

    private LevelScenePlayer player(final double x) {
        final LevelScenePlayer player = new LevelScenePlayer(gameEngine, new PlayerData());
        player.setMode(SHRUNK);
        player.getPosition().setX(x);
        player.getPosition().setY(200);
        player.getPosition().snapshotPrevious();
        return player;
    }
}
