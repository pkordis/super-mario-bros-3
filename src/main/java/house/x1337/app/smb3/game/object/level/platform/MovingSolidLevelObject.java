package house.x1337.app.smb3.game.object.level.platform;

import house.x1337.app.smb3.game.object.level.ActiveLevelObject;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.model.game.collision.AxisAlignedBoundingBox;
import house.x1337.app.smb3.model.game.motion.PixelPosition;
import house.x1337.app.smb3.model.game.player.PlayerPosition;

/**
 * An active object that is solid for the players, such as a wooden platform. A player stands on its top and is
 * carried along with it, bumps their head on its bottom and is held back by its sides. The players find its top
 * themselves, in their terrain collision ({@link #supportsFeetOf(LevelScenePlayer)}); after it has moved, the object
 * carries the players standing on it and pushes back the others ({@link #moveThePlayers}). See kb/wooden-platform.md.
 *
 * <p>A player's feet are {@value #PLAYER_HEIGHT_PIXELS} px below their Y, and only the part of the player between
 * {@value #LEFT_FOOT_X} and {@value #RIGHT_FOOT_X} px right of their X stands on anything, as on the terrain. A player
 * whose Y is more than {@value #STANDING_BAND_PIXELS} px above the object's top is above it and is not pushed. A rising
 * player whose Y is at least {@value #LARGE_HEAD_CLEARANCE_PIXELS} px below the top, or for a small or ducking player
 * at most 8 px above it, has struck its bottom.
 */
public interface MovingSolidLevelObject extends ActiveLevelObject {
    double CONTACT_TOLERANCE_PIXELS = 0.001;
    double HEAD_BUMP_Y_VELOCITY = 1.0;
    int LARGE_HEAD_CLEARANCE_PIXELS = 8;
    int LEFT_FOOT_X = 4;
    int PLAYER_HEIGHT_PIXELS = 32;
    int RIGHT_FOOT_X = 11;
    int SMALL_HEAD_CLEARANCE_PIXELS = -8;
    int STANDING_BAND_PIXELS = 24;

    boolean isSpawnedIntoScene();

    /** Has {@code player} stand on the object this tick: it is carried once the object has moved. */
    void carry(LevelScenePlayer player);

    /**
     * Whether {@code player}'s feet come down on the object's top this tick or rest on it: a foot is over the top, and
     * the feet were not below the top at the start of the tick, nor below where it was before the object last moved
     * (it may have risen into them), and are not above it now.
     */
    default boolean supportsFeetOf(final LevelScenePlayer player) {
        if (!isSpawnedIntoScene()) {
            return false;
        }
        final PlayerPosition position = player.getPosition();
        final AxisAlignedBoundingBox bounds = getBounds();
        final boolean footOverTheTop = position.getX() + LEFT_FOOT_X < bounds.right()
            && position.getX() + RIGHT_FOOT_X + 1 > bounds.left();
        final double feet = position.getY() + PLAYER_HEIGHT_PIXELS;
        final double previousFeet = position.getPrevY() + PLAYER_HEIGHT_PIXELS;
        final double highestTop = Math.max(bounds.top(), previousTop());
        return footOverTheTop
            && previousFeet <= highestTop + CONTACT_TOLERANCE_PIXELS
            && feet >= bounds.top() - CONTACT_TOLERANCE_PIXELS;
    }

    /** The object's top before it last moved. Default: where it is now, for an object that never moves. */
    default double previousTop() {
        return getBounds().top();
    }

    /** Puts {@code player}'s feet on the object's top. */
    default void standOnTop(final LevelScenePlayer player) {
        player.getPosition().setY(getBounds().top() - PLAYER_HEIGHT_PIXELS);
    }

    /**
     * Moves the players after the object has moved from {@code previous} to where it is now: each one carried this
     * tick by as far as it went sideways, with their feet kept on its top, and each other one touching it pushed out.
     */
    default void moveThePlayers(
        final PixelPosition previous,
        final Iterable<LevelScenePlayer> riders,
        final Iterable<LevelScenePlayer> players
    ) {
        final double dx = getPosition().x() - previous.x();
        for (final LevelScenePlayer rider : riders) {
            rider.getPosition().addToX(dx);
            standOnTop(rider);
        }
        for (final LevelScenePlayer player : players) {
            if (!contains(riders, player)) {
                pushBack(player);
            }
        }
    }

    /**
     * A player touching the object without standing on it: a rising one that struck its bottom is sent down, and one
     * at its side is pushed out of it, at the object's speed when the object moves into them.
     */
    default void pushBack(final LevelScenePlayer player) {
        final AxisAlignedBoundingBox bounds = getBounds();
        final AxisAlignedBoundingBox playerBounds = player.getObjectCollisionBounds();
        final PlayerPosition position = player.getPosition();
        if (!bounds.intersects(playerBounds) || position.getY() + STANDING_BAND_PIXELS < bounds.top()) {
            return;
        }
        final boolean smallOrDucking = !player.isLarge() || player.getRuntimeState().isDucking();
        final int headClearance = smallOrDucking ? SMALL_HEAD_CLEARANCE_PIXELS : LARGE_HEAD_CLEARANCE_PIXELS;
        if (position.getY() - headClearance >= bounds.top()) {
            if (position.getDY() < 0) {
                position.setDY(HEAD_BUMP_Y_VELOCITY);
            }
            return;
        }
        final boolean onTheLeft = (playerBounds.left() + playerBounds.right()) < (bounds.left() + bounds.right());
        final double objectDX = getVelocity().pixelStepX();
        if (onTheLeft) {
            position.addToX(bounds.left() - playerBounds.right());
            position.setDX(objectDX < 0 ? Math.min(position.getDX(), objectDX) : Math.min(position.getDX(), 0));
        } else {
            position.addToX(bounds.right() - playerBounds.left());
            position.setDX(objectDX > 0 ? Math.max(position.getDX(), objectDX) : Math.max(position.getDX(), 0));
        }
    }

    private boolean contains(final Iterable<LevelScenePlayer> players, final LevelScenePlayer player) {
        for (final LevelScenePlayer each : players) {
            if (each == player) {
                return true;
            }
        }
        return false;
    }
}
