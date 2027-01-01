package house.x1337.app.smb3.game.object.level.enemy.boomboom;

import com.jme3.scene.Geometry;
import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.enumeration.Reward;
import house.x1337.app.smb3.enumeration.enemy.BoomBoomMode;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.level.completion.BossVictory;
import house.x1337.app.smb3.game.object.level.LevelObjectType;
import house.x1337.app.smb3.game.object.level.effect.PoofMotionManager;
import house.x1337.app.smb3.game.object.level.enemy.base.EnemyLevelObject;
import house.x1337.app.smb3.game.object.level.enemy.boomboom.animator.BoomBoomAnimator;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.jme3.core.CameraState;
import house.x1337.app.smb3.jme3.core.Clipping;
import house.x1337.app.smb3.model.event.BossBattleStartedEvent;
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

import java.util.Optional;
import java.util.OptionalDouble;
import java.util.Random;

import static com.jme3.scene.Spatial.CullHint.Always;
import static house.x1337.app.smb3.GameConstants.TILE_SIZE_GAME_UNITS;
import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.GameConstants.Z_DEPTH_ENEMY;
import static house.x1337.app.smb3.GameConstants.Z_DEPTH_POOF;
import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static house.x1337.app.smb3.enumeration.LevelObjectTypeMultiTiled.BOOM_BOOM;
import static house.x1337.app.smb3.enumeration.Reward.SCORE_1000;
import static house.x1337.app.smb3.enumeration.Reward.SCORE_2000;
import static house.x1337.app.smb3.enumeration.Reward.SCORE_4000;
import static house.x1337.app.smb3.enumeration.SoundEffect.CANNONBALL;
import static house.x1337.app.smb3.enumeration.SoundEffect.ENEMY_STOMP;
import static house.x1337.app.smb3.enumeration.enemy.BoomBoomMode.BOUNCING;
import static house.x1337.app.smb3.enumeration.enemy.BoomBoomMode.FLYING;
import static house.x1337.app.smb3.enumeration.enemy.EnemyMode.MODE_ATTRIBUTE;
import static house.x1337.app.smb3.model.game.motion.FixedPointVelocity.STILL;
import static java.lang.Math.floor;

/**
 * The mini-fortress boss. He crouches until the camera reaches him, from either side; then the camera locks, the
 * level's sides close in on the view's for the players, and once the player is on the ground the boss music starts and
 * he fights: he runs at the player and now and then shows the spikes on his back, then (after a stomp) jumps about or
 * flies and dives, then (after another) runs faster. Each stomp squashes him for a while; the third, or five
 * fireballs, make him flash and explode into a circle of stars, leaving a ball whose touch ends the level. See
 * kb/boom-boom.md.
 *
 * <p>{@link #position} is a body-sized box at the bottom centre of his picture, which is
 * {@value #PICTURE_PIXELS} pixels square; the ball takes that box once he explodes.
 */
