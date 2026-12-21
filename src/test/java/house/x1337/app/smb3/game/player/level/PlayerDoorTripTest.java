package house.x1337.app.smb3.game.player.level;

import com.jme3.scene.Node;
import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.enumeration.PlayerMode;
import house.x1337.app.smb3.enumeration.PortalType;
import house.x1337.app.smb3.enumeration.TileType;
import house.x1337.app.smb3.enumeration.VirtualObjectType;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.level.scene.LevelScene;
import house.x1337.app.smb3.game.level.scene.LevelScene.LevelSceneLayer;
import house.x1337.app.smb3.game.player.PlayerData;
import house.x1337.app.smb3.game.sound.SoundPlayer;
import house.x1337.app.smb3.jme3.core.CameraState;
import house.x1337.app.smb3.model.event.PortalTransitRequestedEvent;
import house.x1337.app.smb3.model.game.LevelSceneDimensions;
import house.x1337.app.smb3.model.game.player.PlayerRuntimeState;
import house.x1337.app.smb3.model.game.portal.Portal;
import house.x1337.app.smb3.model.ui.tile.Tile;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

import java.util.Arrays;
import java.util.List;

import static house.x1337.app.smb3.GameConstants.NULL_TILE;
import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.STATIC_ENVIRONMENT;
import static house.x1337.app.smb3.enumeration.PlayerMode.NORMAL;
import static house.x1337.app.smb3.enumeration.PlayerMovement.JUMPING;
import static house.x1337.app.smb3.enumeration.PlayerMovement.STILL;
import static house.x1337.app.smb3.enumeration.PortalType.IN;
import static house.x1337.app.smb3.enumeration.PortalType.OUT;
import static house.x1337.app.smb3.enumeration.VirtualObjectType.DOOR;
import static house.x1337.app.smb3.enumeration.VirtualObjectType.PORTAL_VERTICAL;
import static house.x1337.app.smb3.input.PlayerInputHandler.HANDLER_UP;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Going through door portals. The scene, 16 columns by 12 rows with the floor on row 11, has a door on column 6,
 * rows 9 and 10, so a player standing on the floor (Y 144) has the head probe in it for X 88 to 103.
 */
class PlayerDoorTripTest {
    private static final int ROWS = 12;
    private static final int COLUMNS = 16;
    private static final double ON_FLOOR_Y = 11 * 16 - 32;
    private static final double DOOR_X = 6 * 16;

    private final SoundPlayer soundPlayer = mock(SoundPlayer.class);
    private LevelScene levelScene;
    private GameEngine gameEngine;
    private MockedStatic<StaticBeanFactory> staticBeanFactory;

    @BeforeEach
    void prepare() {
        levelScene = mock(LevelScene.class);
        when(levelScene.getSpawnPoint()).thenReturn(of(0, 0));
        when(levelScene.getDimensions()).thenReturn(new LevelSceneDimensions(COLUMNS, ROWS));
        when(levelScene.getPortals()).thenReturn(List.of(door(IN)));
        when(levelScene.getLayersBottomToTop()).thenReturn(List.of(doorTilesLayer()));
        gameEngine = mock(GameEngine.class);
        when(gameEngine.getSoundPlayer()).thenReturn(soundPlayer);
        when(gameEngine.getLevelScene()).thenReturn(levelScene);
        when(gameEngine.getCameraState()).thenReturn(mock(CameraState.class));
        when(gameEngine.getRootNode()).thenReturn(new Node("Root"));
        staticBeanFactory = mockStatic(StaticBeanFactory.class, invocation -> {
            final Class<?> type = invocation.getArgument(0);
            if (type == SoundPlayer.class) {
                return soundPlayer;
            }
            return type == PlayerRuntimeState.class ? new PlayerRuntimeState() : mock(type);
        });
    }

    @AfterEach
    void tearDown() {
        staticBeanFactory.close();
    }

    @ParameterizedTest
    @EnumSource(value = PlayerMode.class, names = {"SHRUNK", "NORMAL", "RACCOON"})
    @DisplayName("Pressing Up on the floor enters the door only with the head inside its frame")
    void upEntersTheDoorAroundTheHead(final PlayerMode mode) {
        // Execute & Verify
        for (int x = 80; x <= 110; x++) {
            final LevelScenePlayer player = player(mode, x, ON_FLOOR_Y);
            pressUp(player);
            final boolean expected = x >= 88 && x <= 103;
            assertThat(player.enterDoorIfPossible()).as("X %d", x).isEqualTo(expected);
            assertThat(player.getRuntimeState().isEnteringDoor()).as("X %d", x).isEqualTo(expected);
        }
    }

