package house.x1337.app.smb3.game.object.level.enemy.goomba.paragoomba;

import com.jme3.scene.Geometry;
import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.enumeration.Reward;
import house.x1337.app.smb3.enumeration.enemy.GoombaMode;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.object.level.LevelObjectType;
import house.x1337.app.smb3.game.object.level.enemy.goomba.goomba.Goomba;
import house.x1337.app.smb3.game.object.level.enemy.goomba.paragoomba.animator.ParaGoombaAnimator;
import house.x1337.app.smb3.game.object.level.enemy.goomba.paragoomba.base.MiniGoombaDispensingCapable;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.model.game.ColorVariant;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.Dimensions;
import house.x1337.app.smb3.model.game.DimensionsPixels;
import house.x1337.app.smb3.model.game.collision.AxisAlignedBoundingBox;
import house.x1337.app.smb3.model.game.motion.FixedPointVelocity;
import house.x1337.app.smb3.model.game.motion.PixelPosition;
import house.x1337.app.smb3.model.service.LevelObjectData;
import jakarta.annotation.PostConstruct;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.RequiredArgsConstructor;

import java.util.Map;
import java.util.OptionalDouble;

import static house.x1337.app.smb3.GameConstants.PLAYER_STOMP_BOUNCE_Y_VELOCITY;
import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.GameConstants.Z_DEPTH_ENEMY;
import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static house.x1337.app.smb3.enumeration.LevelObjectTypeMultiTiled.PARA_GOOMBA;
import static house.x1337.app.smb3.enumeration.SoundEffect.ENEMY_STOMP;
import static house.x1337.app.smb3.enumeration.enemy.EnemyMode.MODE_ATTRIBUTE;
import static house.x1337.app.smb3.enumeration.enemy.GoombaMode.NORMAL;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static house.x1337.app.smb3.model.game.Dimensions.fullTile;
import static house.x1337.app.smb3.model.game.motion.FixedPointVelocity.STILL;

@Data
@Prototype
@RequiredArgsConstructor
@EqualsAndHashCode(callSuper = false)
public final class ParaGoomba extends MiniGoombaDispensingCapable {
    private static final DimensionsPixels BOUNDS_PIXELS = new DimensionsPixels(BOUNDING_BOX_WIDTH, BOUNDING_BOX_HEIGHT);
    private static final Dimensions SPRITE_DIMENSIONS = fullTile("ParaGoomba");

    private final LevelObjectType type = PARA_GOOMBA;
    private final Dimensions spriteDimensions = SPRITE_DIMENSIONS;
    private final DimensionsPixels boundsPixels = BOUNDS_PIXELS;
    private final GameEngine gameEngine;
    private final Coordinates offset;
    private ColorVariant colorVariant = ColorVariant.DEFAULT;

    private Geometry spriteGeometry;
    private GoombaMode mode = NORMAL;

    private FixedPointVelocity velocity = STILL;
    private PixelPosition position;
    private Reward pendingScoreReward;
    private boolean ceilingContact;
    private boolean deWinged;
    private boolean expired;
    private boolean facingRight;
    private boolean groundContact;
    private boolean grounded;
    private boolean spawnedIntoScene;
    private boolean tailStruck;
    private boolean wallContact;
    private float baseDepth = Z_DEPTH_ENEMY;
    private int hopCooldownTicks;
    private int hopCounter;
    private int refaceClock;
    private int slopeFollowPixels;
    private int walkFrameIndex;
    private int walkFrameTicks;

    @PostConstruct
    public void init() {
        position = PixelPosition.ofTile(offset);
    }

    @Override
    public void configure(final LevelObjectData data) {
        data.findColorVariant().ifPresent(variant -> colorVariant = variant);
        mode = data
            .getEnum(GoombaMode.class, MODE_ATTRIBUTE)
            .orElse(NORMAL);
        setMiniGoombaDispenser(data.getBoolean(MINI_GOOMBA_DISPENSER_ATTRIBUTE));
    }

    @Override
    public AxisAlignedBoundingBox getBounds() {
        return AxisAlignedBoundingBox.ofSize(
            position.plus(BOUNDING_BOX_LEFT_OFFSET, BOUNDING_BOX_TOP_OFFSET),
            BOUNDS_PIXELS
        );
    }

