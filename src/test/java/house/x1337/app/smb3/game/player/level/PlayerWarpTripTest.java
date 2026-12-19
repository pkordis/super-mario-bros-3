package house.x1337.app.smb3.game.player.level;

import com.jme3.scene.Node;
import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.enumeration.PlayerMode;
import house.x1337.app.smb3.game.camera.LevelSceneAutoScroll;
import house.x1337.app.smb3.game.camera.LevelSceneVerticalScroll;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.engine.fade.FadingEngine;
import house.x1337.app.smb3.game.level.scene.LevelScene;
import house.x1337.app.smb3.game.object.level.CarriableLevelObject;
import house.x1337.app.smb3.game.player.PlayerData;
import house.x1337.app.smb3.game.sound.SoundPlayer;
import house.x1337.app.smb3.input.PlayerInputHandler;
import house.x1337.app.smb3.jme3.core.CameraState;
import house.x1337.app.smb3.model.event.GameEvent;
import house.x1337.app.smb3.model.event.PortalTransitRequestedEvent;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.LevelSceneDimensions;
import house.x1337.app.smb3.model.game.player.PlayerPosition;
import house.x1337.app.smb3.model.game.player.PlayerRuntimeState;
import house.x1337.app.smb3.model.game.portal.Portal;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.ArrayList;
import java.util.List;

import static house.x1337.app.smb3.enumeration.PipeEntryDirection.DOWN;
import static house.x1337.app.smb3.enumeration.PlayerMode.NORMAL;
import static house.x1337.app.smb3.enumeration.PlayerMode.RACCOON;
import static house.x1337.app.smb3.enumeration.PlayerMovement.FALLING;
import static house.x1337.app.smb3.enumeration.PlayerVisibility.BACKGROUND;
import static house.x1337.app.smb3.enumeration.PlayerVisibility.FOREGROUND;
import static house.x1337.app.smb3.enumeration.PortalType.IN_AND_OUT;
import static house.x1337.app.smb3.enumeration.PortalType.OUT;
import static house.x1337.app.smb3.enumeration.SoundEffect.VINE;
import static house.x1337.app.smb3.enumeration.VirtualObjectType.PORTAL_HORIZONTAL;
import static house.x1337.app.smb3.enumeration.VirtualObjectType.PORTAL_WARP;
import static house.x1337.app.smb3.game.engine.fade.FadeProfile.STANDARD;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyFloat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * The warp note block's trip as the player lives it: the forced ascent out of the top of the view, the one transit
 * request, and the soft rise out of the ground below the arrival portal once the screen has faded in.
 *
 * <p>The scene is 16 columns by 30 rows. The warp note block is at column 5, row 20, with its warp portal on the same
 * cell; the arrival portal is at column 7, row 6. The view's top is at line 200.
 */
class PlayerWarpTripTest {
    private static final double TOLERANCE = 1e-9;
    private static final int ROWS = 30;
    private static final int COLUMNS = 16;
    private static final int VIEW_TOP = 200;
    private static final Coordinates BLOCK_CELL = of(5, 20);
    private static final double START_Y = 16 * 20 - 36;
    private static final int RISE_TICKS = 47;

    private final Portal warpPortal = Portal.builder()
        .type(IN_AND_OUT)
        .virtualObjectType(PORTAL_WARP)
        .coordinates(BLOCK_CELL)
        .build();
    private final Portal arrivalPortal = Portal.builder()
        .type(OUT)
        .virtualObjectType(PORTAL_WARP)
        .coordinates(of(7, 6))
        .build();
    private final List<Portal> portals = new ArrayList<>();
    private final List<GameEvent> published = new ArrayList<>();
    private final FadingEngine fadingEngine = new FadingEngine();
    private final SoundPlayer soundPlayer = mock(SoundPlayer.class);
    private final CameraState cameraState = mock(CameraState.class);
    private GameEngine gameEngine;
    private MockedStatic<StaticBeanFactory> staticBeanFactory;