    @Test
    @DisplayName("Going into a door stands the player in the doorway and asks for the trip to its partner")
    void enteringLinesThePlayerUpAndRequestsTheTrip() {
        // Prepare
        final LevelScenePlayer player = player(NORMAL, 90, ON_FLOOR_Y);
        player.getPosition().setDX(1.5);
        pressUp(player);

        // Execute
        player.enterDoorIfPossible();

        // Verify
        final ArgumentCaptor<PortalTransitRequestedEvent> event =
            ArgumentCaptor.forClass(PortalTransitRequestedEvent.class);
        verify(gameEngine).publish(event.capture());
        assertThat(event.getValue().getPortalId()).isEqualTo("door");
        assertThat(player.getPosition().getX()).isEqualTo(DOOR_X);
        assertThat(player.getPosition().getDX()).isZero();
        assertThat(player.isHurtable()).as("Safe while going through").isFalse();
    }

    @Test
    @DisplayName("A door is not entered in the air, on Up held from an earlier press, or through an OUT door")
    void doorsNeedAFreshPressOnTheGroundAndAWayIn() {
        // Prepare
        final LevelScenePlayer jumping = player(NORMAL, 96, ON_FLOOR_Y);
        jumping.getRuntimeState().setTo(JUMPING);
        pressUp(jumping);
        final LevelScenePlayer holding = player(NORMAL, 96, ON_FLOOR_Y);
        when(holding.getInputHandler().isActive(HANDLER_UP)).thenReturn(true);
        final LevelScenePlayer atAnExit = player(NORMAL, 96, ON_FLOOR_Y);
        pressUp(atAnExit);

        // Execute & Verify
        assertThat(jumping.enterDoorIfPossible()).isFalse();
        assertThat(holding.enterDoorIfPossible()).isFalse();
        when(levelScene.getPortals()).thenReturn(List.of(door(OUT)));
        assertThat(atAnExit.enterDoorIfPossible()).isFalse();
        verify(gameEngine, never()).publish(any());
    }

    @Test
    @DisplayName("A door portal with no door tiles painted under it does not open")
    void aPortalWithoutItsDoorDoesNotOpen() {
        // Prepare
        when(levelScene.getLayersBottomToTop()).thenReturn(List.of());
        final LevelScenePlayer player = player(NORMAL, 96, ON_FLOOR_Y);
        pressUp(player);

        // Execute & Verify
        assertThat(player.enterDoorIfPossible()).isFalse();
    }

    @Test
    @DisplayName("Up at a side pipe's portal is not a door")
    void otherPortalsAreNotDoors() {
        // Prepare
        when(levelScene.getPortals()).thenReturn(List.of(portal(IN, PORTAL_VERTICAL)));
        final LevelScenePlayer player = player(NORMAL, 96, ON_FLOOR_Y);
        pressUp(player);

        // Execute & Verify
        assertThat(player.enterDoorIfPossible()).isFalse();
    }

    @Test
    @DisplayName("Arriving at a door stands the player in it at rest, out of the door trip")
    void arrivingStandsThePlayerInTheDoor() {
        // Prepare
        final LevelScenePlayer player = player(NORMAL, 20, 40);
        player.getRuntimeState().setEnteredDoor(door(IN));
        player.getRuntimeState().setTo(JUMPING);
        player.getPosition().setDY(2);

        // Execute
        player.beginDoorArrival(door(OUT));

        // Verify
        assertThat(player.getPosition().getX()).isEqualTo(DOOR_X);
        assertThat(player.getPosition().getY()).isEqualTo(ON_FLOOR_Y);
        assertThat(player.getPosition().getDY()).isZero();
        assertThat(player.getRuntimeState().isInAir()).isFalse();
        assertThat(player.getRuntimeState().isEnteringDoor()).isFalse();
    }

    private LevelScenePlayer player(final PlayerMode mode, final double x, final double y) {
        final LevelScenePlayer player = new LevelScenePlayer(gameEngine, new PlayerData());
        player.setMode(mode);
        player.getPosition().setX(x);
        player.getPosition().setY(y);
        player.getPosition().snapshotPrevious();
        player.getRuntimeState().setTo(STILL);
        return player;
    }

    /** The door's two tiles, in the portal's cells, on the static environment. */
    private LevelSceneLayer doorTilesLayer() {
        final Tile[][] tiles = new Tile[ROWS][COLUMNS];
        for (final Tile[] row : tiles) {
            Arrays.fill(row, NULL_TILE);
        }
        tiles[9][6] = Tile.builder().id(501).type(TileType.DOOR).argbData(new int[256]).build();
        tiles[10][6] = Tile.builder().id(502).type(TileType.DOOR).argbData(new int[256]).build();
        return LevelSceneLayer.builder().type(STATIC_ENVIRONMENT).tiles(tiles).build();
    }

    private static void pressUp(final LevelScenePlayer player) {
        when(player.getInputHandler().consumePress(HANDLER_UP)).thenReturn(true);
    }

    private static Portal door(final PortalType type) {
        return portal(type, DOOR);
    }

    private static Portal portal(final PortalType type, final VirtualObjectType virtualObjectType) {
        return Portal.builder()
            .id("door")
            .type(type)
            .virtualObjectType(virtualObjectType)
            .coordinates(of(6, 10))
            .build();
    }
}
