package house.x1337.app.smb3.game.level.area;

import com.jme3.scene.Spatial;
import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.enumeration.LevelSceneLayerType;
import house.x1337.app.smb3.game.collision.StaticEnvironmentCollisionGrid;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.engine.GameEngineAware;
import house.x1337.app.smb3.game.object.level.LevelObject;
import house.x1337.app.smb3.game.object.level.block.Block;
import house.x1337.app.smb3.game.object.level.spike.WallSpikeLevelObject;
import house.x1337.app.smb3.game.player.Player;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.model.game.MovingArea;
import house.x1337.app.smb3.model.game.player.PlayerPosition;
import jakarta.annotation.PostConstruct;
import lombok.Getter;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static house.x1337.app.smb3.GameConstants.EMPTY_LEVEL_OBJECT;
import static house.x1337.app.smb3.GameConstants.GRAVITY_SLOW;
import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.game.level.area.MovingAreaMeshes.MOVING_GEOMETRY_SUFFIX;
import static house.x1337.app.smb3.game.level.area.MovingAreaMotion.Limit.HIGHEST;
import static house.x1337.app.smb3.game.level.area.MovingAreaMotion.Limit.LOWEST;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static java.lang.Math.floor;
import static java.lang.Math.floorDiv;

/**
 * A scene's moving area while the scene runs. Its cells are taken out of the terrain the collision grid answers for
 * and kept here, where the players meet them at the area's offset, to the pixel: they stand on it and ride it, strike
 * it with the head, are held back by its sides and are pushed down when it comes down on them. A player it pushes
 * into the ground, with less room than their collision box, dies. The tiles touched get the usual calls, so a Wall
 * Spike in it hurts. See kb/moving-area.md.
 *
 * <p>The players' probes are the terrain's: the feet {@value #LEFT_FOOT_X} and {@value #RIGHT_FOOT_X} px right of X at
 * Y + {@value #FEET_Y}, the head 8 px right of X at Y + {@value #LARGE_HEAD_Y} ({@value #SMALL_HEAD_Y} small or
 * ducking).
 */
@Getter
@Prototype
public final class MovingAreaRuntime implements GameEngineAware {
    static final int FEET_Y = 32;
    static final int HEAD_X = 8;
    static final int LARGE_HEAD_Y = 6;
    static final int LEFT_FOOT_X = 4;
    static final int RIGHT_FOOT_X = 11;
    static final int SMALL_HEAD_Y = 16;
    private static final int[] LARGE_SIDE_YS = {14, 27};
    private static final int[] SMALL_SIDE_YS = {20, 27};

    private final GameEngine gameEngine;
    private final MovingArea movingArea;
    private final MovingAreaMotion motion;
    private final LevelObject[][] objects;
    private final List<Spatial> movingParts = new ArrayList<>();
    private final Set<LevelScenePlayer> riders = new LinkedHashSet<>();
    private int offset;

    public MovingAreaRuntime(final GameEngine gameEngine) {
        final MovingArea movingArea = gameEngine.getLevelScene().getMovingArea();
        this.gameEngine = gameEngine;
        this.motion = new MovingAreaMotion(movingArea);
        this.objects = new LevelObject[movingArea.rows()][movingArea.columns()];
        this.movingArea = movingArea;
    }

    @PostConstruct
    public void init() {
        final StaticEnvironmentCollisionGrid collisionGrid = gameEngine.getCollisionGrid();
        for (int row = 0; row < movingArea.rows(); row++) {
            for (int column = 0; column < movingArea.columns(); column++) {
                final int sceneRow = movingArea.getUpperLeft().y() + row;
                final int sceneColumn = movingArea.getUpperLeft().x() + column;
                objects[row][column] = takeOut(collisionGrid.getObjects(), sceneRow, sceneColumn);
                takeOut(collisionGrid.getUnderlayObjects(), sceneRow, sceneColumn);
            }
        }
        if (gameEngine.getRootNode() != null) {
            for (final LevelSceneLayerType layer : LevelSceneLayerType.values()) {
                final Spatial part = gameEngine.getRootNode().getChild(layer.getLayerName() + MOVING_GEOMETRY_SUFFIX);
                if (part != null) {
                    movingParts.add(part);
                }
            }
        }
    }