@Data
@Prototype
@RequiredArgsConstructor
public final class BoomBoom implements EnemyLevelObject {
    static final double STOMP_BOUNCE_Y_VELOCITY = -3.0;
    static final int BALL_BOUNCE_SHIFT = 2;
    static final int BALL_SMALLEST_BOUNCE = -2;
    static final int BALL_Y_VELOCITY = -56;
    static final int CEILING_BOUNCE_Y_VELOCITY = 1;
    static final int CROUCH_FRAME = 7;
    static final int DEATH_TICKS = 128;
    static final int DIVE_END_LINE = 80;
    static final int DIVE_PAUSE_TICKS = 24;
    static final int DIVE_PLANNING_LINE = 32;
    static final int DIVE_PLANNING_PERIOD = 256;
    static final int DIVE_SPEED = 32;
    static final int EXPLOSION_COLOUR_TICKS = 16;
    static final int FINAL_RE_AIM_MASK = 31;
    static final int FINAL_SPEED = 32;
    static final int FIREBALLS_TO_DEFEAT = 5;
    static final int FIREBALL_DEATH_TICKS = 80;
    static final int FIRST_FLIGHT_FRAME = 12;
    static final int FIRST_WORLD_FINAL_SPEED = 24;
    static final int FIRST_WORLD_TENSE_TICKS = 48;
    static final int FLIGHT_FRAMES_END = 18;
    static final int FLIGHT_X_LIMIT = 32;
    static final int GET_UP_AFTER_A_STOMP = 47;
    static final int GET_UP_TICKS_PER_FRAME = 8;
    static final int HOP_TICK = 16;
    static final int HOP_Y_VELOCITY = -45;
    static final int HOVER_LINE = 16;
    static final int HOVER_Y_SPEED = 16;
    static final int JUMP_Y_VELOCITY = -96;
    static final int PICTURE_LEFT_OF_BODY_PIXELS = 8;
    static final int PICTURE_PIXELS = 32;
    static final int RE_AIM_MASK = 63;
    static final int SCREEN_EDGE_PIXELS = 8;
    static final int SLIDE_SPEED = 32;
    static final int SPIKES_AFTER_A_DIVE_CHANCE = 4;
    static final int SPIKES_FRAME = 7;
    static final int SPIKE_SHOW = 63;
    static final int SPIKE_SHOW_PERIOD = 256;
    static final int SQUASHED_FRAME = 8;
    static final int SQUASH_FRAME_TICKS = 4;
    static final int SQUASH_TICKS = 48;
    static final int STANDING_LINE = 112;
    static final int STAR_X_OFFSET = 4;
    static final int STOMP_WINDOW_SHIFT = 11;
    static final int TENSE_DROP_PIXELS = 2;
    static final int TENSE_FRAME = 11;
    static final int TENSE_PERIOD_MASK = 127;
    static final int TENSE_PHASE = 31;
    static final int TENSE_TICKS = 24;
    static final int TOWARDS_SPEED = 16;
    static final int TRIGGER_PIXELS = 7;
    static final int VICTORY_COLOUR_TICKS = 30;
    static final int WALK_FRAMES = 6;
    static final int WINGED_FRAME_OFFSET = 10;
    static final int[] GET_UP_FRAMES = {10, 6, 7, 7, 7, 7, 6, 10};
    private static final DimensionsPixels BOUNDS_PIXELS = new DimensionsPixels(24, 30);
    private static final int BOUNDS_LEFT_OF_BODY = 4;
    private static final int BOUNDS_BELOW_PICTURE_TOP = 2;
    private static final DimensionsPixels BALL_BOUNDS_PIXELS = new DimensionsPixels(16, 16);
    private static final Dimensions SPRITE_DIMENSIONS = new Dimensions(
        "BoomBoom",
        2 * TILE_SIZE_GAME_UNITS,
        2 * TILE_SIZE_GAME_UNITS
    );
    private static final Dimensions BALL_DIMENSIONS = new Dimensions(
        "BoomBoomBall",
        TILE_SIZE_GAME_UNITS,
        TILE_SIZE_GAME_UNITS
    );

    private final BoomBoomAnimator animator = getBean(BoomBoomAnimator.class);
    private final LevelObjectType type = BOOM_BOOM;
    private final Dimensions spriteDimensions = SPRITE_DIMENSIONS;
    private final DimensionsPixels boundsPixels = BOUNDS_PIXELS;
    private final GameEngine gameEngine;
    private final Coordinates offset;
    private ColorVariant colorVariant = ColorVariant.DEFAULT;

