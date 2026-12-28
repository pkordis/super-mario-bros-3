package house.x1337.app.smb3.game.object.level.effect;

import com.jme3.scene.Geometry;
import com.jme3.scene.Spatial;
import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.enumeration.WaterProbe;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.object.level.MotionManager;
import house.x1337.app.smb3.model.ImageResource;
import house.x1337.app.smb3.model.game.Dimensions;
import house.x1337.app.smb3.model.game.collision.AxisAlignedBoundingBox;
import house.x1337.app.smb3.util.GameRenderer;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;

import java.util.concurrent.ThreadLocalRandom;

import static house.x1337.app.smb3.GameConstants.TILE_SIZE_GAME_UNITS;
import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.GameConstants.Z_DEPTH_WATER_BUBBLE;

/**
 * The bubbles in water: up to {@value #PLAYER_SLOTS} breathed out by the player or thrown up by their splash, and one
 * thrown up by an object's splash, in its own slot. A bubble pops once the tile just below it is no longer water, or it
 * leaves the screen. While gameplay is halted the bubbles stand still, but still pop. Each slot is skipped on one tick
 * in four, so the bubbles flicker. See kb/water.md, "Bubbles".
 */
@Getter
@Singleton
@RequiredArgsConstructor
public final class WaterBubbleMotionManager implements MotionManager, GameRenderer {
    static final int FLICKER_TICKS = 4;
    static final int OBJECT_SLOT = 3;
    static final int OBJECT_START_COUNT = 128;
    static final int PLAYER_SLOTS = 3;
    static final int RANDOM_START_BIT = 16;
    static final int SCREEN_BOTTOM_PIXELS = 200;
    static final int SCREEN_RIGHT_PIXELS = 248;
    private static final Dimensions BUBBLE_DIMENSIONS = new Dimensions(
        "WaterBubble",
        TILE_SIZE_GAME_UNITS / 2,
        TILE_SIZE_GAME_UNITS
    );

    private final WaterBubble[] bubbles = new WaterBubble[PLAYER_SLOTS + 1];
    private final Geometry[] geometries = new Geometry[PLAYER_SLOTS + 1];
    private GameEngine gameEngine;

    @Value("classpath:/sprites/effect/bubble/bubble.png")
    private ImageResource bubbleImage;

    /**
     * Starts a bubble in the first free player slot, the last one first, at level pixels {@code x}, {@code y}.
     */
    public void spawnPlayerBubble(final GameEngine gameEngine, final int x, final int y) {
        for (int slot = PLAYER_SLOTS - 1; slot >= 0; slot--) {
            if (bubbles[slot] == null) {
                place(gameEngine, slot, new WaterBubble(x, y, randomStartCount()));
                return;
            }
        }
    }

    /** Starts a bubble in the player slot {@code slot}, if it is free, as a splash does for each of its bubbles. */
    public void spawnPlayerBubbleIn(final GameEngine gameEngine, final int slot, final int x, final int y) {
        if (bubbles[slot] == null) {
            place(gameEngine, slot, new WaterBubble(x, y, randomStartCount()));
        }
    }

    /** Starts the bubble an object's splash throws up, unless the one it threw before is still rising. */
    public void spawnObjectBubble(final GameEngine gameEngine, final int x, final int y) {
        if (bubbles[OBJECT_SLOT] == null) {
            place(gameEngine, OBJECT_SLOT, new WaterBubble(x, y, OBJECT_START_COUNT));
        }
    }

    @Override
    public void update() {
        advance(true);
    }

    @Override
    public void updateWhileHalted() {
        advance(false);
    }

    @Override
    public void reset() {
        for (int slot = 0; slot < bubbles.length; slot++) {
            remove(slot);
        }
    }

    int randomStartCount() {
        return ThreadLocalRandom.current().nextInt(256) | RANDOM_START_BIT;
    }

    private void advance(final boolean rising) {
        for (int slot = 0; slot < bubbles.length; slot++) {
            final WaterBubble bubble = bubbles[slot];
            if (bubble == null) {
                continue;
            }
            if (rising) {
                bubble.rise();
            }
            if (isPopped(bubble)) {
                remove(slot);
            } else {
                draw(slot, bubble);
            }
        }
    }

    private boolean isPopped(final WaterBubble bubble) {
        final int levelTicks = gameEngine.getLevelFrameCounter().getTicks();
        final AxisAlignedBoundingBox screen = gameEngine.getCameraState().getActiveObjectRegion(0);
        return gameEngine.getCollisionGrid().probeWater(bubble.getX(), bubble.popProbeY()) != WaterProbe.WATER
            || bubble.getY() - screen.top() >= SCREEN_BOTTOM_PIXELS
            || bubble.getX() + bubble.wobble(levelTicks) - screen.left() >= SCREEN_RIGHT_PIXELS;
    }

    private void place(final GameEngine gameEngine, final int slot, final WaterBubble bubble) {
        this.gameEngine = gameEngine;
        remove(slot);
        bubbles[slot] = bubble;
        geometries[slot] = fromTexture(gameEngine.getAssetManager(), bubbleImage.asTexture(), BUBBLE_DIMENSIONS);
        gameEngine.getRootNode().attachChild(geometries[slot]);
        draw(slot, bubble);
    }

    private void draw(final int slot, final WaterBubble bubble) {
        final int levelTicks = gameEngine.getLevelFrameCounter().getTicks();
        final Geometry geometry = geometries[slot];
        if ((levelTicks % FLICKER_TICKS) + slot == FLICKER_TICKS - 1) {
            geometry.setCullHint(Spatial.CullHint.Always);
            return;
        }
        geometry.setCullHint(Spatial.CullHint.Inherit);
        final int rows = gameEngine.getLevelScene().getDimensions().rows();
        gameEngine.getScreenPixelGrid().place(
            geometry,
            (bubble.getX() + bubble.wobble(levelTicks)) / (float) TILE_SPRITE_SIZE,
            (rows - 1) - bubble.getY() / (float) TILE_SPRITE_SIZE,
            Z_DEPTH_WATER_BUBBLE
        );
    }

    private void remove(final int slot) {
        if (geometries[slot] != null && gameEngine != null) {
            gameEngine.getRootNode().detachChild(geometries[slot]);
        }
        geometries[slot] = null;
        bubbles[slot] = null;
    }
}
