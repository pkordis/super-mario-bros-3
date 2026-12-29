package house.x1337.app.smb3.game.object.level.enemy.goomba.paragoomba.base;

import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.object.level.enemy.goomba.minigoomba.motion.MiniGoombaMotionManager;
import house.x1337.app.smb3.model.game.WorldOffset;
import house.x1337.app.smb3.model.game.motion.FixedPointVelocity;
import house.x1337.app.smb3.model.game.motion.PixelPosition;
import lombok.Data;
import lombok.EqualsAndHashCode;

import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static house.x1337.app.smb3.game.object.level.enemy.goomba.paragoomba.base.MiniGoombaDispensingCapable.DispenserPhase.*;

@Data
@EqualsAndHashCode(callSuper = false)
public abstract class MiniGoombaDispensingCapable extends ParaGoombaFamilyEnemy {
    public static final String MINI_GOOMBA_DISPENSER_ATTRIBUTE = "miniGoombaDispenser";
    private static final int DISPENSER_ABOVE_PLAYER_PIXELS = 56;
    private static final int DISPENSER_BOB_PHASE_BIT = 16;
    private static final int DISPENSER_BOB_Y_VELOCITY_FIXED_POINT = 8;
    private static final int DISPENSER_CHASE_LIMIT_FIXED_POINT = 20;
    private static final int DISPENSER_CLIMB_WING_STEP = 3;
    private static final int DISPENSER_CLIMB_Y_VELOCITY_FIXED_POINT = -16;
    private static final int DISPENSER_DROP_PERIOD_MASK = 31;
    private static final int DISPENSER_DROP_WING_STEP = 2;
    private static final int DISPENSER_LIFT_FIXED_POINT = 2;
    private static final int DISPENSER_PHASE_TICKS = 128;
    private static final int DISPENSER_WINGS_DOWN_TICKS = 32;
    private static final int MINI_GOOMBA_SPAWN_OFFSET_PIXELS = 4;

    private DispenserPhase dispenserPhase = FLUTTER_DOWN;
    private boolean miniGoombaDispenser;
    private int dispenserClock;
    private int dispenserTimer;
    private int dispenserTurnClock;
    private int miniGoombasToDrop;

    /** The three things a mini-goomba dispenser does in turn. See kb/mini-goomba.md. */
    public enum DispenserPhase {
        FLUTTER_DOWN,
        FLY_ABOVE_PLAYER,
        DROP_MINI_GOOMBAS
    }


    public abstract boolean isCeilingContact();
    public abstract boolean isGroundContact();
    public abstract boolean isWallContact();
    public abstract void setFacingRight(boolean facingRight);
    public abstract void onBumpedFromBelow();

    @Override
    public void spawnIntoScene() {
        super.spawnIntoScene();
    }

    /** Starts a dispensing phase, which may drop as many as the closest player has room for. */
    private void beginDispensing() {
        final PixelPosition position = getPosition();
        final GameEngine gameEngine = getGameEngine();
        dispenserPhase = DROP_MINI_GOOMBAS;
        dispenserTimer = DISPENSER_PHASE_TICKS;
        final int clinging = gameEngine
            .getCollisionGrid()
            .findClosestPlayerTo(position.x(), position.y())
            .map(player -> player.getRuntimeState().getMiniGoombasClinging())
            .orElse(0);
        miniGoombasToDrop = Math.max(0, MiniGoombaMotionManager.MAX_CLINGING - clinging);
    }

    /**
     * Climbs, through the level's tiles, to {@value #DISPENSER_ABOVE_PLAYER_PIXELS} px above the player and stops
     * there. It is moved up twice a frame, as the original moves it, so it climbs at twice the velocity.
     */
    @Override
    public void flyAbovePlayer() {
        flapWings(false);
        final FixedPointVelocity velocity = getVelocity();
        if (closestPlayerY() - getPosition().y() >= DISPENSER_ABOVE_PLAYER_PIXELS) {
            setVelocity(velocity.withY(velocity.rising() ? velocity.y() + 1 : 0));
            if (getVelocity().y() == 0) {
                beginDispensing();
                return;
            }
        } else {
            setVelocity(velocity.withY(DISPENSER_CLIMB_Y_VELOCITY_FIXED_POINT));
        }
        setPosition(getPosition().steppedY(getVelocity()));
        chaseTheClosestPlayer();
    }

    public void flapWings(final boolean isAboutToDispenseMinis) {
        flapWings(isAboutToDispenseMinis ? DISPENSER_DROP_WING_STEP : DISPENSER_CLIMB_WING_STEP);
    }

