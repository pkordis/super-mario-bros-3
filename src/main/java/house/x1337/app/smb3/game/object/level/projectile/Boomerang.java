package house.x1337.app.smb3.game.object.level.projectile;

import com.jme3.scene.Geometry;
import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.enumeration.SoundEffect;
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
import static house.x1337.app.smb3.enumeration.LevelObjectTypeMultiTiled.BOOMERANG;
import static house.x1337.app.smb3.model.game.Dimensions.fullTile;
import static java.lang.Math.floor;

/**
 * A boomerang: held in the thrower's hand, then thrown out, slowed down and sent back, rising and dipping on the way,
 * until its thrower catches it. See kb/throwing-brothers.md, "The boomerang".
 */
@Data
@Prototype
@RequiredArgsConstructor
public final class Boomerang implements ThrownProjectile {
    public static final int CATCH_BOX_PIXELS = 16;
    public static final int CATCH_X_OFFSET_PIXELS = 8;
    public static final int FIRST_UNROTATED_FRAME = 2;
    public static final int FRAME_MASK = 12;
    public static final int FRAME_SHIFT = 2;
    public static final int HOLD_TICKS = 15;
    public static final int OUTWARD_TICKS = 64;
    public static final int SPRITE_WIDTH_PIXELS = 16;
    public static final int THROW_X_SPEED = 32;
    public static final int THROW_Y_VELOCITY = -22;
    public static final int TURN_PAUSE_TICKS = 48;
    public static final int Y_SPEED_LIMIT = 18;
    private static final Dimensions SPRITE_DIMENSIONS = fullTile("Boomerang");
    private static final DimensionsPixels SPRITE_PIXELS = new DimensionsPixels(
        SPRITE_WIDTH_PIXELS,
        SPRITE_HEIGHT_PIXELS
    );

    private final BoomerangAnimator animator = getBean(BoomerangAnimator.class);
    private final LevelObjectType type = BOOMERANG;
    private final Dimensions spriteDimensions = SPRITE_DIMENSIONS;
    private final DimensionsPixels spritePixels = SPRITE_PIXELS;
    private final GameEngine gameEngine;
    private ColorVariant colorVariant = ColorVariant.DEFAULT;

    private FixedPointVelocity velocity;
    private Geometry spriteGeometry;
    private PixelPosition position;
    private ThrowingBrotherFamilyEnemy thrower;
    private boolean expired;
    private boolean returning;
    private int holdTicks;
    private int spinCounter;
    private int turnCount;
    private int turnTimer;
    private int verticalPhase;

    /**
     * Puts the boomerang in the thrower's hand, aimed at one side; it leaves the hand after {@value #HOLD_TICKS}
     * ticks, towards whichever side the thrower faces by then.
     */
    public void throwFrom(
        final ThrowingBrotherFamilyEnemy thrower,
        final boolean towardsTheRight
    ) {
        this.thrower = thrower;
        colorVariant = thrower.getColorVariant();
        position = thrower.figureTopLeft();
        velocity = new FixedPointVelocity(towardsTheRight ? THROW_X_SPEED : -THROW_X_SPEED, THROW_Y_VELOCITY);
        turnCount = towardsTheRight ? 1 : 0;
        turnTimer = OUTWARD_TICKS;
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
        if (turnTimer > 0) {
            turnTimer--;
        }
        if (holdTicks > 0) {
            holdTicks--;
            followTheHand();
            return;
        }
        spinCounter++;
        getSoundPlayer().play(SoundEffect.BOOMERANG);
        swingHorizontally();
        if ((frameCounter & 1) == 0) {
            swingVertically();
        }
        position = position.stepped(velocity);
    }

    @Override
    public boolean isCaughtBack() {
        if (!returning || thrower.isDefeated() || thrower.isExpired()) {
            return false;
        }
        final PixelPosition throwerTopLeft = thrower.figureTopLeft();
        final int dy = pixelY() - (int) floor(throwerTopLeft.y());
        final int dx = pixelX() + CATCH_X_OFFSET_PIXELS - (int) floor(throwerTopLeft.x());
        return dy >= 0 && dy < CATCH_BOX_PIXELS && dx >= 0 && dx < CATCH_BOX_PIXELS;
    }

    public int frameIndex() {
        return (spinCounter & FRAME_MASK) >> FRAME_SHIFT;
    }

    public int patternIndex() {
        return frameIndex() & 1;
    }

    public boolean isRotated() {
        return frameIndex() < FIRST_UNROTATED_FRAME;
    }

    @Override
    public boolean isFlippedHorizontally() {
        return isRotated() ^ !velocity.movingLeft();
    }

    @Override
    public boolean isFlippedVertically() {
        return isRotated();
    }

    /**
     * Sits in the hand, and turns round with the thrower; a thrower who is beaten or partly off the screen drops it
     * for good.
     */
    private void followTheHand() {
        if (thrower.isDefeated() || thrower.isExpired() || thrower.isHorizontallyOffScreen()) {
            expired = true;
            return;
        }
        position = thrower.handPosition();
        if (velocity.movingLeft() == thrower.isFacingRight()) {
            velocity = velocity.negatedX();
            turnCount++;
        }
    }

    /**
     * After the outward run, the X speed swings by 1 a tick to the other side's limit, then holds for a while. The
     * first swing that ends once the boomerang has started dipping sends it back for good.
     */
    private void swingHorizontally() {
        if (returning || turnTimer > 0) {
            return;
        }
        final boolean slowingARightwardOne = (turnCount & 1) == 1;
        final int limit = slowingARightwardOne ? -THROW_X_SPEED : THROW_X_SPEED;
        velocity = velocity.plusX(slowingARightwardOne ? -1 : 1);
        if (velocity.x() != limit) {
            return;
        }
        turnTimer = TURN_PAUSE_TICKS;
        turnCount++;
        returning = verticalPhase != 0;
    }

    /** Sinks faster up to its limit first, then eases back to level flight and stays there. */
    private void swingVertically() {
        if (verticalPhase != 0 && velocity.y() == 0) {
            return;
        }
        final boolean easing = (verticalPhase & 1) == 1;
        velocity = velocity.plusY(easing ? -1 : 1);
        if (velocity.y() == (easing ? -Y_SPEED_LIMIT : Y_SPEED_LIMIT)) {
            verticalPhase++;
        }
    }
}
