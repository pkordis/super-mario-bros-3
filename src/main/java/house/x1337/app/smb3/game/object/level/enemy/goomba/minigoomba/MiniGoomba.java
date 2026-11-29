package house.x1337.app.smb3.game.object.level.enemy.goomba.minigoomba;

import com.jme3.scene.Geometry;
import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.object.level.ActiveLevelObject;
import house.x1337.app.smb3.game.object.level.LevelObjectType;
import house.x1337.app.smb3.game.object.level.enemy.goomba.minigoomba.animator.MiniGoombaAnimator;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.Dimensions;
import house.x1337.app.smb3.model.game.DimensionsPixels;
import house.x1337.app.smb3.model.game.collision.AxisAlignedBoundingBox;
import house.x1337.app.smb3.model.game.motion.FixedPointVelocity;
import house.x1337.app.smb3.model.game.motion.PixelPosition;
import house.x1337.app.smb3.model.game.player.PlayerRuntimeState;
import lombok.Data;
import lombok.RequiredArgsConstructor;

import java.util.concurrent.ThreadLocalRandom;

import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.GameConstants.Z_DEPTH_PROJECTILE;
import static house.x1337.app.smb3.GameConstants.Z_OFFSET_CARRIED_BEHIND_PLAYER;
import static house.x1337.app.smb3.GameConstants.Z_OFFSET_CARRIED_IN_FRONT_OF_PLAYER;
import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static house.x1337.app.smb3.enumeration.LevelObjectTypeMultiTiled.MINI_GOOMBA;
import static house.x1337.app.smb3.game.object.level.enemy.goomba.minigoomba.MiniGoomba.Phase.CLINGING;
import static house.x1337.app.smb3.game.object.level.enemy.goomba.minigoomba.MiniGoomba.Phase.DEAD;
import static house.x1337.app.smb3.game.object.level.enemy.goomba.minigoomba.MiniGoomba.Phase.FALLING;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static house.x1337.app.smb3.model.game.Dimensions.halfTileWidth;
import static house.x1337.app.smb3.model.game.motion.FixedPointVelocity.STILL;
import static java.lang.Math.floor;

/**
 * A mini-goomba dropped by a Para-Goomba: it sways down towards the player, clings to them and orbits them until
 * they have shaken it off. See kb/mini-goomba.md.
 *
 * <p>Its position is the origin of the 8x16 cell its sprite fills. Most of the figure is in the cell's lower half.
 */
@Data
@Prototype
@RequiredArgsConstructor
public final class MiniGoomba implements ActiveLevelObject {
    public static final int CLING_WAVE_PERIOD = 32;
    public static final int CLING_WAVE_PEAK = 16;
    public static final int CLING_X_OFFSET_PIXELS = -3;
    public static final int COMPACT_Y_OFFSET_PIXELS = 8;
    public static final int DEAD_GRAVITY_FIXED_POINT = 2;
    public static final int DEAD_MAX_FALL_FIXED_POINT = 110;
    public static final int DEAD_THROW_X_VELOCITY_FIXED_POINT = 8;
    public static final int DEAD_THROW_Y_VELOCITY_FIXED_POINT = -32;
    public static final int FALL_MAX_Y_VELOCITY_FIXED_POINT = 16;
    public static final int FLIP_PERIOD_MASK = 8;
    public static final int RING_PHASE_TICKS = 16;
    public static final int STICKINESS_MAX = 5;
    public static final int STICKINESS_REGAIN_MASK = 15;
    public static final int SWAY_LIMIT_FIXED_POINT = 16;
    private static final int CELL_HEIGHT_PIXELS = 16;
    private static final int HIT_WIDTH_PIXELS = 16;
    private static final int HIT_X_OFFSET_PIXELS = 6;
    private static final int HIT_Y_OFFSET_PIXELS = 8;
    private static final int LARGE_PLAYER_HIT_HEIGHT_PIXELS = 22;
    private static final int LARGE_PLAYER_Y_OFFSET_PIXELS = 10;
    private static final int SMALL_PLAYER_HIT_HEIGHT_PIXELS = 16;
    private static final int SMALL_PLAYER_Y_OFFSET_PIXELS = 18;
    private static final int SPRITE_PIXELS = 8;
    private static final Dimensions SPRITE_DIMENSIONS = halfTileWidth("MiniGoomba");
    private static final DimensionsPixels BOUNDS_PIXELS = new DimensionsPixels(SPRITE_PIXELS, SPRITE_PIXELS);