    @Override
    public void spawnIntoScene() {
        if (spawnedIntoScene) {
            return;
        }
        spawnedIntoScene = true;
        faceClosestPlayer();

        spriteGeometry = getAnimator().buildSprite(this);
        gameEngine.getRootNode().attachChild(spriteGeometry);
        super.spawnIntoScene();
        positionSprite();
    }

    @Override
    public void detach() {
        super.detach();
        detachWings();
    }

    @Override
    public void onCollisionFromAbove(final LevelScenePlayer levelScenePlayer) {
        if (deWinged || tailStruck) {
            return;
        }
        deWinged = true;
        pendingScoreReward = levelScenePlayer.nextKillChainReward();
        levelScenePlayer.getPosition().setDY(PLAYER_STOMP_BOUNCE_Y_VELOCITY);
        getSoundPlayer().play(ENEMY_STOMP);
        replaceWithGroundGoomba(STOMP_HIT_COOLDOWN_TICKS);
        setExpired(true);
    }

    @Override
    public void onTailAttack(final LevelScenePlayer levelScenePlayer) {
        if (deWinged || tailStruck) {
            return;
        }
        tailStruck = true;
        replaceWithGroundGoomba(NO_HIT_COOLDOWN_TICKS).onTailAttack(levelScenePlayer);
        setExpired(true);
    }

    @Override
    public void onCollisionFromBelow(final LevelScenePlayer levelScenePlayer) {
        hurt(levelScenePlayer);
    }

    @Override
    public void onStruckByKickedObject(final int knockXVelocityFixedPoint) {
        if (deWinged || tailStruck) {
            return;
        }
        // tailStruck is the family's "already finished" latch, whatever finished it.
        tailStruck = true;
        replaceWithGroundGoomba(NO_HIT_COOLDOWN_TICKS).onStruckByKickedObject(knockXVelocityFixedPoint);
        setExpired(true);
    }

    @Override
    public void onStruckByFireball(final int knockXVelocityFixedPoint) {
        if (deWinged || tailStruck) {
            return;
        }
        tailStruck = true;
        replaceWithGroundGoomba(NO_HIT_COOLDOWN_TICKS).onStruckByFireball(knockXVelocityFixedPoint);
        setExpired(true);
    }

    @Override
    public void onPlayerOverlap(final LevelScenePlayer levelScenePlayer) {
        hurt(levelScenePlayer);
    }

    @Override
    public boolean isWinged() {
        return true;
    }

    @Override
    public boolean isHittable() {
        return !deWinged && !tailStruck;
    }

    @Override
    public void hurt(final LevelScenePlayer levelScenePlayer) {
        if (deWinged || tailStruck) {
            return;
        }
        levelScenePlayer.getHurtBy(this);
    }

    /**
     * One frame of the Para-Goomba, in a fixed order: move, net-float the Y velocity, advance the two
     * clocks, then react to whatever the move detected.
     */
    @Override
    public void motionUpdate() {
        if (expired) {
            return;
        }
        if (isMiniGoombaDispenser()) {
            dispenserMotionUpdate();
            return;
        }

        // The hop cooldown is decremented before anything else runs, so the hop test below sees this
        // frame's decremented value.
        if (hopCooldownTicks > 0) {
            hopCooldownTicks--;
        }

        // Facing IS direction, as for the ground troop: the X velocity is rederived from facing every frame.
        velocity = velocity.directedX(facingRight, WALK_SPEED_FIXED_POINT);
        final boolean rising = velocity.rising();

        advanceWalkFrame();
        moveHorizontally();
        moveVertically();
        applyFloatingGravity();
        if (isOnABumpedBlock(rising)) {
            onBumpedFromBelow();
            return;
        }
        advanceRefaceClock();
        advanceWingClock();

        if (ceilingContact) {
            velocity = velocity.withY(CEILING_BOUNCE_Y_VELOCITY_FIXED_POINT);
        }
        if (groundContact) {
            onGroundContact();
        }
        turnAroundAtAWall();
        positionSprite();
    }

    public void faceClosestPlayer() {
        final double center = position.x() + SPRITE_SIZE_PIXELS / 2.0;
        facingRight = gameEngine
            .getCollisionGrid()
            .findClosestPlayerTo(position.x(), position.y())
            .map(closestPlayer -> closestPlayer.getPosition().getX() + SPRITE_SIZE_PIXELS / 2.0 >= center)
            .orElse(false);
    }

