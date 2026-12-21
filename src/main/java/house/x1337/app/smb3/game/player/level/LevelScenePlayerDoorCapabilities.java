package house.x1337.app.smb3.game.player.level;

import house.x1337.app.smb3.game.collision.StaticEnvironmentCollisionGrid;
import house.x1337.app.smb3.game.level.area.MovingAreaRuntime;
import house.x1337.app.smb3.game.level.portal.DoorFrameCoverage;
import house.x1337.app.smb3.model.event.PortalTransitRequestedEvent;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.player.PlayerPosition;
import house.x1337.app.smb3.model.game.player.PlayerRuntimeState;
import house.x1337.app.smb3.model.game.portal.Portal;

import java.util.List;
import java.util.Optional;

import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.enumeration.PlayerVisibility.FOREGROUND;
import static house.x1337.app.smb3.enumeration.VirtualObjectType.DOOR;
import static house.x1337.app.smb3.input.PlayerInputHandler.HANDLER_UP;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static java.lang.Math.floor;

/**
 * Going through door portals: no walk-in or walk-out, only the screen fading out at one door and in at the other.
 * See kb/portals.md, "Runtime: doors".
 *
 * <p>The door is entered on a fresh press of Up, standing, with the head probe ({@value #HEAD_PROBE_X} px in from
 * the player's left, at the height of the collision pass's head probe) inside an {@code IN} or {@code IN_AND_OUT}
 * door whose tiles fill most of its frame ({@link DoorFrameCoverage}).
 */
public interface LevelScenePlayerDoorCapabilities extends LevelScenePlayerWarpCapabilities {
    int HEAD_PROBE_X = 8;

    /**
     * Starts going through the door around the player's head, when Up is pressed this tick while standing.
     *
     * @return {@code true} when the player went into a door
     */
    default boolean enterDoorIfPossible() {
        // Read every tick, so a press made away from a door does not open the next one reached with Up held
        final boolean upPressed = getInputHandler().consumePress(HANDLER_UP);
        final PlayerRuntimeState runtimeState = getRuntimeState();
        if (!upPressed || runtimeState.isInAir() || runtimeState.isInPipe()) {
            return false;
        }
        final Optional<Portal> door = findDoorAt(headCell());
        door.ifPresent(this::beginDoorEntry);
        return door.isPresent();
    }

    default void beginDoorEntry(final Portal door) {
        final PlayerRuntimeState runtimeState = getRuntimeState();
        final PlayerPosition position = getPosition();
        runtimeState.setEnteredDoor(door);
        runtimeState.stopSliding();
        runtimeState.standUp();
        position.setX(door.getCoordinates().x() * TILE_SPRITE_SIZE);
        position.setDX(0);
        position.setDY(0);
        advanceAnimation();
        updateVisualPosition();
        getGameEngine().publish(
            PortalTransitRequestedEvent.builder()
                .portalId(door.getId())
                .inputHandlerId(getInputHandler().getId())
                .build()
        );
    }

    /** The player stands still in the doorway while the screen fades out. */
    default void tickDoorEntering() {
        getPosition().snapshotPrevious();
    }

    /** Stands the player in the door, at rest, with the camera on it. */
    default void beginDoorArrival(final Portal door) {
        final PlayerRuntimeState runtimeState = getRuntimeState();
        final PlayerPosition position = getPosition();
        runtimeState.setEnteredDoor(null);
        runtimeState.stopEnteringPipe();
        runtimeState.stopExitingPipe();
        runtimeState.stopWarping();
        setPipeTransitPublished(false);
        setWarpTransitPublished(false);
        runtimeState.standUp();
        runtimeState.stop();
        position.setX(door.getCoordinates().x() * TILE_SPRITE_SIZE);
        position.setY((door.getCoordinates().y() + 1) * TILE_SPRITE_SIZE - PLAYER_BOX_HEIGHT);
        position.setDX(0);
        position.setDY(0);
        position.snapshotPrevious();
        getGameEngine().getCameraState().setTarget(getNode());
        setVisibility(FOREGROUND);
        updateForegroundLayerBuckets();
        advanceAnimation();
        updateVisualPosition();
    }

    private Coordinates headCell() {
        final PlayerPosition position = getPosition();
        return of(
            (int) floor((position.getX() + HEAD_PROBE_X) / TILE_SPRITE_SIZE),
            (int) floor((position.getY() + determineHeightOffset()) / TILE_SPRITE_SIZE)
        );
    }

    private Optional<Portal> findDoorAt(final Coordinates cell) {
        final List<Portal> portals = getLevelScene().getPortals();
        if (portals == null) {
            return Optional.empty();
        }
        return portals.stream()
            .filter(portal -> portal.getVirtualObjectType() == DOOR && isEnterable(portal) && portal.occupies(cell))
            .filter(this::isOpen)
            .findFirst();
    }

    /** Whether enough of the door's tiles show inside its frame, as they may not while a moving area carries them. */
    private boolean isOpen(final Portal door) {
        final StaticEnvironmentCollisionGrid grid = getGameEngine().getCollisionGrid();
        final MovingAreaRuntime movingArea = grid == null ? null : grid.getMovingAreaRuntime();
        return new DoorFrameCoverage().isOpen(
            getLevelScene(),
            door,
            movingArea == null ? null : movingArea.getMovingArea(),
            movingArea == null ? 0 : movingArea.getOffset()
        );
    }
}