    private BoomBoomMode mode = BOUNCING;
    private BoomBoomPhase phase = BoomBoomPhase.WAITING;
    private FixedPointVelocity velocity = STILL;
    private Geometry spriteGeometry;
    private Geometry ballGeometry;
    private PixelPosition position;
    private Reward pendingScoreReward;
    private Random random = new Random();
    private BackgroundColourRotation colourRotation;
    private BoomBoomExplosion explosion;
    private BossVictory victory;
    private boolean expired;
    private boolean grounded;
    private boolean spawnedIntoScene;
    private boolean diving;
    private float baseDepth = Z_DEPTH_ENEMY;
    private double lastCameraDistance = Double.NaN;
    private double roomTop;
    private int frame = CROUCH_FRAME;
    private int slopeFollowPixels;
    private int squashTicks;
    private int getUpTicks;
    private int deathTicks;
    private int attackTicks;
    private int animationTicks;
    private int tenseTicks;
    private int hoverTicks;
    private int divePauseTicks;
    private int fireballHits;

    @PostConstruct
    public void init() {
        position = PixelPosition.ofTile(offset).plusX(PICTURE_LEFT_OF_BODY_PIXELS);
    }

    @Override
    public void configure(final LevelObjectData data) {
        data.findColorVariant().ifPresent(variant -> colorVariant = variant);
        mode = data.getEnum(BoomBoomMode.class, MODE_ATTRIBUTE).orElse(BOUNCING);
    }

    @Override
    public void spawnIntoScene() {
        if (spawnedIntoScene) {
            return;
        }
        spawnedIntoScene = true;
        colourRotation = new BackgroundColourRotation(gameEngine.getViewPort(), gameEngine.getRootNode());
        roomTop = pictureTop() - STANDING_LINE;
        spriteGeometry = animator.buildSprite(this);
        gameEngine.getRootNode().attachChild(spriteGeometry);
        positionSprite();
    }

    @Override
    public void motionUpdate() {
        if (expired) {
            return;
        }
        colourRotation.tick();
        switch (phase) {
            case WAITING -> waitForTheCamera();
            case HOLDING -> holdThePlayer();
            case PRIMARY_ATTACK, SECONDARY_ATTACK, FINAL_ATTACK -> fight();
            case DYING -> die();
            case BALL -> tickTheBall();
        }
        if (phase != BoomBoomPhase.BALL) {
            animator.applyCurrentFrame(this);
        }
        positionSprite();
    }

    /** Crouches until the camera is on him, coming from either side, or can go no closer with him in view. */
    void waitForTheCamera() {
        frame = CROUCH_FRAME;
        final CameraState cameraState = gameEngine.getCameraState();
        final double cameraCentre = cameraState.getPosition().x * TILE_SPRITE_SIZE;
        final double distance = cameraCentre - centreX();
        final boolean crossed = !Double.isNaN(lastCameraDistance)
            && Math.signum(distance) != Math.signum(lastCameraDistance);
        lastCameraDistance = distance;
        if (Math.abs(distance) <= TRIGGER_PIXELS) {
            lockTheCamera((float) (centreX() / TILE_SPRITE_SIZE));
        } else if (crossed || cannotComeCloser(cameraState, distance)) {
            lockTheCamera(cameraState.getPosition().x);
        }
    }

    private boolean cannotComeCloser(final CameraState cameraState, final double distance) {
        final Clipping clipping = cameraState.getClipping();
        if (!clipping.isClipping() || !isWhollyInView(cameraState)) {
            return false;
        }
        final float cameraX = cameraState.getPosition().x;
        return distance > 0 ? cameraX <= clipping.getMinimum().x : cameraX >= clipping.getMaximum().x;
    }

    private boolean isWhollyInView(final CameraState cameraState) {
        final AxisAlignedBoundingBox view = cameraState.getActiveObjectRegion(0);
        return pictureLeft() >= view.left() && pictureLeft() + PICTURE_PIXELS <= view.right();
    }