    private final MiniGoombaAnimator animator = getBean(MiniGoombaAnimator.class);
    private final LevelObjectType type = MINI_GOOMBA;
    private final Dimensions spriteDimensions = SPRITE_DIMENSIONS;
    private final GameEngine gameEngine;

    private FixedPointVelocity velocity = STILL;
    private Geometry spriteGeometry;
    private LevelScenePlayer host;
    private Phase phase = FALLING;
    private PixelPosition position;
    private boolean expired;
    private int clingTicks;
    private int ringIndex;
    private int shakeInputsSeen;
    private int stickiness;
    private int swayTicks;
    private int ticks;

    public enum Phase {
        FALLING,
        CLINGING,
        DEAD
    }

    public void spawnIntoScene(final PixelPosition origin) {
        position = origin;
        spriteGeometry = animator.buildSprite(this);
        gameEngine.getRootNode().attachChild(spriteGeometry);
        positionSprite();
    }

    /** Advances it one tick: it sways down, orbits its host, or tumbles away, whichever it is doing. */
    public void tick() {
        ticks++;
        switch (phase) {
            case FALLING -> fall();
            case CLINGING -> orbitHost();
            case DEAD -> tumble();
        }
        positionSprite();
    }

    public boolean isFalling() {
        return phase == FALLING;
    }

    public boolean isClinging() {
        return phase == CLINGING;
    }

    public boolean isDead() {
        return phase == DEAD;
    }

    public void clingTo(
        final LevelScenePlayer player,
        final int ringIndex
    ) {
        phase = CLINGING;
        host = player;
        stickiness = STICKINESS_MAX;
        shakeInputsSeen = player.getRuntimeState().getShakeInputs();
        clingTicks = 0;
        this.ringIndex = ringIndex;
    }

    /** It lets go of the player and is thrown off, to fall out of the level. */
    public void shakeOff() {
        phase = DEAD;
        host = null;
        velocity = new FixedPointVelocity(
            ThreadLocalRandom.current().nextBoolean()
                ? DEAD_THROW_X_VELOCITY_FIXED_POINT
                : -DEAD_THROW_X_VELOCITY_FIXED_POINT,
            DEAD_THROW_Y_VELOCITY_FIXED_POINT
        );
    }

    public boolean overlaps(final LevelScenePlayer player) {
        final boolean compact = isCompact(player);
        final int yOffset = compact ? SMALL_PLAYER_Y_OFFSET_PIXELS : LARGE_PLAYER_Y_OFFSET_PIXELS;
        final int height = compact ? SMALL_PLAYER_HIT_HEIGHT_PIXELS : LARGE_PLAYER_HIT_HEIGHT_PIXELS;
        final int dy = pixelY() + HIT_Y_OFFSET_PIXELS - (int) floor(player.getPosition().getY()) - yOffset;
        final int dx = pixelX() + HIT_X_OFFSET_PIXELS - (int) floor(player.getPosition().getX());
        return dy >= 0 && dy < height && dx >= 0 && dx < HIT_WIDTH_PIXELS;
    }

    public boolean isFlippedHorizontally() {
        return animator.isFlippedHorizontally(ticks);
    }

    public boolean isFlippedVertically() {
        return phase == DEAD;
    }

    private void fall() {
        position = position.stepped(velocity);
        if (velocity.y() < FALL_MAX_Y_VELOCITY_FIXED_POINT) {
            velocity = velocity.plusY(1);
        }
        final boolean accelerating = (swayTicks & 1) == 0;
        velocity = velocity.plusX(accelerating ? 1 : -1);
        if (velocity.x() == (accelerating ? SWAY_LIMIT_FIXED_POINT : -SWAY_LIMIT_FIXED_POINT)) {
            swayTicks++;
        }
    }

