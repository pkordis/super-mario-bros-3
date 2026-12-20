package house.x1337.app.smb3.game.object.level.effect;

import com.jme3.scene.Geometry;
import com.jme3.texture.Texture;
import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.object.level.Animation;
import house.x1337.app.smb3.model.AnimationImageResource;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.Dimensions;
import house.x1337.app.smb3.model.game.WorldOffset;
import lombok.Getter;

import static house.x1337.app.smb3.GameConstants.TILE_SIZE_GAME_UNITS;
import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.GameConstants.Z_DEPTH_POOF;

/**
 * A splash at the lava's surface, drawn as a left and a right half so the droplets can drift apart. The frames come in
 * pairs, left then right: the three growing pictures, the droplets, then the sparkling droplets in each of their
 * colors.
 */
@Getter
@Prototype
public final class LavaSplashAnimation implements Animation {
    public static final int HALF_WIDTH_PIXELS = 8;
    public static final int SPARKLE_FIRST_PICTURE = 4;
    private static final Dimensions HALF_DIMENSIONS = new Dimensions(
        "LavaSplashHalf",
        TILE_SIZE_GAME_UNITS / 2,
        TILE_SIZE_GAME_UNITS
    );

    private final GameEngine gameEngine;
    private final Coordinates topLeft;
    private final AnimationImageResource frames;
    private final LavaSplashTimeline timeline = new LavaSplashTimeline();
    private final Geometry left;
    private final Geometry right;
    private WorldOffset worldOffset;

    /**
     * @param topLeft the splash's top-left corner, in level pixels
     * @param frames  the pictures' halves, left then right for each picture
     */
    public LavaSplashAnimation(
        final GameEngine gameEngine,
        final Coordinates topLeft,
        final AnimationImageResource frames
    ) {
        this.gameEngine = gameEngine;
        this.topLeft = topLeft;
        this.frames = frames;
        this.left = fromTexture(gameEngine.getAssetManager(), frames.getFrame(0), HALF_DIMENSIONS);
        this.right = fromTexture(gameEngine.getAssetManager(), frames.getFrame(1), HALF_DIMENSIONS);
        gameEngine.getRootNode().attachChild(left);
        gameEngine.getRootNode().attachChild(right);
        draw();
    }

    @Override
    public void tick() {
        timeline.advance(gameEngine.getLevelFrameCounter().getTicks());
        if (!timeline.isOver()) {
            draw();
        }
    }

    @Override
    public boolean isExpired() {
        return timeline.isOver();
    }

    @Override
    public void detach() {
        gameEngine.getRootNode().detachChild(left);
        gameEngine.getRootNode().detachChild(right);
    }

    private void draw() {
        final int levelTicks = gameEngine.getLevelFrameCounter().getTicks();
        final int picture = timeline.isSparkling(levelTicks)
            ? SPARKLE_FIRST_PICTURE + timeline.spreadPixels()
            : timeline.pictureIndex();
        left.getMaterial().setTexture("ColorMap", texture(picture, 0));
        right.getMaterial().setTexture("ColorMap", texture(picture, 1));
        final int spread = timeline.spreadPixels();
        final int top = topLeft.y() + timeline.getSunkPixels();
        place(left, topLeft.x() - spread, top);
        place(right, topLeft.x() + HALF_WIDTH_PIXELS + spread, top);
    }

    private Texture texture(final int picture, final int side) {
        return frames.getFrame(2 * picture + side);
    }

    private void place(final Geometry half, final int x, final int top) {
        final int rows = gameEngine.getLevelScene().getDimensions().rows();
        worldOffset = WorldOffset.of(
            x / (float) TILE_SPRITE_SIZE,
            (rows - 1) - top / (float) TILE_SPRITE_SIZE,
            Z_DEPTH_POOF
        );
        gameEngine.getScreenPixelGrid().place(half, worldOffset.x(), worldOffset.y(), worldOffset.z());
    }
}
