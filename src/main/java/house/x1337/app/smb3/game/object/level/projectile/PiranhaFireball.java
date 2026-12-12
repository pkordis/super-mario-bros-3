package house.x1337.app.smb3.game.object.level.projectile;

import com.jme3.scene.Geometry;
import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.object.level.LevelObjectType;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.model.game.Dimensions;
import house.x1337.app.smb3.model.game.DimensionsPixels;
import house.x1337.app.smb3.model.game.motion.FixedPointVelocity;
import house.x1337.app.smb3.model.game.motion.PixelPosition;
import lombok.Data;
import lombok.RequiredArgsConstructor;

import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static house.x1337.app.smb3.enumeration.LevelObjectTypeMultiTiled.PIRANHA_FIREBALL;
import static house.x1337.app.smb3.model.game.Dimensions.halfTileWidth;

@Data
@Prototype
@RequiredArgsConstructor
public final class PiranhaFireball implements ThrownProjectile {
    public static final int ANIMATION_COUNTER_MASK = 255;
    public static final int FRAME_MASK = 3;
    public static final int FRAME_SHIFT = 2;
    public static final int FIRST_ROTATED_FRAME = 2;
    private static final int SPRITE_WIDTH_PIXELS = 8;
    private static final Dimensions SPRITE_DIMENSIONS = halfTileWidth("PiranhaFireball");
    private static final DimensionsPixels SPRITE_PIXELS = new DimensionsPixels(
        SPRITE_WIDTH_PIXELS,
        SPRITE_HEIGHT_PIXELS
    );

    private final PiranhaFireballAnimator animator = getBean(PiranhaFireballAnimator.class);
    private final LevelObjectType type = PIRANHA_FIREBALL;
    private final Dimensions spriteDimensions = SPRITE_DIMENSIONS;
    private final DimensionsPixels spritePixels = SPRITE_PIXELS;
    private final GameEngine gameEngine;

    private FixedPointVelocity velocity;
    private Geometry spriteGeometry;
    private PixelPosition position;
    private boolean expired;
    private int animationCounter;

    public void launch(
        final PixelPosition topLeft,
        final FixedPointVelocity velocity
    ) {
        this.position = topLeft;
        this.velocity = velocity;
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
    public void advance(final int frameCounter) {
        animationCounter = (animationCounter + 1) & ANIMATION_COUNTER_MASK;
        position = position.stepped(velocity);
    }

    public int frameIndex() {
        return (animationCounter >> FRAME_SHIFT) & FRAME_MASK;
    }

    public int patternIndex() {
        return frameIndex() & 1;
    }

    /** @return {@code true} on frames 2 and 3, which are drawn rotated 180° */
    public boolean isRotated() {
        return frameIndex() >= FIRST_ROTATED_FRAME;
    }

    /** @return the H-flip: the frame's own, XORed with whether the fireball moves left */
    @Override
    public boolean isFlippedHorizontally() {
        return isRotated() ^ velocity.movingLeft();
    }

    @Override
    public boolean isFlippedVertically() {
        return isRotated();
    }

    /** A star-invincible player shrugs a fireball off; it flies on. See kb/dynamic-entities.md, "Piranha fireball". */
    @Override
    public boolean isPuffedBy(final LevelScenePlayer player) {
        return false;
    }
}
