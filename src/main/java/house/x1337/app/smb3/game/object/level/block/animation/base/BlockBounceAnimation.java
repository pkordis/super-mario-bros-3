package house.x1337.app.smb3.game.object.level.block.animation.base;

import com.jme3.scene.Geometry;
import com.jme3.texture.Texture;
import house.x1337.app.smb3.enumeration.BlockBounceDirection;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.object.level.LevelSceneObjectAnimationSingleTiled;
import house.x1337.app.smb3.game.sprite.SpriteSetAware;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.Dimensions;
import house.x1337.app.smb3.model.game.WorldOffset;
import house.x1337.app.smb3.model.game.collision.AxisAlignedBoundingBox;
import lombok.Getter;

import static house.x1337.app.smb3.GameConstants.FIXED_POINT_TO_GAME_UNITS;
import static house.x1337.app.smb3.GameConstants.TILE_SIZE_GAME_UNITS;
import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.GameConstants.Z_DEPTH_BRICK_BLOCK_BOUNCE;
import static house.x1337.app.smb3.enumeration.BlockBounceDirection.UP;

/**
 * Moves a block out of its cell and back, up unless a subclass says otherwise. See {@code kb/note-block.md}, "Bounce
 * timeline". The peak is the last of the two ticks the block is held farthest from its cell.
 */
@Getter
public abstract class BlockBounceAnimation extends LevelSceneObjectAnimationSingleTiled implements SpriteSetAware {
    private static final Dimensions BOUNCE_SPRITE_DIMENSIONS = Dimensions.fullTile("AnimatingObjectDimensions");
    private static final int[] BOUNCE_VELOCITY = {
        0,   // 0  — not used
        -64, // 1  — falling: -4 px/frame (the block is back in place; only a rider uses it)
        -64, // 2  — falling: -4 px/frame
        -48, // 3  — falling: -3 px/frame
        -32, // 4  — falling: -2 px/frame
        -16, // 5  — falling: -1 px/frame
        0,   // 6  — apex: 0
        16,  // 7  — rising: +1 px/frame
        32,  // 8  — rising: +2 px/frame
        48,  // 9  — rising: +3 px/frame
        64   // 10 — rising: +4 px/frame
    };
    private static final int INITIAL_BUMP_POSITION = 10;
    private static final int PEAK_BUMP_POSITION = 5;

    private double xOffset = 0.0;
    private double yOffset = 0.0;
    private int bumpPosition = INITIAL_BUMP_POSITION;
    private int currentVelocity = 0;
    private boolean started = false;
    private boolean atPeak = false;
    private boolean expired = false;

    protected BlockBounceAnimation(
        final GameEngine gameEngine,
        final Coordinates offset
    ) {
        super(
            gameEngine,
            offset
        );
    }
    protected abstract Texture generateSpriteTexture(final GameEngine gameEngine);

    protected BlockBounceDirection getDirection() {
        return UP;
    }

    /** Whether the block is back in place, with only the tick that ends the bounce left. */
    public boolean isBackInPlace() {
        return started && bumpPosition == 0 && !expired;
    }

    /** The block's box where it stands now, in level pixels. */
    public AxisAlignedBoundingBox getBounds() {
        final double left = (getOffset().x() + xOffset / TILE_SIZE_GAME_UNITS) * TILE_SPRITE_SIZE;
        final double top = (getOffset().y() - yOffset / TILE_SIZE_GAME_UNITS) * TILE_SPRITE_SIZE;
        return new AxisAlignedBoundingBox(left, top, left + TILE_SPRITE_SIZE, top + TILE_SPRITE_SIZE);
    }

    /** Advances the bounce by one tick. See {@code kb/note-block.md}, "Bounce timeline". */
    public final void tick() {
        atPeak = false;
        if (expired) {
            return;
        }
        if (!started) {
            started = true;
            return;
        }
        if (bumpPosition == 0) {
            expired = true;
            return;
        }

        // Apply the velocity looked up on the previous tick, in the bounce's direction
        final double distance = currentVelocity * FIXED_POINT_TO_GAME_UNITS;
        switch (getDirection()) {
            case DOWN -> yOffset -= distance;
            case LEFT -> xOffset -= distance;
            case RIGHT -> xOffset += distance;
            case UP -> yOffset += distance;
        }
        updatePosition();
        atPeak = bumpPosition == PEAK_BUMP_POSITION;

        // Look up the velocity for the next tick
        currentVelocity = BOUNCE_VELOCITY[bumpPosition];
        bumpPosition--;
    }

    @Override
    public final Geometry generateSpriteGeometry(final GameEngine gameEngine) {
        return fromTexture(
            gameEngine.getAssetManager(),
            generateSpriteTexture(gameEngine),
            BOUNCE_SPRITE_DIMENSIONS
        );
    }

    @Override
    public final WorldOffset calculateTickedWorldOffset(
        final Geometry spriteGeometry,
        final WorldOffset currentWorldOffset
    ) {
        return WorldOffset.of(
            (float) (currentWorldOffset.x() + xOffset),
            (float) (currentWorldOffset.y() + yOffset),
            Z_DEPTH_BRICK_BLOCK_BOUNCE
        );
    }
}