    @BeforeEach
    void prepare() {
        portals.add(warpPortal);
        final LevelScene levelScene = mock(LevelScene.class);
        when(levelScene.getSpawnPoint()).thenReturn(of(0, 0));
        when(levelScene.getDimensions()).thenReturn(new LevelSceneDimensions(COLUMNS, ROWS));
        when(levelScene.getPortals()).thenReturn(portals);
        gameEngine = mock(GameEngine.class);
        when(gameEngine.getSoundPlayer()).thenReturn(soundPlayer);
        when(gameEngine.getLevelScene()).thenReturn(levelScene);
        when(gameEngine.getCameraState()).thenReturn(cameraState);
        when(gameEngine.getFadingEngine()).thenReturn(fadingEngine);
        when(gameEngine.getRootNode()).thenReturn(new Node("Root"));
        doAnswer(invocation -> published.add(invocation.getArgument(0))).when(gameEngine).publish(any());

        staticBeanFactory = mockStatic(StaticBeanFactory.class, invocation -> {
            final Class<?> type = invocation.getArgument(0);
            if (type == SoundPlayer.class) {
                return soundPlayer;
            }
            if (type == LevelSceneVerticalScroll.class) {
                final LevelSceneVerticalScroll verticalScroll = mock(LevelSceneVerticalScroll.class);
                when(verticalScroll.getViewTop()).thenReturn(VIEW_TOP);
                return verticalScroll;
            }
            return type == PlayerRuntimeState.class ? new PlayerRuntimeState() : mock(type);
        });
    }

    @AfterEach
    void tearDown() {
        staticBeanFactory.close();
    }

    @Test
    @DisplayName("The ascent starts with the vine sound, no X velocity and -127/16 px a tick")
    void theAscentStarts() {
        // Prepare
        final LevelScenePlayer player = player(NORMAL);
        player.getPosition().setDX(2.5);

        // Execute
        player.beginWarpAscent(BLOCK_CELL);

        // Verify
        assertThat(player.getRuntimeState().isWarpAscending()).isTrue();
        assertThat(player.getRuntimeState().getWarpPortal()).isSameAs(warpPortal);
        assertThat(player.getRuntimeState().isInAir()).isTrue();
        assertThat(player.getPosition().getDX()).isZero();
        assertThat(player.getPosition().getDY()).isCloseTo(-127.0 / 16, within(TOLERANCE));
        verify(soundPlayer).play(VINE);
        assertThat(player.isHaltingGameplay()).as("Gameplay goes on").isFalse();
        assertThat(player.isHurtable()).as("Hurtable").isFalse();
    }

    @Test
    @DisplayName("Each tick of the ascent rises one sixteenth slower, with no gravity, steering or input")
    void theAscentSlowsBySixteenths() {
        // Prepare - every button held and freshly pressed
        final LevelScenePlayer player = player(RACCOON);
        final PlayerInputHandler inputHandler = player.getInputHandler();
        when(inputHandler.isActive(anyString())).thenReturn(true);
        when(inputHandler.consumePress(anyString())).thenReturn(true);
        player.beginWarpAscent(BLOCK_CELL);

        // Execute & Verify
        for (int tick = 0; tick < 6; tick++) {
            final double before = player.getPosition().getY();
            player.updateFrame();
            assertThat(player.getPosition().getY() - before)
                .as("Rise on tick %d", tick + 1)
                .isCloseTo((-127.0 + tick) / 16, within(TOLERANCE));
            assertThat(player.getPosition().getDX()).as("No steering").isZero();
            assertThat(player.getRuntimeState().isDucking()).as("No ducking").isFalse();
            assertThat(player.getRuntimeState().getPlayerTailAttackCountdown()).as("No tail").isZero();
        }
        verify(inputHandler, never()).isActive(anyString());
    }

    @Test
    @DisplayName("A carried object is let go of when the ascent starts")
    void aCarriedObjectIsReleased() {
        // Prepare
        final LevelScenePlayer player = player(NORMAL);
        final CarriableLevelObject shell = mock(CarriableLevelObject.class);
        player.getRuntimeState().setCarriedObject(shell);

        // Execute
        player.beginWarpAscent(BLOCK_CELL);

        // Verify
        assertThat(player.getRuntimeState().isCarrying()).isFalse();
        verify(shell).onKicked(eq(player), anyBoolean());
    }