    private void lockTheCamera(final float cameraX) {
        final CameraState cameraState = gameEngine.getCameraState();
        final float cameraY = cameraState.getPosition().y;
        cameraState.lockAt(cameraX, cameraY);
        final float lockedX = cameraState.getClipping().clamp(cameraX, cameraY).x;
        final int viewWidth = cameraState.getViewWidthPixels();
        final int viewLeft = Math.round(lockedX * TILE_SPRITE_SIZE - viewWidth / 2f);
        getCollisionGrid().keepPlayersBetween(
            Math.floorDiv(viewLeft, TILE_SPRITE_SIZE),
            Math.ceilDiv(viewLeft + viewWidth, TILE_SPRITE_SIZE) - 1
        );
        phase = BoomBoomPhase.HOLDING;
    }

    /** The player is held at the barrier, with no speed across, until they are on the ground; then the fight starts. */
    void holdThePlayer() {
        frame = CROUCH_FRAME;
        final Optional<LevelScenePlayer> player = closestPlayer();
        player.ifPresent(held -> held.getPosition().setDX(0));
        if (player.filter(LevelScenePlayer::isOnTheGround).isEmpty()) {
            return;
        }
        getCollisionGrid().getPowerSwitchTimeWindow().reset();
        gameEngine.publish(new BossBattleStartedEvent());
        phase = BoomBoomPhase.PRIMARY_ATTACK;
        getUpTicks = GET_UP_AFTER_A_STOMP;
    }

    void fight() {
        if (squashTicks > 0) {
            lieSquashed();
            return;
        }
        if (getUpTicks > 0) {
            getUp();
            return;
        }
        animationTicks++;
        switch (phase) {
            case PRIMARY_ATTACK -> attackFirst();
            case SECONDARY_ATTACK -> {
                if (mode == FLYING) {
                    fly();
                } else {
                    bounce();
                }
            }
            case FINAL_ATTACK -> attackLast();
            default -> throw new IllegalStateException("Not fighting in " + phase);
        }
    }

    private void lieSquashed() {
        squashTicks--;
        if (squashTicks == 0) {
            getUpTicks = GET_UP_AFTER_A_STOMP;
        }
        final int wiggle = (levelTicks() & SQUASH_FRAME_TICKS) == 0 ? 0 : 1;
        final boolean winged = mode == FLYING && phase == BoomBoomPhase.SECONDARY_ATTACK;
        frame = SQUASHED_FRAME + wiggle + (winged ? WINGED_FRAME_OFFSET : 0);
    }

    /** Shows the get-up frames, the spikes among them, hops at the player halfway and slides to a stop. */
    private void getUp() {
        frame = GET_UP_FRAMES[getUpTicks / GET_UP_TICKS_PER_FRAME];
        getUpTicks--;
        if (getUpTicks == HOP_TICK) {
            velocity = new FixedPointVelocity(towardsThePlayer(TOWARDS_SPEED), HOP_Y_VELOCITY);
        }
        if ((levelTicks() & 1) == 1) {
            slowDown();
        }
        move();
    }

    private void attackFirst() {
        attackTicks = (attackTicks + 1) % SPIKE_SHOW_PERIOD;
        if (attackTicks == 0) {
            getUpTicks = SPIKE_SHOW;
            velocity = velocity.withX(towardsThePlayer(SLIDE_SPEED));
            getUp();
            return;
        }
        if ((attackTicks & RE_AIM_MASK) == 0) {
            velocity = velocity.withX(towardsThePlayer(TOWARDS_SPEED));
        }
        animateTheWalk();
        move();
    }

    /** Tenses, then jumps at the player; in the air his speed across counts twice. */
    private void bounce() {
        if (tenseTicks > 0) {
            if ((levelTicks() & 3) == 0) {
                slowDown();
            }
            frame = TENSE_FRAME;
            tenseTicks--;
            if (tenseTicks == 0) {
                velocity = new FixedPointVelocity(towardsThePlayer(TOWARDS_SPEED), JUMP_Y_VELOCITY);
            }
            return;
        }
        if (!grounded) {
            moveAcrossFreely();
        }
        animateTheWalk();
        move();
        if (!grounded) {
            return;
        }
        if ((levelTicks() & RE_AIM_MASK) == 0) {
            velocity = velocity.withX(towardsThePlayer(TOWARDS_SPEED));
            return;
        }
        if (((levelTicks() + TENSE_PHASE) & TENSE_PERIOD_MASK) == 0) {
            tenseTicks = isFirstWorld() ? FIRST_WORLD_TENSE_TICKS : TENSE_TICKS;
        }
    }