    /**
     * A block bumped from below kills the Para-Goomba outright, mid-hop too, rather than taking its wings: the Goomba
     * that takes over the slot dies as a bumped Goomba does.
     */
    @Override
    public void onBumpedFromBelow() {
        // tailStruck is the family's "already finished" latch, whatever finished it.
        tailStruck = true;
        replaceWithGroundGoomba(NO_HIT_COOLDOWN_TICKS).onBumpedFromBelow();
        setExpired(true);
    }

    private Goomba replaceWithGroundGoomba(final int hitCooldownTicks) {
        final Goomba goomba = getBean(
            Goomba.class,
            gameEngine,
            of(position.x() / TILE_SPRITE_SIZE, position.y() / TILE_SPRITE_SIZE)
        );
        goomba.configure(new LevelObjectData(
            Map.of(MODE_ATTRIBUTE, mode.name(), ColorVariant.ATTRIBUTE, colorVariant.number())
        ));
        goomba.replace(this, hitCooldownTicks);
        return goomba;
    }

    @Override
    public void advanceWalkFrame(final int rate) {
        final ParaGoombaAnimator animator = getAnimator();
        walkFrameTicks++;
        if (walkFrameTicks < rate) {
            return;
        }
        walkFrameTicks = 0;
        walkFrameIndex = (walkFrameIndex + 1) % animator.walkFrameCount(this);
        animator.applyCurrentFrame(this);
    }

    /**
     * The re-facing clock advances every frame. It only ever has an effect on a frame that also made ground
     * contact, which is what makes the re-facing "every 64 ticks, but only while grounded".
     */
    private void advanceRefaceClock() {
        refaceClock = (refaceClock + 1) & OBJECT_CLOCK_WRAP;
    }

    /**
     * The landing branch: re-face the player on the 64-tick beat, fold the wings
     * while between hop cycles, and launch the next hop once the post-big-hop cooldown has run out.
     */
    private void onGroundContact() {
        if ((refaceClock & REFACE_PERIOD_MASK) == 0) {
            faceClosestPlayer();
        }
        if (hopCounter == 0) {
            // The wing clock is reset on every grounded frame between cycles, so the wings sit still through
            // the cooldown.
            resetWingClock();
            applyWingPhase();
        }
        if (hopCooldownTicks > 0) {
            return;
        }

        hopCounter++;
        if (hopCounter == HOPS_PER_CYCLE) {
            hopCounter = 0;
            hopCooldownTicks = BIG_HOP_COOLDOWN_TICKS;
            velocity = velocity.withY(BIG_HOP_Y_VELOCITY_FIXED_POINT);
            return;
        }
        velocity = velocity.withY(LITTLE_HOP_Y_VELOCITY_FIXED_POINT);
    }

    @Override
    public void moveHorizontally() {
        final PixelPosition proposed = position.steppedX(velocity);
        // A blocked move only marks the wall. The turn comes at the end of the tick, after the grounded re-face, so
        // on a tick that does both it ends up facing away from the player.
        wallContact = isWallAhead(proposed);
        if (!wallContact) {
            position = proposed;
        }
    }

    @Override
    public void moveVertically() {
        groundContact = false;
        ceilingContact = false;
        final PixelPosition proposed = followSlope(position.steppedY(velocity));

        final OptionalDouble landingY = velocity.descending() ? findLandingY(proposed) : OptionalDouble.empty();
        if (landingY.isPresent()) {
            // Align the feet to the ground it landed on.
            position = position.withY(landingY.getAsDouble());
            velocity = velocity.withY(0);
            grounded = true;
            groundContact = true;
            return;
        }
        if (velocity.rising() && isCeilingAbove(proposed)) {
            final int headRow = proposed.row();
            position = position.withY((double) (headRow + 1) * TILE_SPRITE_SIZE);
            velocity = velocity.withY(0);
            grounded = false;
            ceilingContact = true;
            return;
        }
        position = proposed;
        grounded = false;
    }

    /**
     * The usual enemy gravity capped at the maximum fall speed, then the wing lift taken off. Net
     * {@code +2} a frame, and a terminal fall of {@code 63} rather than the Goomba's {@code 64}, because
     * the lift lands after the cap.
     */
    private void applyFloatingGravity() {
        velocity = velocity
            .falling(GRAVITY_FIXED_POINT, MAX_FALL_FIXED_POINT)
            .plusY(-WING_LIFT_FIXED_POINT);
    }
}
