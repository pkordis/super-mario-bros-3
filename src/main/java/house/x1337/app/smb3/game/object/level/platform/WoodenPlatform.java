package house.x1337.app.smb3.game.object.level.platform;

import com.jme3.scene.Geometry;
import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.enumeration.WoodenPlatformBehaviour;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.object.level.LevelObjectType;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.Dimensions;
import house.x1337.app.smb3.model.game.DimensionsPixels;
import house.x1337.app.smb3.model.game.collision.AxisAlignedBoundingBox;
import house.x1337.app.smb3.model.game.motion.FixedPointVelocity;
import house.x1337.app.smb3.model.game.motion.PixelPosition;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.util.GameRenderer;
import jakarta.annotation.PostConstruct;
import lombok.Data;
import lombok.RequiredArgsConstructor;

import java.util.ArrayList;
import java.util.List;

import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.GameConstants.Z_DEPTH_PLATFORM;
import static house.x1337.app.smb3.enumeration.LevelObjectTypeMultiTiled.WOODEN_PLATFORM_FREE_FALL;
import static house.x1337.app.smb3.model.game.motion.FixedPointVelocity.STILL;

/**
 * A wooden platform: a solid plank three tiles wide that the players stand on, drawn with its stamp's tiles. Without a
 * behavior it stays where it was placed. With one it moves sideways, and a platform that falls once stood on stops
 * on the tick a player first stands on it and from then on falls ever faster, whether anyone stays on it. An
 * oscillating one moves back and forth along its axis forever. See kb/wooden-platform.md.
 */
@Data
@Prototype
@RequiredArgsConstructor
public final class WoodenPlatform implements PlacedPlatform, GameRenderer {
    static final int WIDTH_PIXELS = 3 * TILE_SPRITE_SIZE;
    static final int HEIGHT_PIXELS = TILE_SPRITE_SIZE;
    static final int FALL_ACCELERATION = 1;
    private static final DimensionsPixels BOX = new DimensionsPixels(WIDTH_PIXELS, HEIGHT_PIXELS);
    private static final Dimensions SPRITE_DIMENSIONS = new Dimensions("WoodenPlatform", 3, 1);

    private final LevelObjectType type = WOODEN_PLATFORM_FREE_FALL;
    private final Dimensions spriteDimensions = SPRITE_DIMENSIONS;
    private final List<LevelScenePlayer> riders = new ArrayList<>();
    private final GameEngine gameEngine;
    private final Coordinates offset;

    private PixelPosition position;
    private PixelPosition drawnFrom;
    private FixedPointVelocity velocity = STILL;
    private WoodenPlatformBehaviour behaviour;
    private WoodenPlatformOscillation oscillation;
    private Tile[][] tiles;
    private Geometry spriteGeometry;
    private boolean spawnedIntoScene;
    private Runnable onRemoval = () -> { };

    @PostConstruct
    void init() {
        position = PixelPosition.ofTile(offset);
        drawnFrom = position;
    }

    /** Gives the platform its parts to be drawn with, and how it moves; {@code null} for none. */
    public void dress(final Tile[][] parts, final WoodenPlatformBehaviour movement) {
        this.tiles = parts;
        this.behaviour = movement;
        this.velocity = movement == null ? STILL : new FixedPointVelocity(movement.getHorizontalVelocity(), 0);
        this.oscillation = movement == null || movement.getOscillationAxis() == null
            ? null
            : new WoodenPlatformOscillation(movement.getOscillationAxis(), movement.getFullSpeedTicks());
    }

    public void spawnIntoScene() {
        if (spawnedIntoScene) {
            return;
        }
        spawnedIntoScene = true;
        spriteGeometry = buildSprite();
        gameEngine.getRootNode().attachChild(spriteGeometry);
        placeSprite(1);
    }

    /**
     * Moves the platform one tick, then carries the players standing on it and pushes back the others. A platform that
     * falls once stood on starts falling on the tick after a player first stands on it.
     */
    public void motionUpdate() {
        final boolean stoodOn = !riders.isEmpty();
        final PixelPosition previous = position;
        drawnFrom = position;
        if (oscillation != null) {
            velocity = oscillation.nextVelocity();
        }
        if (velocity.y() > MAX_FALL_FIXED_POINT) {
            velocity = velocity.withY(MAX_FALL_FIXED_POINT);
        }
        position = position.stepped(velocity);
        if (behaviour != null && behaviour.isFallsOnceStoodOn()) {
            if (velocity.y() != 0) {
                velocity = velocity.plusY(FALL_ACCELERATION);
            } else if (stoodOn) {
                velocity = new FixedPointVelocity(0, FALL_ACCELERATION);
            }
        }
        moveThePlayers(previous, riders, levelScenePlayers());
        riders.clear();
    }

    /** The quad's origin is its bottom-left corner, which sits on the platform's bottom edge. */
    @Override
    public void placeSprite(final double alpha) {
        if (spriteGeometry == null) {
            return;
        }
        final PixelPosition drawn = drawnFrom.towards(position, alpha);
        final int rows = gameEngine.getLevelScene().getDimensions().rows();
        final float worldX = (float) (drawn.x() / TILE_SPRITE_SIZE);
        final float worldY = (rows - 1) - (float) (drawn.y() / TILE_SPRITE_SIZE);
        getScreenPixelGrid().place(spriteGeometry, worldX, worldY, Z_DEPTH_PLATFORM);
    }

    @Override
    public void holdStill() {
        drawnFrom = position;
    }

    @Override
    public void carry(final LevelScenePlayer player) {
        if (!riders.contains(player)) {
            riders.add(player);
        }
    }

    @Override
    public AxisAlignedBoundingBox getBounds() {
        return AxisAlignedBoundingBox.ofSize(position, BOX);
    }

    @Override
    public void onCollisionWith(final LevelScenePlayer player) {
        // Nothing: the platform's contact with the players is made in its own update.
    }

    @Override
    public boolean canBeStomped() {
        return false;
    }

    private List<LevelScenePlayer> levelScenePlayers() {
        final List<LevelScenePlayer> players = new ArrayList<>();
        gameEngine.getAllPlayers().forEach(player -> {
            if (player instanceof final LevelScenePlayer levelScenePlayer) {
                players.add(levelScenePlayer);
            }
        });
        return players;
    }

    private Geometry buildSprite() {
        final int[] pixels = new int[WIDTH_PIXELS * HEIGHT_PIXELS];
        for (int column = 0; column < tiles[0].length; column++) {
            final int[] part = tiles[0][column] == null ? null : tiles[0][column].getArgbData();
            if (part == null) {
                continue;
            }
            for (int y = 0; y < TILE_SPRITE_SIZE; y++) {
                System.arraycopy(
                    part,
                    y * TILE_SPRITE_SIZE,
                    pixels,
                    y * WIDTH_PIXELS + column * TILE_SPRITE_SIZE,
                    TILE_SPRITE_SIZE
                );
            }
        }
        return fromTexture(gameEngine.getAssetManager(), loadTexture(pixels, BOX), SPRITE_DIMENSIONS);
    }
}