    /** Hovers near the top of the room, turning at the screen's edges, and now and then dives at the player. */
    private void fly() {
        velocity = velocity.withX(accelerated(velocity.x(), towardsThePlayer(FLIGHT_X_LIMIT), 1));
        turnAtTheScreenEdges(false);
        if (!diving) {
            hover();
            return;
        }
        if (divePauseTicks > 0) {
            divePauseTicks--;
            frame = FIRST_FLIGHT_FRAME;
            return;
        }
        position = position.stepped(velocity);
        if (heightInTheRoom() >= DIVE_END_LINE) {
            diving = false;
            if (random.nextInt(SPIKES_AFTER_A_DIVE_CHANCE) == 0) {
                getUpTicks = SPIKE_SHOW;
            }
        }
        flap(1);
    }

    private void hover() {
        position = position.stepped(velocity);
        final boolean high = heightInTheRoom() < HOVER_LINE;
        velocity = velocity.withY(accelerated(velocity.y(), high ? HOVER_Y_SPEED : -HOVER_Y_SPEED, 1));
        if (heightInTheRoom() < DIVE_PLANNING_LINE) {
            hoverTicks = (hoverTicks + 1) % DIVE_PLANNING_PERIOD;
            if (hoverTicks == 0) {
                planTheDive();
            }
        }
        flap(3);
    }

    private void planTheDive() {
        diving = true;
        divePauseTicks = DIVE_PAUSE_TICKS;
        closestPlayer().ifPresent(player -> {
            final double dx = player.getPosition().getX() + TILE_SPRITE_SIZE / 2.0 - centreX();
            final double dy = player.getPosition().getY() - position.y();
            final double length = Math.max(1, Math.hypot(dx, dy));
            velocity = new FixedPointVelocity(
                (int) Math.round(dx / length * DIVE_SPEED),
                (int) Math.round(dy / length * DIVE_SPEED)
            );
        });
    }

    private void flap(final int tickMask) {
        if ((levelTicks() & tickMask) != 0) {
            return;
        }
        frame = Math.max(FIRST_FLIGHT_FRAME, frame + 1);
        if (frame >= FLIGHT_FRAMES_END) {
            frame = FIRST_FLIGHT_FRAME;
        }
    }

    private void attackLast() {
        animationTicks++;
        animateTheWalk();
        move();
        if (grounded && (levelTicks() & FINAL_RE_AIM_MASK) == 0) {
            velocity = velocity.withX(towardsThePlayer(isFirstWorld() ? FIRST_WORLD_FINAL_SPEED : FINAL_SPEED));
        }
    }

    void die() {
        frame = SQUASHED_FRAME;
        deathTicks--;
        if (deathTicks == 0) {
            explode();
        }
    }

    /** The stars, the poof, the sound and the colours; the clock stops, and the ball is tossed up where he was. */
    void explode() {
        phase = BoomBoomPhase.BALL;
        final int rows = gameEngine.getLevelScene().getDimensions().rows();
        final double pictureTop = pictureTop();
        explosion = new BoomBoomExplosion(
            gameEngine.getAssetManager(),
            gameEngine.getRootNode(),
            getScreenPixelGrid(),
            animator.assetsFor(this).stars(),
            rows,
            baseDepth,
            pictureLeft() + STAR_X_OFFSET,
            pictureTop + TILE_SPRITE_SIZE
        );
        position = position.withY(pictureTop);
        velocity = new FixedPointVelocity(0, BALL_Y_VELOCITY);
        grounded = false;
        spriteGeometry.setCullHint(Always);
        ballGeometry = animator.fromTexture(
            gameEngine.getAssetManager(), animator.assetsFor(this).ball(), BALL_DIMENSIONS);
        gameEngine.getRootNode().attachChild(ballGeometry);
        final WorldOffset poof = WorldOffset.of(
            (float) (position.x() / TILE_SPRITE_SIZE),
            rows - (float) ((position.y() + TILE_SPRITE_SIZE) / TILE_SPRITE_SIZE),
            Z_DEPTH_POOF
        );
        getMotionManagers(PoofMotionManager.class).forEach(poofs -> poofs.spawnStruckProjectilePuff(gameEngine, poof));
        gameEngine.getPlayerData().getPlayerTimer().pause();
        getSoundPlayer().play(CANNONBALL);
        colourRotation.start(EXPLOSION_COLOUR_TICKS);
    }

