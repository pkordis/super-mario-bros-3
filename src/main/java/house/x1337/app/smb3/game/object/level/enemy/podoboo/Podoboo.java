package house.x1337.app.smb3.game.object.level.enemy.podoboo;

import com.jme3.scene.Geometry;
import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.enumeration.Reward;
import house.x1337.app.smb3.enumeration.enemy.PodobooDirection;
import house.x1337.app.smb3.enumeration.enemy.PodobooMode;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.object.level.effect.SplashMotionManager;
import house.x1337.app.smb3.game.object.level.LevelObjectType;
import house.x1337.app.smb3.game.object.level.enemy.base.EnemyLevelObject;
import house.x1337.app.smb3.game.object.level.enemy.motion.EnemyKnockMotion;
import house.x1337.app.smb3.game.object.level.enemy.podoboo.animator.PodobooAnimator;
import house.x1337.app.smb3.game.object.level.lava.LavaLevelObject;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.model.game.ColorVariant;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.Dimensions;
import house.x1337.app.smb3.model.game.DimensionsPixels;
import house.x1337.app.smb3.model.game.WorldOffset;
import house.x1337.app.smb3.model.game.collision.AxisAlignedBoundingBox;
import house.x1337.app.smb3.model.game.motion.FixedPointVelocity;
import house.x1337.app.smb3.model.game.motion.PixelPosition;
import house.x1337.app.smb3.model.service.LevelObjectData;
import jakarta.annotation.PostConstruct;
import lombok.Data;
import lombok.RequiredArgsConstructor;

import java.util.Random;
import java.util.random.RandomGenerator;

import static com.jme3.scene.Spatial.CullHint.Always;
import static com.jme3.scene.Spatial.CullHint.Inherit;
import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.GameConstants.Z_DEPTH_ENEMY;
import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static house.x1337.app.smb3.enumeration.LevelObjectTypeMultiTiled.PODOBOO;
import static house.x1337.app.smb3.enumeration.enemy.EnemyMode.MODE_ATTRIBUTE;
import static house.x1337.app.smb3.enumeration.enemy.PodobooDirection.DIRECTION_ATTRIBUTE;
import static house.x1337.app.smb3.enumeration.enemy.PodobooDirection.HIGH_TO_LOW;
import static house.x1337.app.smb3.enumeration.enemy.PodobooDirection.LOW_TO_HIGH;
import static house.x1337.app.smb3.enumeration.enemy.PodobooMode.FORTRESS;
import static house.x1337.app.smb3.game.object.level.enemy.motion.EnemyKnockMotion.shellKill;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static house.x1337.app.smb3.model.game.motion.FixedPointVelocity.STILL;
import static java.lang.Math.floor;

/**
 * The Podoboo, a fireball living in the lava. {@code LOW_TO_HIGH} (the default) falls from where it is placed into the
 * lava, hides, and leaps back up to that height; {@code HIGH_TO_LOW} drops from where it is placed, by the ceiling,
 * and climbs back to hide there. It hurts whoever touches it and cannot be stomped, burnt or tail-whipped; a star or
 * a shell knocks it out. It splashes as it drops into the lava and as it leaps out. See kb/fortress.md, "The Podoboo".
 */
@Data
@Prototype
@RequiredArgsConstructor
public final class Podoboo implements EnemyLevelObject {
    public static final int CEILING_DROP_Y_VELOCITY = 88;
    public static final int CEILING_PULL = 2;
    public static final int CEILING_TOP_RISE_Y_VELOCITY = -111;
    public static final int FRAME_COUNT = 3;
    public static final int FRAME_PERIOD_MASK = 3;
    public static final int GRAVITY = 2;
    public static final int HIDE_TICKS_BASE = 64;
    public static final int HIDE_TICKS_SPREAD = 64;
    public static final int LAVA_PROBE_X = 3;
    public static final int MAX_FALL_Y_VELOCITY = 112;
    public static final int SPLASH_RAISE_PIXELS = 4;
    public static final int[] LEAP_Y_VELOCITY_BY_DEPTH = {
        -16, -36, -48, -56, -64, -72, -78, -84, -90, -96, -102, -106, -110, -116, -120, -124, -128
    };
    private static final int BOUNDING_BOX_LEFT_OFFSET = 1;
    private static final int BOUNDING_BOX_TOP_OFFSET = 2;
    private static final DimensionsPixels BOUNDS_PIXELS = new DimensionsPixels(13, 8);
    private static final Dimensions SPRITE_DIMENSIONS = Dimensions.fullTile("Podoboo");