    /**
     * One frame of a mini-goomba dispenser: it flutters down, flies up above the player and hangs there dropping
     * mini-goombas, over and over. See kb/mini-goomba.md.
     */
    public void dispenserMotionUpdate() {
        if (dispenserTimer > 0) {
            dispenserTimer--;
        }
        final boolean rising = getVelocity().rising();
        advanceWalkFrame();
        switch (dispenserPhase) {
            case FLUTTER_DOWN -> flutterDown();
            case FLY_ABOVE_PLAYER -> flyAbovePlayer();
            case DROP_MINI_GOOMBAS -> dropMiniGoombas();
        }
        if (isOnABumpedBlock(rising)) {
            onBumpedFromBelow();
            return;
        }
        positionSprite();
    }

    public void flutterDown() {
        final boolean facingRight = isFacingRight();
        dispenserClock = (dispenserClock + 1) & OBJECT_CLOCK_WRAP;
        setVelocity(getVelocity().directedX(facingRight, WALK_SPEED_FIXED_POINT));
        moveHorizontally();
        moveVertically();
        setVelocity(getVelocity()
            .falling(GRAVITY_FIXED_POINT, MAX_FALL_FIXED_POINT)
            .plusY(-DISPENSER_LIFT_FIXED_POINT)
        );
        if (isCeilingContact()) {
            setVelocity(getVelocity().withY(CEILING_BOUNCE_Y_VELOCITY_FIXED_POINT));
        }
        final boolean groundContact = isGroundContact();
        holdWings(!groundContact || dispenserTimer < DISPENSER_WINGS_DOWN_TICKS);
        if (groundContact) {
            if ((dispenserClock & REFACE_PERIOD_MASK) == 0) {
                faceClosestPlayer();
            }
            if (dispenserTimer == 0) {
                dispenserPhase = FLY_ABOVE_PLAYER;
            }
        }
        turnAroundAtAWall();
    }

    protected void turnAroundAtAWall() {
        if (isWallContact()) {
            setFacingRight(!isFacingRight());
        }
    }

    private void dropMiniGoombas() {
        if (dispenserTimer == 0) {
            dispenserPhase = FLUTTER_DOWN;
            dispenserTimer = DISPENSER_PHASE_TICKS;
        }
        flapWings(true);
        dispenserClock = (dispenserClock + 1) & OBJECT_CLOCK_WRAP;
        if ((dispenserClock & DISPENSER_DROP_PERIOD_MASK) == 0 && miniGoombasToDrop > 0) {
            miniGoombasToDrop--;
            getBean(MiniGoombaMotionManager.class).spawn(
                getGameEngine(),
                getPosition().plus(MINI_GOOMBA_SPAWN_OFFSET_PIXELS, MINI_GOOMBA_SPAWN_OFFSET_PIXELS),
                getColorVariant()
            );
        }
        setVelocity(getVelocity().withY((dispenserClock & DISPENSER_BOB_PHASE_BIT) != 0
            ? -DISPENSER_BOB_Y_VELOCITY_FIXED_POINT
            : DISPENSER_BOB_Y_VELOCITY_FIXED_POINT)
        );
        chaseTheClosestPlayer();
    }

    /** Speeds up towards the way it faces, ignoring the level, and turns to the player every 64 ticks. */
    private void chaseTheClosestPlayer() {
        final boolean facingRight = isFacingRight();
        final int limit = facingRight ? DISPENSER_CHASE_LIMIT_FIXED_POINT : -DISPENSER_CHASE_LIMIT_FIXED_POINT;
        if (getVelocity().x() != limit) {
            setVelocity(getVelocity().plusX(facingRight ? 1 : -1));
        }
        dispenserTurnClock = (dispenserTurnClock + 1) & OBJECT_CLOCK_WRAP;
        if ((dispenserTurnClock & REFACE_PERIOD_MASK) == 0) {
            faceClosestPlayer();
        }
        setPosition(getPosition().steppedX(getVelocity()).steppedY(getVelocity()));
    }

    public void positionSprite() {
        final WorldOffset worldOffset = pixelToWorldOffset(getPosition());
        if (worldOffset == null) {
            return;
        }

        // Always upright and always winged: this class only ever draws the live, flying object. The
        // inverted corpse belongs to the replacement Goomba, which both defeat responses hand
        // the slot to before this Para-Goomba stops being drawn at all.
        worldOffset.applyTo(getSpriteGeometry(), getScreenPixelGrid());
        positionWings(worldOffset);
    }

    private double closestPlayerY() {
        final GameEngine gameEngine = getGameEngine();
        final PixelPosition position = getPosition();
        return gameEngine
            .getCollisionGrid()
            .findClosestPlayerTo(position.x(), position.y())
            .map(player -> player.getPosition().getY())
            .orElse(position.y());
    }
}