    /** The ball falls and bounces lower each time; once the player takes it, it is gone and the victory runs. */
    void tickTheBall() {
        if (explosion != null) {
            explosion.tick(levelTicks());
        }
        if (victory != null) {
            victory.tick();
            return;
        }
        final PixelPosition proposed = position.steppedY(velocity);
        final OptionalDouble landingY = velocity.descending() ? findLandingY(proposed) : OptionalDouble.empty();
        if (landingY.isPresent()) {
            position = position.withY(landingY.getAsDouble());
            final int bounce = -(velocity.y() >> BALL_BOUNCE_SHIFT);
            velocity = velocity.withY(bounce < BALL_SMALLEST_BOUNCE ? bounce : 0);
            grounded = bounce >= BALL_SMALLEST_BOUNCE;
        } else {
            position = proposed;
        }
        if (!grounded) {
            velocity = velocity.falling(GRAVITY_FIXED_POINT, MAX_FALL_FIXED_POINT);
        }
    }

    private void takeTheBall(final LevelScenePlayer player) {
        if (victory != null || velocity.rising()) {
            return;
        }
        ballGeometry.setCullHint(Always);
        colourRotation.start(VICTORY_COLOUR_TICKS);
        victory = new BossVictory(gameEngine, player);
    }

    /** Moves under gravity, landing, bumping his head and turning at walls and at the screen's edges. */
    private void move() {
        final PixelPosition across = position.steppedX(velocity);
        final boolean wall = isWallAhead(across);
        if (!wall) {
            position = across;
        }
        final PixelPosition proposed = position.steppedY(velocity);
        if (velocity.rising() && isHeadAgainstACeiling(proposed)) {
            velocity = velocity.withY(CEILING_BOUNCE_Y_VELOCITY);
        } else {
            final OptionalDouble landingY = velocity.descending() ? findLandingY(proposed) : OptionalDouble.empty();
            if (landingY.isPresent()) {
                position = position.withY(landingY.getAsDouble());
                velocity = velocity.withY(0);
                grounded = true;
            } else {
                position = proposed;
                grounded = false;
            }
        }
        velocity = velocity.falling(GRAVITY_FIXED_POINT, MAX_FALL_FIXED_POINT);
        turnAtTheScreenEdges(wall);
    }

    private void moveAcrossFreely() {
        position = position.steppedX(velocity);
    }

    private boolean isHeadAgainstACeiling(final PixelPosition proposed) {
        final int column = proposed.plusX(BODY_SIZE_PIXELS / 2.0).column();
        final int row = proposed.plusY(TILE_SPRITE_SIZE - PICTURE_PIXELS).row();
        return getCollisionGrid().isWallOrCeilingSolidTile(Coordinates.of(column, row));
    }

    private void turnAtTheScreenEdges(final boolean wall) {
        final AxisAlignedBoundingBox view = gameEngine.getCameraState().getActiveObjectRegion(0);
        final double onScreen = pictureLeft() - view.left();
        final boolean atTheLeft = velocity.movingLeft() && onScreen < SCREEN_EDGE_PIXELS;
        final boolean atTheRight = velocity.movingRight()
            && onScreen >= view.right() - view.left() - PICTURE_PIXELS;
        if (wall || atTheLeft || atTheRight) {
            velocity = velocity.negatedX();
        }
    }