    private final PodobooAnimator animator = getBean(PodobooAnimator.class);
    private final SplashMotionManager splashes = getBean(SplashMotionManager.class);
    private final LevelObjectType type = PODOBOO;
    private final Dimensions spriteDimensions = SPRITE_DIMENSIONS;
    private final DimensionsPixels boundsPixels = BOUNDS_PIXELS;
    private final GameEngine gameEngine;
    private final Coordinates offset;
    private ColorVariant colorVariant = ColorVariant.DEFAULT;

    private EnemyKnockMotion knockMotion;
    private FixedPointVelocity velocity = STILL;
    private Geometry spriteGeometry;
    private PixelPosition position;
    private PodobooDirection direction = LOW_TO_HIGH;
    private PodobooMode mode = FORTRESS;
    private RandomGenerator random = new Random();
    private Reward pendingScoreReward;
    private boolean expired;
    private boolean spawnedIntoScene;
    private double originY;
    private float baseDepth = Z_DEPTH_ENEMY;
    private int frameIndex;
    private int hiddenTicks;

    @PostConstruct
    public void init() {
        position = PixelPosition.ofTile(offset);
    }

    @Override
    public void configure(final LevelObjectData data) {
        data.findColorVariant().ifPresent(variant -> colorVariant = variant);
        mode = data.getEnum(PodobooMode.class, MODE_ATTRIBUTE).orElse(FORTRESS);
        direction = data.getEnum(PodobooDirection.class, DIRECTION_ATTRIBUTE).orElse(LOW_TO_HIGH);
        position = PixelPosition.ofTile(offset).plus(direction.getShiftX(), 0);
    }

    @Override
    public void spawnIntoScene() {
        if (spawnedIntoScene) {
            return;
        }
        spawnedIntoScene = true;
        originY = position.y();
        spriteGeometry = animator.buildSprite(this);
        gameEngine.getRootNode().attachChild(spriteGeometry);
        positionSprite();
    }

    @Override
    public void motionUpdate() {
        if (expired) {
            return;
        }
        if (knockMotion != null) {
            knockMotion.advance();
            position = position.stepped(knockMotion.getStepVelocity());
            animator.applyCurrentFrame(this);
            positionSprite();
            return;
        }
        if (hiddenTicks > 0) {
            hiddenTicks--;
        }
        if (isOutOfSight()) {
            if (hiddenTicks == 1) {
                getReadyToComeOut();
            }
            positionSprite();
            return;
        }
        if ((gameEngine.getLevelFrameCounter().getTicks() & FRAME_PERIOD_MASK) == 0) {
            frameIndex = (frameIndex + 1) % FRAME_COUNT;
        }
        if (direction == HIGH_TO_LOW) {
            dropFromTheCeiling();
        } else {
            leapOutOfTheLava();
        }
        animator.applyCurrentFrame(this);
        positionSprite();
    }

    /** On its last tick out of sight it starts its drop from the ceiling, or splashes as it is about to leap out. */
    private void getReadyToComeOut() {
        if (direction == HIGH_TO_LOW) {
            velocity = velocity.withY(CEILING_DROP_Y_VELOCITY);
        } else {
            splashes.splashAt(gameEngine, position.x(), position.y());
        }
    }