    @Test
    @DisplayName("The camera holds on both axes during the ascent, even with flight time left")
    void theCameraHoldsDuringTheAscent() {
        // Prepare
        final LevelScenePlayer player = player(RACCOON);
        player.getRuntimeState().setPlayerFlyTime(64);
        final LevelSceneAutoScroll autoScroll = mock(LevelSceneAutoScroll.class);
        player.beginWarpAscent(BLOCK_CELL);

        // Execute
        for (int tick = 0; tick < 5; tick++) {
            player.updateFrame();
        }
        player.setAutoScroll(autoScroll);
        for (int tick = 0; tick < 5; tick++) {
            player.updateFrame();
        }

        // Verify
        verify(cameraState).hold();
        verify(player.getVerticalScroll(), never()).update(anyFloat(), anyBoolean());
        verify(player.getVerticalScroll(), times(10)).hold();
        verify(autoScroll, never()).tick();
    }

    @Test
    @DisplayName("The trip is requested once, with the block's portal, when the feet pass the top of the view")
    void theTripIsRequestedOnceAboveTheView() {
        // Prepare
        final LevelScenePlayer player = player(NORMAL);
        player.beginWarpAscent(BLOCK_CELL);

        // Execute & Verify
        int ticks = 0;
        while (published.isEmpty()) {
            assertThat(player.getPosition().getY() + 32).as("Feet still in view").isGreaterThan(VIEW_TOP);
            player.updateFrame();
            ticks++;
            assertThat(ticks).as("Ticks").isLessThan(100);
        }
        assertThat(player.getPosition().getY() + 32).as("Feet above the view").isLessThanOrEqualTo(VIEW_TOP);
        final double stoppedAt = player.getPosition().getY();
        for (int tick = 0; tick < 10; tick++) {
            player.updateFrame();
        }
        assertThat(published).hasSize(1);
        assertThat(published.getFirst()).isInstanceOfSatisfying(
            PortalTransitRequestedEvent.class,
            request -> assertThat(request.getPortalId()).isEqualTo(warpPortal.getId())
        );
        assertThat(player.getPosition().getY()).as("Waits for the fade").isCloseTo(stoppedAt, within(TOLERANCE));
    }

    @Test
    @DisplayName("Without a warp portal on the block's cell the request carries no portal")
    void aMissingPortalIsRequestedWithoutAnId() {
        // Prepare - the only warp portal is elsewhere, and a pipe portal sits on the cell
        portals.clear();
        portals.add(Portal.builder()
            .type(IN_AND_OUT)
            .virtualObjectType(PORTAL_HORIZONTAL)
            .coordinates(BLOCK_CELL)
            .build());
        portals.add(arrivalPortal);
        final LevelScenePlayer player = player(NORMAL);
        player.beginWarpAscent(BLOCK_CELL);

        // Execute
        for (int tick = 0; tick < 100 && published.isEmpty(); tick++) {
            player.updateFrame();
        }

        // Verify
        assertThat(published).singleElement().isInstanceOfSatisfying(
            PortalTransitRequestedEvent.class,
            request -> assertThat(request.getPortalId()).isNull()
        );
    }

    @Test
    @DisplayName("The arrival puts the feet four cells below the portal, at rest, in front, with the camera on it")
    void theArrivalPlacesThePlayer() {
        // Prepare - the player arrives from a pipe, still in its entering state
        final LevelScenePlayer player = player(NORMAL);
        player.getRuntimeState().startEnteringPipe(arrivalPortal, DOWN);
        player.setVisibility(BACKGROUND);
        player.getPosition().setDX(1);

        // Execute
        player.beginWarpArrival(arrivalPortal);

        // Verify - the portal's cell spans X 112 to 128 and Y 96 to 112
        final PlayerPosition position = player.getPosition();
        assertThat(position.getX()).isCloseTo(112, within(TOLERANCE));
        assertThat(position.getY() + 32).as("Feet").isCloseTo(112 + 64, within(TOLERANCE));
        assertThat(position.getPrevY()).as("No easing from the old spot").isCloseTo(position.getY(), within(TOLERANCE));
        assertThat(position.getDX()).isZero();
        assertThat(player.getRuntimeState().isInPipe()).isFalse();
        assertThat(player.getRuntimeState().isWarpArriving()).isTrue();
        assertThat(player.getVisibility()).isEqualTo(FOREGROUND);
        verify(cameraState).setTarget(player.getNode());
        verify(player.getVerticalScroll()).snapTo(anyFloat(), anyFloat());
    }

