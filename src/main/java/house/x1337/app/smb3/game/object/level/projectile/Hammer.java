package house.x1337.app.smb3.game.object.level.projectile;

import com.jme3.scene.Geometry;
import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.object.level.LevelObjectType;
import house.x1337.app.smb3.game.object.level.enemy.brother.base.ThrowingBrotherFamilyEnemy;
import house.x1337.app.smb3.model.game.ColorVariant;
import house.x1337.app.smb3.model.game.Dimensions;
import house.x1337.app.smb3.model.game.DimensionsPixels;
import house.x1337.app.smb3.model.game.motion.FixedPointVelocity;
import house.x1337.app.smb3.model.game.motion.PixelPosition;
import lombok.Data;
import lombok.RequiredArgsConstructor;

import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static house.x1337.app.smb3.enumeration.LevelObjectTypeMultiTiled.HAMMER;
import static house.x1337.app.smb3.model.game.Dimensions.fullTile;

/**
 * A hammer: held in the thrower's hand for a moment, then thrown up and towards the player in an arc, spinning, through
 * the terrain. See kb/throwing-brothers.md, "The hammer".
 */
@Data
@Prototype
@RequiredArgsConstructor
public final class Hammer implements ThrownProjectile {
    public static final int FRAME_COUNT = 8;
    public static final int FRAME_TICKS = 4;
    public static final int GRAVITY = 2;
    public static final int HOLD_TICKS = 15;
    public static final int MAX_FALL_SPEED = 110;
    public static final int SPRITE_WIDTH_PIXELS = 16;
    public static final int THROW_X_SPEED = 18;
    public static final int THROW_Y_VELOCITY = -48;
    private static final Dimensions SPRITE_DIMENSIONS = fullTile("Hammer");
    private static final DimensionsPixels SPRITE_PIXELS = new DimensionsPixels(
        SPRITE_WIDTH_PIXELS,
        SPRITE_HEIGHT_PIXELS
    );

    private final HammerAnimator animator = getBean(HammerAnimator.class);
    private final LevelObjectType type = HAMMER;
    private final Dimensions spriteDimensions = SPRITE_DIMENSIONS;
    private final DimensionsPixels spritePixels = SPRITE_PIXELS;
    private final GameEngine gameEngine;
    private ColorVariant colorVariant = ColorVariant.DEFAULT;

    private FixedPointVelocity velocity;
    private Geometry spriteGeometry;
    private PixelPosition position;
    private ThrowingBrotherFamilyEnemy thrower;
    private boolean expired;
    private int holdTicks;
    private int spinCounter;

    /** Puts the hammer in the thrower's hand, aimed at one side; it leaves the hand the way he faces by then. */
    public void throwFrom(
        final ThrowingBrotherFamilyEnemy thrower,
        final boolean towardsTheRight
    ) {
        this.thrower = thrower;
        position = thrower.figureTopLeft();
        velocity = new FixedPointVelocity(towardsTheRight ? THROW_X_SPEED : -THROW_X_SPEED, THROW_Y_VELOCITY);
        holdTicks = HOLD_TICKS;
    }

    @Override
    public Geometry buildSprite() {
        return animator.buildSprite(this);
    }

    @Override
    public void refreshFrame() {
        animator.applyCurrentFrame(this);
    }

    @Override
    public boolean isHeld() {
        return holdTicks > 0;
    }

    @Override
    public void advance(final int frameCounter) {
        if (holdTicks > 0) {
            holdTicks--;
            followTheHand();
            return;
        }
        spinCounter++;
        position = position.stepped(velocity);
        if (velocity.y() < MAX_FALL_SPEED) {
            velocity = velocity.plusY(GRAVITY);
        }
    }

    public int frameIndex() {
        return spinCounter / FRAME_TICKS % FRAME_COUNT;
    }

    /** The pictures show the hammer thrown to the right. */
    @Override
    public boolean isFlippedHorizontally() {
        return velocity.movingLeft();
    }

    @Override
    public boolean isFlippedVertically() {
        return false;
    }

    /** Sits in the hand and turns with the thrower; a thrower beaten or partly off the screen drops it for good. */
    private void followTheHand() {
        if (thrower.isDefeated() || thrower.isExpired() || thrower.isHorizontallyOffScreen()) {
            expired = true;
            return;
        }
        position = thrower.handPosition();
        if (velocity.movingLeft() == thrower.isFacingRight()) {
            velocity = velocity.negatedX();
        }
    }
}