    /** Falls into the lava with a splash, hides in it, and leaps back to about the height it fell from. */
    private void leapOutOfTheLava() {
        if (!velocity.rising() && isLavaUnderneath()) {
            final int depth = (int) floor((position.y() - originY) / TILE_SPRITE_SIZE);
            final int row = Math.clamp(depth, 0, LEAP_Y_VELOCITY_BY_DEPTH.length - 1);
            velocity = velocity.withY(LEAP_Y_VELOCITY_BY_DEPTH[row]);
            splashes.splashAt(gameEngine, position.x(), position.y() - SPLASH_RAISE_PIXELS);
            hideForAWhile();
            return;
        }
        position = position.steppedY(velocity);
        if (velocity.rising() || velocity.y() < MAX_FALL_Y_VELOCITY) {
            velocity = velocity.plusY(GRAVITY);
        }
    }

    /** Drops from the ceiling, slowing down, and climbs back past where it started to hide there. */
    private void dropFromTheCeiling() {
        if (velocity.rising() && position.y() < originY) {
            hideForAWhile();
        }
        position = position.steppedY(velocity);
        if (velocity.y() >= CEILING_TOP_RISE_Y_VELOCITY) {
            velocity = velocity.plusY(-CEILING_PULL);
        }
    }

    private void hideForAWhile() {
        hiddenTicks = HIDE_TICKS_BASE + random.nextInt(HIDE_TICKS_SPREAD);
    }

    private boolean isLavaUnderneath() {
        final Coordinates cell = of(
            (int) floor((position.x() + LAVA_PROBE_X) / TILE_SPRITE_SIZE),
            (int) floor((position.y() + TILE_SPRITE_SIZE) / TILE_SPRITE_SIZE)
        );
        return getCollisionGrid().getLevelObjectAt(cell) instanceof final LavaLevelObject lava && lava.isSurface();
    }

    public boolean isOutOfSight() {
        return hiddenTicks > 0;
    }

    /** @return whether it shows its falling picture: moving down, standing still, or knocked out */
    public boolean isShownFalling() {
        return knockMotion != null || !velocity.rising();
    }

    @Override
    public AxisAlignedBoundingBox getBounds() {
        return AxisAlignedBoundingBox.ofSize(
            position.plus(BOUNDING_BOX_LEFT_OFFSET, BOUNDING_BOX_TOP_OFFSET),
            BOUNDS_PIXELS
        );
    }

    @Override
    public boolean isHittable() {
        return knockMotion == null && !isOutOfSight();
    }

    @Override
    public boolean isDefeated() {
        return knockMotion != null;
    }

    /** It goes through the terrain, so no slope lifts its picture. */
    @Override
    public double slopeDrawOffsetPixels(final PixelPosition drawPosition) {
        return 0;
    }

    @Override
    public boolean canBeStomped() {
        return false;
    }

    @Override
    public boolean isFireImmune() {
        return true;
    }

    @Override
    public void hurt(final LevelScenePlayer levelScenePlayer) {
        if (canHurtPlayer()) {
            levelScenePlayer.getHurtBy(this);
        }
    }

    @Override
    public void onCollisionFromAbove(final LevelScenePlayer levelScenePlayer) {
        hurt(levelScenePlayer);
    }

    @Override
    public void onCollisionFromBelow(final LevelScenePlayer levelScenePlayer) {
        hurt(levelScenePlayer);
    }

    @Override
    public void onPlayerOverlap(final LevelScenePlayer levelScenePlayer) {
        hurt(levelScenePlayer);
    }

    @Override
    public void onStruckByKickedObject(final int knockXVelocityFixedPoint) {
        if (isHittable()) {
            knockMotion = shellKill(knockXVelocityFixedPoint);
        }
    }

    private void positionSprite() {
        if (spriteGeometry == null) {
            return;
        }
        spriteGeometry.setCullHint(isOutOfSight() ? Always : Inherit);
        final WorldOffset worldOffset = pixelToWorldOffset(position);
        if (worldOffset != null) {
            getScreenPixelGrid().place(spriteGeometry, worldOffset.x(), worldOffset.y(), worldOffset.z());
        }
    }
}