    /** Moves the area one tick, then carries the players riding it and pushes down those it comes down on. */
    public void tick() {
        final int previous = offset;
        motion.tick();
        offset = motion.offsetPixels();
        final int moved = offset - previous;
        for (final LevelScenePlayer rider : riders) {
            rider.getPosition().addToY(moved);
        }
        if (moved > 0) {
            for (final Player player : gameEngine.getAllPlayers()) {
                if (player instanceof final LevelScenePlayer levelScenePlayer && !riders.contains(levelScenePlayer)) {
                    pushDown(levelScenePlayer);
                }
            }
        }
        riders.clear();
        playTheLimitSound();
        for (final Spatial part : movingParts) {
            final float z = part.getLocalTranslation().z;
            gameEngine.getScreenPixelGrid().place(part, 0, -offset / (float) TILE_SPRITE_SIZE, z);
        }
    }

    /**
     * Stands a falling or standing player on the area's top when a foot reaches into it and was not inside it at the
     * start of the tick.
     *
     * @return whether the player stands on the area
     */
    public boolean standOnTop(final LevelScenePlayer player) {
        final PlayerPosition position = player.getPosition();
        if (position.getDY() < 0 && player.getRuntimeState().isInAir()) {
            return false;
        }
        final double feetY = position.getY() + FEET_Y;
        for (final int footX : new int[] {LEFT_FOOT_X, RIGHT_FOOT_X}) {
            final double x = position.getX() + footX;
            final LevelObject object = standableAt(x, feetY);
            if (object == null) {
                continue;
            }
            final double top = cellTopAt(feetY);
            if (position.getPrevY() + FEET_Y > top + TILE_SPRITE_SIZE / 2.0) {
                continue;
            }
            position.setY(top - FEET_Y);
            position.setDY(0);
            player.getRuntimeState().stop();
            riders.add(player);
            dispatch(object, () -> object.onCollisionFromAbove(player));
            return true;
        }
        return false;
    }

    /**
     * Stops a rising player whose head reaches into the area, as a ceiling does.
     *
     * @return whether the head struck the area
     */
    public boolean strikeTheHead(final LevelScenePlayer player) {
        final PlayerPosition position = player.getPosition();
        final double headY = position.getY() + headY(player);
        final LevelObject object = solidAt(position.getX() + HEAD_X, headY);
        if (object == null) {
            return false;
        }
        player.getRuntimeState().setHitCeiling(true);
        position.setY(cellTopAt(headY) + TILE_SPRITE_SIZE - headY(player));
        position.setDY(GRAVITY_SLOW / TILE_SPRITE_SIZE);
        dispatch(object, () -> object.onCollisionFromBelow(player));
        return true;
    }

    /**
     * Pushes the player out of the area's side they walked or jumped into.
     *
     * @return whether a side held the player back
     */
    public boolean holdBackAtTheSides(final LevelScenePlayer player) {
        final PlayerPosition position = player.getPosition();
        // A player caught inside the area slides out under it; its sides would throw them out of it instead
        if (solidAt(position.getX() + HEAD_X, position.getY() + headY(player)) != null) {
            return false;
        }
        final boolean small = isSmallOrDucking(player);
        final int rightX = small ? 13 : 14;
        final int leftX = small ? 2 : 1;
        boolean held = false;
        for (final int sideY : small ? SMALL_SIDE_YS : LARGE_SIDE_YS) {
            final double y = position.getY() + sideY;
            final LevelObject onTheRight = solidAt(position.getX() + rightX, y);
            if (onTheRight != null) {
                final double cellLeft = floorDiv((int) floor(position.getX() + rightX), TILE_SPRITE_SIZE)
                    * (double) TILE_SPRITE_SIZE;
                position.setX(cellLeft - rightX - 1);
                position.setDX(Math.min(position.getDX(), 0));
                dispatch(onTheRight, () -> onTheRight.onCollisionFromTheSide(player));
                held = true;
            }
            final LevelObject onTheLeft = solidAt(position.getX() + leftX, y);
            if (onTheLeft != null) {
                final double cellRight = (floorDiv((int) floor(position.getX() + leftX), TILE_SPRITE_SIZE) + 1)
                    * (double) TILE_SPRITE_SIZE;
                position.setX(cellRight - leftX);
                position.setDX(Math.max(position.getDX(), 0));
                dispatch(onTheLeft, () -> onTheLeft.onCollisionFromTheSide(player));
                held = true;
            }
        }
        return held;
    }

