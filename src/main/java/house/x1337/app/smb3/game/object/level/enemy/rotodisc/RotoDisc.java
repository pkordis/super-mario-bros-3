package house.x1337.app.smb3.game.object.level.enemy.rotodisc;

import com.jme3.scene.Geometry;
import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.enumeration.Reward;
import house.x1337.app.smb3.enumeration.enemy.RotoDiscDirection;
import house.x1337.app.smb3.enumeration.enemy.RotoDiscMode;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.object.level.LevelObjectType;
import house.x1337.app.smb3.game.object.level.enemy.base.EnemyLevelObject;
import house.x1337.app.smb3.game.object.level.enemy.rotodisc.animator.RotoDiscAnimator;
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

import static house.x1337.app.smb3.GameConstants.Z_DEPTH_ENEMY;
import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static house.x1337.app.smb3.enumeration.LevelObjectTypeMultiTiled.ROTO_DISC;
import static house.x1337.app.smb3.enumeration.enemy.EnemyMode.MODE_ATTRIBUTE;
import static house.x1337.app.smb3.enumeration.enemy.RotoDiscDirection.CLOCK_WISE;
import static house.x1337.app.smb3.enumeration.enemy.RotoDiscDirection.DIRECTION_ATTRIBUTE;
import static house.x1337.app.smb3.enumeration.enemy.RotoDiscMode.NORMAL;
import static house.x1337.app.smb3.model.game.motion.FixedPointVelocity.STILL;

/**
 * The Roto-Disc: a disc of fire circling the tile it is placed on, clockwise unless its data says
 * {@code COUNTER_CLOCK_WISE}. It goes through the terrain, hurts whoever touches it, and nothing a player throws,
 * kicks or swings harms it. See kb/fortress.md, "The Roto-Disc".
 */
@Data
@Prototype
@RequiredArgsConstructor
public final class RotoDisc implements EnemyLevelObject {
    public static final int COLOUR_PERIOD_SHIFT = 2;
    public static final int COLOURS = 4;
    public static final int FIRST_CYCLE_COLOUR = 1;
    public static final int TICK_WRAP = 255;
    private static final int BOUNDING_BOX_LEFT_OFFSET = 1;
    private static final int BOUNDING_BOX_TOP_OFFSET = 2;
    private static final DimensionsPixels BOUNDS_PIXELS = new DimensionsPixels(13, 8);
    private static final Dimensions SPRITE_DIMENSIONS = Dimensions.fullTile("RotoDisc");

    private final RotoDiscAnimator animator = getBean(RotoDiscAnimator.class);
    private final LevelObjectType type = ROTO_DISC;
    private final Dimensions spriteDimensions = SPRITE_DIMENSIONS;
    private final DimensionsPixels boundsPixels = BOUNDS_PIXELS;
    private final GameEngine gameEngine;
    private final Coordinates offset;
    private ColorVariant colorVariant = ColorVariant.DEFAULT;

    private FixedPointVelocity velocity = STILL;
    private Geometry spriteGeometry;
    private PixelPosition pivot;
    private PixelPosition position;
    private Reward pendingScoreReward;
    private RotoDiscDirection direction = CLOCK_WISE;
    private RotoDiscMode mode = NORMAL;
    private RotoDiscOrbit orbit;
    private boolean expired;
    private boolean spawnedIntoScene;
    private float baseDepth = Z_DEPTH_ENEMY;

    @PostConstruct
    public void init() {
        position = PixelPosition.ofTile(offset);
    }

    @Override
    public void configure(final LevelObjectData data) {
        data.findColorVariant().ifPresent(variant -> colorVariant = variant);
        mode = data.getEnum(RotoDiscMode.class, MODE_ATTRIBUTE).orElse(NORMAL);
        direction = data.getEnum(RotoDiscDirection.class, DIRECTION_ATTRIBUTE).orElse(CLOCK_WISE);
    }

    /** The disc starts due west of the pivot, the tile it was placed on, when it comes into the scene. */
    @Override
    public void spawnIntoScene() {
        if (spawnedIntoScene) {
            return;
        }
        spawnedIntoScene = true;
        pivot = position;
        orbit = new RotoDiscOrbit(direction);
        followTheOrbit();
        spriteGeometry = animator.buildSprite(this);
        gameEngine.getRootNode().attachChild(spriteGeometry);
        positionSprite();
    }

    @Override
    public void motionUpdate() {
        if (expired) {
            return;
        }
        orbit.advance();
        followTheOrbit();
        animator.applyCurrentFrame(this);
        positionSprite();
    }

    private void followTheOrbit() {
        position = pivot.plus(orbit.offsetX(), orbit.offsetY());
    }

    /** @return which of its two pictures the disc shows: they alternate on every tick */
    public int frameIndex() {
        return gameEngine.getLevelFrameCounter().getTicks() & 1;
    }

    /** @return which of its four colours the disc shows, 0 being the player's suit's: each lasts four ticks */
    public int colourIndex() {
        final int cycle = (gameEngine.getLevelFrameCounter().getTicks() & TICK_WRAP) >> COLOUR_PERIOD_SHIFT;
        return cycle == 0 ? FIRST_CYCLE_COLOUR : cycle % COLOURS;
    }

    @Override
    public AxisAlignedBoundingBox getBounds() {
        return AxisAlignedBoundingBox.ofSize(
            position.plus(BOUNDING_BOX_LEFT_OFFSET, BOUNDING_BOX_TOP_OFFSET),
            BOUNDS_PIXELS
        );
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
    public boolean isKilledByRammedObject() {
        return false;
    }

    @Override
    public boolean isWeaponImmune() {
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

    private void positionSprite() {
        final WorldOffset worldOffset = pixelToWorldOffset(position);
        if (worldOffset != null) {
            getScreenPixelGrid().place(spriteGeometry, worldOffset.x(), worldOffset.y(), worldOffset.z());
        }
    }
}