    private void tumble() {
        position = position.stepped(velocity);
        if (velocity.y() < DEAD_MAX_FALL_FIXED_POINT) {
            velocity = velocity.plusY(DEAD_GRAVITY_FIXED_POINT);
        }
    }

    private void orbitHost() {
        final PlayerRuntimeState runtimeState = host.getRuntimeState();
        final boolean regainTick = (gameEngine.getLevelFrameCounter().getTicks() & STICKINESS_REGAIN_MASK) == 0;
        if (stickiness < STICKINESS_MAX && regainTick) {
            stickiness++;
        }
        if (runtimeState.getShakeInputs() != shakeInputsSeen) {
            shakeInputsSeen = runtimeState.getShakeInputs();
            stickiness--;
            if (stickiness <= 0) {
                shakeOff();
                return;
            }
        }
        clingTicks++;
        final int yWave = wave((clingTicks >> 2) & (CLING_WAVE_PERIOD - 1));
        final int xWave = wave(clingTicks & (CLING_WAVE_PERIOD - 1));
        final int yOffset = isCompact(host) ? COMPACT_Y_OFFSET_PIXELS + (yWave >> 1) : yWave;
        position = new PixelPosition(
            floor(host.getPosition().getX()) + xWave + CLING_X_OFFSET_PIXELS,
            floor(host.getPosition().getY()) + yOffset
        );
    }

    private int wave(final int phase) {
        return phase < CLING_WAVE_PEAK ? phase : CLING_WAVE_PEAK - (phase & (CLING_WAVE_PEAK - 1));
    }

    private boolean isCompact(final LevelScenePlayer player) {
        return player.isSmall() || player.getRuntimeState().isDucking();
    }

    /**
     * Whether it is drawn in front of its host this tick: a clinging one passes in front of them for 16 ticks, behind
     * them for 16, and the ones in the ring are out of step with each other.
     */
    public boolean isInFrontOfHost() {
        return host != null && ((clingTicks + ringIndex * RING_PHASE_TICKS) / RING_PHASE_TICKS & 1) == 0;
    }

    /**
     * Draws the 8x16 sprite in its cell. A flip is a negative scale about the quad's bottom-left corner, so the
     * translation moves by the quad's size.
     */
    public void positionSprite() {
        if (spriteGeometry == null) {
            return;
        }
        final int rows = gameEngine.getLevelScene().getDimensions().rows();
        final boolean flippedHorizontally = isFlippedHorizontally();
        final boolean flippedVertically = isFlippedVertically();
        final float worldX = (float) pixelX() / TILE_SPRITE_SIZE;
        final float spriteBottom = (float) (pixelY() + CELL_HEIGHT_PIXELS) / TILE_SPRITE_SIZE;
        final float worldY = rows - spriteBottom - 1f / TILE_SPRITE_SIZE;
        spriteGeometry.setLocalScale(flippedHorizontally ? -1f : 1f, flippedVertically ? -1f : 1f, 1f);
        spriteGeometry.setLocalTranslation(
            flippedHorizontally ? worldX + spriteDimensions.width() : worldX,
            flippedVertically ? worldY + spriteDimensions.height() : worldY,
            depth()
        );
    }

    private float depth() {
        if (host == null) {
            return Z_DEPTH_PROJECTILE;
        }
        final float playerZ = host.getVisibility().getPlayerZ();
        return isInFrontOfHost()
            ? playerZ + Z_OFFSET_CARRIED_IN_FRONT_OF_PLAYER
            : playerZ - Z_OFFSET_CARRIED_BEHIND_PLAYER;
    }

    @Override
    public AxisAlignedBoundingBox getBounds() {
        return AxisAlignedBoundingBox.ofSize(position.plusY(SPRITE_PIXELS), BOUNDS_PIXELS);
    }

    @Override
    public Coordinates getOffset() {
        return of(position.column(), position.row());
    }

    @Override
    public void onCollisionWith(final LevelScenePlayer player) {
        // Never in the broad-phase: MiniGoombaMotionManager runs the player test.
    }

    private int pixelX() {
        return (int) floor(position.x());
    }

    private int pixelY() {
        return (int) floor(position.y());
    }
}
