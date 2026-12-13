package house.x1337.app.smb3.game.player.level;

import house.x1337.app.smb3.game.camera.LevelSceneAutoScroll;
import house.x1337.app.smb3.model.game.player.PlayerPosition;

import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static java.lang.Math.floor;

/**
 * The player in a scene whose camera scrolls by itself: the view's sides stop the player's box
 * {@value #LEFT_STOP_PIXELS} px in from either edge ({@link #RIGHT_STOP_PIXELS} is that stop for the box's left side), a
 * side the view moves in pushes the player
 * along at the view's speed, a player moving the view's way is carried by its steps, an airborne player moves with the
 * vertical moves of a camera timeline, and the player dies when squeezed out of the view by a side or on falling below
 * it. In a scene the player scrolls, none of this applies. See {@code kb/camera.md}, "What it does to the player".
 */
public interface LevelScenePlayerAutoScrollCapabilities
    extends
        LevelScenePlayerRenderer,
        LevelScenePlayerRuntimeStateAware {
    int LEFT_STOP_PIXELS = 8;
    int RIGHT_STOP_PIXELS = 24;
    int RIGHT_PUSH_PIXELS = 32;

    LevelSceneAutoScroll getAutoScroll();

    /**
     * Moves the view on by one tick, at the end of the player's, and the player with it.
     *
     * @param viewX the player's X in the view as {@link #confineToTheView()} left it
     */
    default void advanceAutoScroll(final int viewX) {
        final LevelSceneAutoScroll autoScroll = getAutoScroll();
        if (autoScroll == null) {
            return;
        }
        autoScroll.tick();
        if (autoScroll.drivesTheVerticalAxis() && getRuntimeState().isInAir()) {
            getPosition().addToY(autoScroll.getTop() - autoScroll.getPreviousTop());
        }
        moveWithTheView(autoScroll, viewX);
    }

    private void moveWithTheView(final LevelSceneAutoScroll autoScroll, final int viewX) {
        final PlayerPosition position = getPosition();
        final int viewVelocity16 = autoScroll.getHorizontalVelocity16();
        final int playerVelocity16 = (int) Math.round(position.getDX() * TILE_SPRITE_SIZE);
        final boolean againstTheLeftSide = viewX <= LEFT_STOP_PIXELS;
        final boolean againstTheRightSide = viewX >= autoScroll.getViewWidthPixels() - RIGHT_PUSH_PIXELS;
        final boolean pushed = againstTheLeftSide && viewVelocity16 > playerVelocity16
            || !againstTheLeftSide && againstTheRightSide && viewVelocity16 <= playerVelocity16;
        if (pushed) {
            // The push drops the player's progress within the pixel, so its own speed cannot carry it off the side
            position.setX(floor(position.getX()));
            position.setDX(viewVelocity16 / (double) TILE_SPRITE_SIZE);
        }
        final int step = autoScroll.getHorizontalStep();
        final boolean movingTheViewsWay = position.getDX() != 0 && (position.getDX() < 0) == (viewVelocity16 < 0);
        if (step != 0 && movingTheViewsWay) {
            position.addToX(step);
        }
    }

    /**
     * Stops the player at the view's side it moves into, judged from where the tick started. A stopped player keeps
     * only the part of its speed below a pixel a tick.
     *
     * @return the player's X in the view, from the tick's start or from the side that stopped it
     */
    default int confineToTheView() {
        final LevelSceneAutoScroll autoScroll = getAutoScroll();
        if (autoScroll == null) {
            return 0;
        }
        final PlayerPosition position = getPosition();
        final int left = autoScroll.getLeft();
        final int viewX = (int) floor(position.getPrevX() - left);
        final int rightStop = autoScroll.getViewWidthPixels() - RIGHT_STOP_PIXELS;
        final boolean movingLeft = position.getDX() < 0;
        if (movingLeft && viewX <= LEFT_STOP_PIXELS) {
            stopAt(position, left + LEFT_STOP_PIXELS);
            return LEFT_STOP_PIXELS;
        }
        if (!movingLeft && viewX >= rightStop) {
            stopAt(position, left + rightStop);
            return rightStop;
        }
        return viewX;
    }

    private void stopAt(final PlayerPosition position, final double x) {
        position.setX(x);
        final double velocity = position.getDX();
        final int fraction16 = (int) Math.round(velocity * TILE_SPRITE_SIZE) & (TILE_SPRITE_SIZE - 1);
        position.setDX((velocity < 0 ? fraction16 - TILE_SPRITE_SIZE : fraction16) / (double) TILE_SPRITE_SIZE);
    }

    default boolean isOutsideTheViewSides() {
        final LevelSceneAutoScroll autoScroll = getAutoScroll();
        if (autoScroll == null) {
            return false;
        }
        final double x = getPosition().getX();
        return x < autoScroll.getLeft() || x + TILE_SPRITE_SIZE > autoScroll.getRight();
    }

    /** A player-driven scene keeps its own pit line; a scene that scrolls by itself has the view's bottom. */
    default boolean hasFallenOutOfTheView() {
        final LevelSceneAutoScroll autoScroll = getAutoScroll();
        if (autoScroll == null) {
            return getGameEngine().getCameraState().isBelowVisibleBottom(getPosition());
        }
        return getPosition().getY() >= autoScroll.getBottom();
    }
}