    private void animateTheWalk() {
        if ((animationTicks & 3) != 0) {
            return;
        }
        frame = frame + 1 >= WALK_FRAMES ? 0 : frame + 1;
    }

    private void slowDown() {
        if (velocity.x() != 0) {
            velocity = velocity.withX(velocity.x() - Integer.signum(velocity.x()));
        }
    }

    private int accelerated(final int speed, final int target, final int step) {
        if (speed == target) {
            return speed;
        }
        return speed < target ? speed + step : speed - step;
    }

    /** @return {@code speed}, signed towards the closest player */
    int towardsThePlayer(final int speed) {
        return closestPlayer()
            .map(player -> player.getPosition().getX() + TILE_SPRITE_SIZE / 2.0 >= centreX() ? speed : -speed)
            .orElse(speed);
    }

    /**
     * @return how far his picture's top is below the top of his room, which is {@value #STANDING_LINE} pixels above
     *         where he stood waiting
     */
    int heightInTheRoom() {
        return (int) floor(pictureTop() - roomTop);
    }

    private double pictureTop() {
        return position.y() + TILE_SPRITE_SIZE - PICTURE_PIXELS;
    }

    private Optional<LevelScenePlayer> closestPlayer() {
        return getCollisionGrid().findClosestPlayerTo(position.x(), position.y());
    }

    private boolean isFirstWorld() {
        return gameEngine.getPlayerData().getWorld() == 1;
    }

    private int levelTicks() {
        return gameEngine.getLevelFrameCounter().getTicks();
    }

    private double centreX() {
        return position.x() + BODY_SIZE_PIXELS / 2.0;
    }

    private double pictureLeft() {
        return position.x() - PICTURE_LEFT_OF_BODY_PIXELS;
    }

    public boolean isSquashed() {
        return squashTicks > 0;
    }

    public boolean isTense() {
        return tenseTicks > 0;
    }

    /** @return which of the four colours the flashing before the explosion shows on this tick */
    public int flashColour() {
        return deathTicks % 4;
    }

    @Override
    public boolean isGrounded() {
        return grounded;
    }

    @Override
    public AxisAlignedBoundingBox getBounds() {
        if (phase == BoomBoomPhase.BALL) {
            return AxisAlignedBoundingBox.ofSize(position, BALL_BOUNDS_PIXELS);
        }
        return AxisAlignedBoundingBox.ofSize(
            position.plus(-BOUNDS_LEFT_OF_BODY, TILE_SPRITE_SIZE - PICTURE_PIXELS + BOUNDS_BELOW_PICTURE_TOP),
            BOUNDS_PIXELS
        );
    }

    /** A stomp must come from no more than 8 pixels above his picture, as for a giant. */
    @Override
    public double getStompReferenceTop() {
        return position.y() + TILE_SPRITE_SIZE - PICTURE_PIXELS + STOMP_WINDOW_SHIFT;
    }

    @Override
    public boolean isHittable() {
        return phase != BoomBoomPhase.DYING && phase != BoomBoomPhase.BALL && squashTicks == 0;
    }

    @Override
    public boolean canHurtPlayer() {
        return isHittable();
    }

    /** The ball cannot be hit, but the player takes it by touching it. */
    @Override
    public boolean isTouchable() {
        return isHittable() || phase == BoomBoomPhase.BALL;
    }

    @Override
    public boolean isDefeated() {
        return phase == BoomBoomPhase.DYING || phase == BoomBoomPhase.BALL;
    }

    /** The ball is fire-immune, so fireballs splash against it rather than passing through. */
    @Override
    public boolean isFireImmune() {
        return phase == BoomBoomPhase.BALL;
    }

    @Override
    public boolean isKilledByRammedObject() {
        return false;
    }