    @Test
    @DisplayName("Once faded in, the player rises 70.5 px over 47 ticks, easing to rest inside the portal, then falls")
    void theArrivalRisesSoftlyAfterTheFadeIn() {
        // Prepare
        final LevelScenePlayer player = player(NORMAL);
        player.beginWarpArrival(arrivalPortal);
        final double startY = player.getPosition().getY();
        fadingEngine.fadeIn(STANDARD, null);

        // Execute & Verify - the engine ticks the fade before the players
        while (fadingEngine.isFading()) {
            fadingEngine.tick();
            if (fadingEngine.isHaltingGameplay()) {
                player.updateFrame();
                assertThat(player.getPosition().getY())
                    .as("Still during the fade")
                    .isCloseTo(startY, within(TOLERANCE));
            }
        }
        for (int tick = 0; tick < RISE_TICKS; tick++) {
            assertThat(player.isHurtable()).as("Hurtable on tick %d", tick + 1).isFalse();
            final double before = player.getPosition().getY();
            player.updateFrame();
            assertThat(player.getPosition().getY() - before)
                .as("Rise on tick %d", tick + 1)
                .isCloseTo((-47.0 + tick) / 16, within(TOLERANCE));
        }

        // Verify
        assertThat(startY - player.getPosition().getY()).isCloseTo(70.5, within(TOLERANCE));
        assertThat(player.getPosition().getY() + 32).as("Feet 6.5 px above the portal's bottom edge")
            .isCloseTo(112 - 6.5, within(TOLERANCE));
        assertThat(player.getRuntimeState().isWarping()).isFalse();
        assertThat(player.getRuntimeState().getMovement()).isEqualTo(FALLING);
        assertThat(player.getPosition().getDY()).isZero();
    }

    @Test
    @DisplayName("Under a camera timeline, the camera moves on during the rise and is not snapped")
    void theAutoScrollMovesOnDuringTheRise() {
        // Prepare
        final LevelScenePlayer player = player(NORMAL);
        final LevelSceneAutoScroll autoScroll = mock(LevelSceneAutoScroll.class);
        when(autoScroll.drivesTheVerticalAxis()).thenReturn(true);
        player.setAutoScroll(autoScroll);
        player.beginWarpArrival(arrivalPortal);

        // Execute
        for (int tick = 0; tick < RISE_TICKS; tick++) {
            player.updateFrame();
        }

        // Verify
        verify(autoScroll, times(RISE_TICKS)).tick();
        verify(player.getVerticalScroll(), never()).snapTo(anyFloat(), anyFloat());
    }

    @Test
    @DisplayName("Under a horizontal auto-scroll, the camera moves on during the rise and Y is snapped on the rise")
    void aHorizontalAutoScrollSnapsTheVerticalScroll() {
        // Prepare
        final LevelScenePlayer player = player(NORMAL);
        final LevelSceneAutoScroll autoScroll = mock(LevelSceneAutoScroll.class);
        player.setAutoScroll(autoScroll);

        // Execute
        player.beginWarpArrival(arrivalPortal);
        for (int tick = 0; tick < RISE_TICKS; tick++) {
            player.updateFrame();
        }

        // Verify
        verify(autoScroll, times(RISE_TICKS)).tick();
        verify(player.getVerticalScroll()).snapTo(anyFloat(), anyFloat());
    }

    private LevelScenePlayer player(final PlayerMode mode) {
        final LevelScenePlayer player = new LevelScenePlayer(gameEngine, new PlayerData());
        player.setMode(mode);
        player.getPosition().setX(BLOCK_CELL.x() * 16);
        player.getPosition().setY(START_Y);
        player.getPosition().snapshotPrevious();
        return player;
    }
}
