package house.x1337.app.smb3.game.player.level;

import house.x1337.app.smb3.enumeration.VirtualObjectType;
import house.x1337.app.smb3.game.camera.LevelSceneAutoScroll;
import house.x1337.app.smb3.model.event.PortalTransitRequestedEvent;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.player.PlayerPosition;
import house.x1337.app.smb3.model.game.player.PlayerRuntimeState;
import house.x1337.app.smb3.model.game.portal.Portal;

import java.util.List;
import java.util.Optional;

import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.enumeration.PlayerMovement.JUMPING;
import static house.x1337.app.smb3.enumeration.PlayerVisibility.FOREGROUND;
import static house.x1337.app.smb3.enumeration.SoundEffect.VINE;
import static house.x1337.app.smb3.input.PlayerInputHandler.HANDLER_JUMP;
import static house.x1337.app.smb3.input.PlayerInputHandler.HANDLER_RUN;

/**
 * The warp note block's trip: the boosted launch carries the player up and out of the top of the screen, the screen
 * fades to the warp portal the block leads to, and the player rises softly out of the ground below that portal.
 *
 * <p>Both the ascent and the rise own the player's tick: no input, gravity, collision or steering, and the player
 * cannot be hurt. Gameplay goes on around them. See {@code kb/note-block.md}, "Warp note block".
 */
public interface LevelScenePlayerWarpCapabilities extends LevelScenePlayerPipeUsingCapabilities {
    int WARP_ARRIVAL_DEPTH_PIXELS = 3 * TILE_SPRITE_SIZE;

    LevelSceneAutoScroll getAutoScroll();
    boolean isWarpTransitPublished();
    void setWarpTransitPublished(boolean warpTransitPublished);

    /**
     * Starts the warp ascent off the warp note block in {@code blockCell}. The portal is the scene's warp portal on
     * that cell; without one, the trip leads nowhere and the level starts over.
     */
    default void beginWarpAscent(final Coordinates blockCell) {
        final PlayerRuntimeState runtimeState = getRuntimeState();
        final PlayerPosition position = getPosition();
        runtimeState.startWarpAscent(findWarpPortalAt(blockCell).orElse(null));
        releaseCarriedObject();
        runtimeState.standUp();
        runtimeState.setTo(JUMPING);
        position.setDX(0);
        position.setDY(runtimeState.getWarpYVelocity() / (double) TILE_SPRITE_SIZE);
        setWarpTransitPublished(false);
        getGameEngine().getCameraState().hold();
        getSoundPlayer().play(VINE);
    }

    /**
     * One tick of the ascent: the player rises by the forced velocity, one sixteenth of a pixel a tick slower each
     * tick. Once the player's feet are above the top of the view, the trip is requested once, and the player waits.
     */
    default void tickWarpAscent() {
        final PlayerRuntimeState runtimeState = getRuntimeState();
        final PlayerPosition position = getPosition();
        position.snapshotPrevious();
        discardPresses();
        if (isWarpTransitPublished()) {
            return;
        }
        position.setDX(0);
        position.addToY(runtimeState.getWarpYVelocity() / (double) TILE_SPRITE_SIZE);
        runtimeState.setWarpYVelocity(runtimeState.getWarpYVelocity() + 1);
        position.setDY(runtimeState.getWarpYVelocity() / (double) TILE_SPRITE_SIZE);
        advanceAnimation();
        runtimeState.decrementHurtInvincibility();
        updateVisualPosition();

        final boolean outOfTheView = position.getY() + PLAYER_BOX_HEIGHT <= getViewTopPixels();
        if (outOfTheView || runtimeState.getWarpYVelocity() >= 0) {
            setWarpTransitPublished(true);
            final Portal portal = runtimeState.getWarpPortal();
            getGameEngine().publish(
                PortalTransitRequestedEvent.builder()
                    .portalId(portal == null ? null : portal.getId())
                    .inputHandlerId(getInputHandler().getId())
                    .build()
            );
        }
    }