    @Override
    public void hurt(final LevelScenePlayer levelScenePlayer) {
        if (phase == BoomBoomPhase.BALL) {
            takeTheBall(levelScenePlayer);
            return;
        }
        if (canHurtPlayer()) {
            levelScenePlayer.getHurtBy(this);
        }
    }

    /** A stomp squashes him and moves the fight on, unless his spikes show; the third one finishes him. */
    @Override
    public void onCollisionFromAbove(final LevelScenePlayer levelScenePlayer) {
        if (phase == BoomBoomPhase.BALL) {
            takeTheBall(levelScenePlayer);
            return;
        }
        if (!isHittable()) {
            return;
        }
        if (frame == SPIKES_FRAME) {
            levelScenePlayer.getHurtBy(this);
            return;
        }
        getSoundPlayer().play(ENEMY_STOMP);
        levelScenePlayer.getPosition().setDY(STOMP_BOUNCE_Y_VELOCITY);
        switch (phase) {
            case PRIMARY_ATTACK -> squash(SCORE_1000, BoomBoomPhase.SECONDARY_ATTACK);
            case SECONDARY_ATTACK -> squash(SCORE_2000, BoomBoomPhase.FINAL_ATTACK);
            case FINAL_ATTACK -> {
                pendingScoreReward = SCORE_4000;
                startDying(DEATH_TICKS);
            }
            default -> levelScenePlayer.getHurtBy(this);
        }
    }

    private void squash(final Reward reward, final BoomBoomPhase next) {
        pendingScoreReward = reward;
        phase = next;
        velocity = STILL;
        tenseTicks = 0;
        animationTicks = 0;
        diving = false;
        squashTicks = SQUASH_TICKS;
    }

    private void startDying(final int ticks) {
        phase = BoomBoomPhase.DYING;
        velocity = STILL;
        deathTicks = ticks;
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
    public void onSlidInto(final LevelScenePlayer levelScenePlayer) {
        hurt(levelScenePlayer);
    }

    @Override
    public void onStruckByFireball(final int knockXVelocityFixedPoint) {
        if (!isHittable() || phase == BoomBoomPhase.WAITING || phase == BoomBoomPhase.HOLDING) {
            return;
        }
        fireballHits++;
        if (fireballHits == FIREBALLS_TO_DEFEAT) {
            startDying(FIREBALL_DEATH_TICKS);
        }
    }

    @Override
    public void onStruckByKickedObject(final int knockXVelocityFixedPoint) {
        // Shells bounce off him.
    }

    @Override
    public void onTailAttack(final LevelScenePlayer levelScenePlayer) {
        // The tail does nothing to him.
    }

    @Override
    public void detach() {
        EnemyLevelObject.super.detach();
        if (ballGeometry != null) {
            gameEngine.getRootNode().detachChild(ballGeometry);
        }
        if (explosion != null) {
            explosion.detach();
        }
        if (colourRotation != null) {
            colourRotation.stop();
        }
    }

    /** Draws the picture over the body, centred on it, two pixels lower while he tenses; the ball where it is. */
    private void positionSprite() {
        if (phase == BoomBoomPhase.BALL) {
            final int rows = gameEngine.getLevelScene().getDimensions().rows();
            getScreenPixelGrid().place(
                ballGeometry,
                (float) (position.x() / TILE_SPRITE_SIZE),
                rows - (float) ((position.y() + TILE_SPRITE_SIZE) / TILE_SPRITE_SIZE),
                baseDepth
            );
            return;
        }
        final WorldOffset feetAnchor = pixelToWorldOffset(position.plusY(isTense() ? TENSE_DROP_PIXELS : 0));
        if (feetAnchor == null) {
            return;
        }
        feetAnchor
            .plus(-PICTURE_LEFT_OF_BODY_PIXELS / (float) TILE_SPRITE_SIZE, 0f, 0f)
            .applyTo(spriteGeometry, getScreenPixelGrid());
    }
}