    /**
     * The area came down onto the player's head: the player goes down with it, or dies when that would put their box
     * into the ground.
     */
    private void pushDown(final LevelScenePlayer player) {
        if (player.getRuntimeState().isDying()) {
            return;
        }
        final PlayerPosition position = player.getPosition();
        final double headY = position.getY() + headY(player);
        double bottom = Double.NEGATIVE_INFINITY;
        boolean spiked = false;
        for (final int footX : new int[] {LEFT_FOOT_X, RIGHT_FOOT_X}) {
            final LevelObject object = solidAt(position.getX() + footX, headY);
            if (object != null) {
                bottom = Math.max(bottom, cellTopAt(headY) + TILE_SPRITE_SIZE);
                spiked |= object instanceof WallSpikeLevelObject;
                dispatch(object, () -> object.onCollisionFromBelow(player));
            }
        }
        if (bottom == Double.NEGATIVE_INFINITY || player.getRuntimeState().isDying()) {
            return;
        }
        final double pushedY = bottom - headY(player);
        if (isGroundUnder(player, pushedY)) {
            // Hurt by the spikes and flashing, the player is left inside the area, to slide out under it as from any low
            // clearance; otherwise there is no room left
            if (!(spiked && player.getRuntimeState().isHurtInvincible())) {
                player.die();
            }
            return;
        }
        position.setY(pushedY);
        position.setDY(Math.max(position.getDY(), 0));
    }

    /** Whether the area has a solid tile, not a jump-through one, at this level pixel where it is now. */
    public boolean isSolidAt(final double x, final double y) {
        return solidAt(x, y) != null;
    }

    /** Whether the player's box, with its top at {@code y}, would reach into solid ground. */
    private boolean isGroundUnder(final LevelScenePlayer player, final double y) {
        final StaticEnvironmentCollisionGrid grid = gameEngine.getCollisionGrid();
        final int feetRow = floorDiv((int) floor(y + FEET_Y - 1), TILE_SPRITE_SIZE);
        for (final int footX : new int[] {LEFT_FOOT_X, RIGHT_FOOT_X}) {
            final int column = floorDiv((int) floor(player.getPosition().getX() + footX), TILE_SPRITE_SIZE);
            if (grid.isGroundSolidTile(of(column, feetRow))) {
                return true;
            }
        }
        return false;
    }

    private void playTheLimitSound() {
        final MovingAreaMotion.Limit limit = motion.getLimitReached();
        if (limit == null || !movingArea.isPlayLimitSound() || movingArea.getLimitSound() == null) {
            return;
        }
        if ((limit == LOWEST && movingArea.isSoundAtLowest()) || (limit == HIGHEST && movingArea.isSoundAtHighest())) {
            gameEngine.getSoundPlayer().play(movingArea.getLimitSound());
        }
    }

    /** The area's solid tile at a level pixel, or {@code null} where there is none. */
    private LevelObject solidAt(final double x, final double y) {
        final LevelObject object = objectAt(x, y);
        return object != null && object.isCollidable() && !object.isOneWayPlatform() ? object : null;
    }

    private LevelObject standableAt(final double x, final double y) {
        final LevelObject object = objectAt(x, y);
        return object != null && object.isCollidable() ? object : null;
    }

    private LevelObject objectAt(final double x, final double y) {
        final int column = floorDiv((int) floor(x), TILE_SPRITE_SIZE);
        final int row = floorDiv((int) floor(y) - offset, TILE_SPRITE_SIZE);
        if (!movingArea.covers(column, row)) {
            return null;
        }
        return objects[row - movingArea.getUpperLeft().y()][column - movingArea.getUpperLeft().x()];
    }

    /** The level Y of the top of the area's cell that holds the level pixel row {@code y}. */
    private double cellTopAt(final double y) {
        return floorDiv((int) floor(y) - offset, TILE_SPRITE_SIZE) * (double) TILE_SPRITE_SIZE + offset;
    }

    private int headY(final LevelScenePlayer player) {
        return isSmallOrDucking(player) ? SMALL_HEAD_Y : LARGE_HEAD_Y;
    }

    private boolean isSmallOrDucking(final LevelScenePlayer player) {
        return !player.isLarge() || player.getRuntimeState().isDucking();
    }

    /**
     * Blocks are left out: a block reacting to a hit rewrites the terrain at its own cell, which no longer holds it
     * while it moves. They stay solid.
     */
    private void dispatch(final LevelObject object, final Runnable call) {
        if (!(object instanceof Block)) {
            call.run();
        }
    }

    private static LevelObject takeOut(final LevelObject[][] grid, final int row, final int column) {
        if (grid == null || row >= grid.length || column >= grid[row].length) {
            return EMPTY_LEVEL_OBJECT;
        }
        final LevelObject object = grid[row][column];
        grid[row][column] = EMPTY_LEVEL_OBJECT;
        return object == null ? EMPTY_LEVEL_OBJECT : object;
    }
}