    /**
     * Places the player for the soft rise out of the warp portal: the left edge on the portal's, the feet four cells
     * below its bottom edge, with the camera on the rise. Any pipe or warp state is dropped.
     */
    default void beginWarpArrival(final Portal portal) {
        final PlayerRuntimeState runtimeState = getRuntimeState();
        final PlayerPosition position = getPosition();
        final Coordinates anchor = portal.getCoordinates();
        runtimeState.stopEnteringPipe();
        runtimeState.stopExitingPipe();
        runtimeState.startWarpArrival();
        setPipeTransitPublished(false);
        setWarpTransitPublished(false);
        runtimeState.standUp();
        runtimeState.setTo(JUMPING);
        position.setX(anchor.x() * TILE_SPRITE_SIZE);
        position.setY(anchor.y() * TILE_SPRITE_SIZE + WARP_ARRIVAL_DEPTH_PIXELS);
        position.setDX(0);
        position.setDY(runtimeState.getWarpYVelocity() / (double) TILE_SPRITE_SIZE);
        position.snapshotPrevious();
        getGameEngine().getCameraState().setTarget(getNode());
        if (getAutoScroll() == null || !getAutoScroll().drivesTheVerticalAxis()) {
            snapVerticalScrollOnTheRise(position.getY());
        }
        setVisibility(FOREGROUND);
        updateForegroundLayerBuckets();
        advanceAnimation();
        updateVisualPosition();
    }

    /**
     * One tick of the soft rise, once the screen has faded in: one sixteenth of a pixel a tick slower each tick, down
     * to rest, after which the player falls under normal physics.
     */
    default void tickWarpArrival() {
        final PlayerRuntimeState runtimeState = getRuntimeState();
        final PlayerPosition position = getPosition();
        position.snapshotPrevious();
        discardPresses();
        if (getGameEngine().getFadingEngine().isHaltingGameplay()) {
            return;
        }
        if (getAutoScroll() != null) {
            getAutoScroll().tick();
        }
        position.setDX(0);
        position.addToY(runtimeState.getWarpYVelocity() / (double) TILE_SPRITE_SIZE);
        runtimeState.setWarpYVelocity(runtimeState.getWarpYVelocity() + 1);
        position.setDY(runtimeState.getWarpYVelocity() / (double) TILE_SPRITE_SIZE);
        if (runtimeState.getWarpYVelocity() >= 0) {
            runtimeState.stopWarping();
            runtimeState.fall();
            position.setDY(0);
        }
        advanceAnimation();
        runtimeState.decrementHurtInvincibility();
        updateVisualPosition();
    }

    default int getViewTopPixels() {
        final LevelSceneAutoScroll autoScroll = getAutoScroll();
        return autoScroll == null ? getVerticalScroll().getViewTop() : autoScroll.getTop();
    }

    private Optional<Portal> findWarpPortalAt(final Coordinates blockCell) {
        final List<Portal> portals = getLevelScene().getPortals();
        if (portals == null) {
            return Optional.empty();
        }
        return portals
            .stream()
            .filter(portal -> portal.getVirtualObjectType() == VirtualObjectType.PORTAL_WARP)
            .filter(portal -> blockCell.equals(portal.getCoordinates()))
            .findFirst();
    }

    /** Centres the view on the whole rise, from where the player starts to where it peaks. */
    private void snapVerticalScrollOnTheRise(final double startY) {
        final int rows = getLevelScene().getDimensions().rows();
        final double peakY = startY - warpArrivalRisePixels();
        final double middle = (peakY + startY + PLAYER_BOX_HEIGHT) / 2;
        getVerticalScroll().snapTo(
            (float) (rows - middle / TILE_SPRITE_SIZE),
            (float) (rows - peakY / TILE_SPRITE_SIZE)
        );
    }

    /** @return how far the soft rise takes the player: the sum of its velocities, from the start down to rest */
    private double warpArrivalRisePixels() {
        final int ticks = -getRuntimeState().getWarpYVelocity();
        return ticks * (ticks + 1) / 2.0 / TILE_SPRITE_SIZE;
    }

    /** Presses made while the trip owns the player are dropped, so none fires once it is over. */
    private void discardPresses() {
        getInputHandler().consumePress(HANDLER_JUMP);
        getInputHandler().consumePress(HANDLER_RUN);
    }
}
