package house.x1337.app.smb3.game.player.level.animator;

import com.jme3.math.Vector3f;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.texture.Texture;
import house.x1337.app.smb3.enumeration.PlayerMode;
import house.x1337.app.smb3.enumeration.PlayerMovement;
import house.x1337.app.smb3.enumeration.PlayerOrientationHorizontal;
import house.x1337.app.smb3.game.player.PlayerModeAware;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.model.game.player.PlayerAnimatorAssetsMoving;
import house.x1337.app.smb3.model.game.player.PlayerRuntimeState;
import house.x1337.app.smb3.model.game.player.level.LevelScenePlayerAnimatorSpecifications;
import lombok.Data;

import static com.jme3.material.RenderState.FaceCullMode.Off;
import static house.x1337.app.smb3.GameConstants.PIXELS_TO_GAME_UNITS;
import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.enumeration.PlayerOrientationHorizontal.LEFT;
import static house.x1337.app.smb3.enumeration.PlayerOrientationHorizontal.RIGHT;
import static house.x1337.app.smb3.enumeration.PlayerMovement.POWER_RUNNING;
import static house.x1337.app.smb3.enumeration.PlayerMovement.SLIDING;
import static house.x1337.app.smb3.enumeration.PlayerMovement.STILL;
import static house.x1337.app.smb3.enumeration.PlayerMovement.SWIMMING;
import static java.lang.Math.abs;
import static java.lang.Math.min;

@Data
public abstract class BaseLevelScenePlayerAnimator<A extends PlayerAnimatorAssetsMoving>
    implements
        LevelScenePlayerAnimator<A>,
        PlayerModeAware {
    static final int[] WALK_ANIM_TICK_MAX = {7, 6, 5, 4, 3, 2, 1, 1, 1};
    static final int AIRBORNE_HOLD_FRAME = 0;
    static final int AIRBORNE_HOLD_FRAME_SMALL = 1;
    static final int FACE_FORWARD_FRAME = -2;
    static final int KICK_FRAME = -3;
    static final int RUN_OFF_WALK_TICKS_PER_FRAME = 2;
    static final int STANDING_WALK_FRAME = 2;
    static final int SOMERSAULT_BEATS_MASK = 7;
    static final int SOMERSAULT_BEATS_PER_HALF_TURN = 4;
    static final int SOMERSAULT_FRAME_KEY_BASE = 100;
    static final int STROKE_FRAMES = 6;
    static final int SWIM_IDLE_FRAME_KEY_BASE = 310;
    static final int SWIM_IDLE_SHIFT = 4;
    static final int SWIM_IDLE_TICKS = 48;
    static final int SWIM_STROKE_FRAME_KEY_BASE = 300;
    static final int SWIM_WALK_FRAMES = 4;

    private A assets;
    private LevelScenePlayerAnimatorSpecifications specifications;
    private PlayerMovement lastRenderedState;
    private PlayerOrientationHorizontal lastOrientation;
    private boolean wasCarryPosed;
    private boolean wasKickPosed;
    private boolean wasPipePosed;
    private boolean wasSomersaulting;
    private boolean wasSwimPosed;
    private int lastWalkFrame = -1;
    private int walkAnimTicks;
    private int walkFrameIndex;
    private int swimFrameCounter;
    private int swimStrokes;
    private int swimTicks;
    private int swimWalkFrame;

    @Override
    public String getFramesParentContext() {
        return "sprites/player/%s/level/%s/"
            .formatted(
                getIdentity().getAnimationFramesPath(),
                getMode().name().toLowerCase()
            );
    }

    protected final void advanceWalkAnimation(final double absDx) {
        final int rawVel = (int) (absDx * TILE_SPRITE_SIZE);
        final int tickIndex = min(rawVel >> 3, WALK_ANIM_TICK_MAX.length - 1);
        advanceWalkFrameEvery(WALK_ANIM_TICK_MAX[tickIndex]);
    }

    private void advanceWalkFrameEvery(final int ticksPerFrame) {
        walkAnimTicks++;
        if (walkAnimTicks >= ticksPerFrame) {
            walkAnimTicks = 0;
            walkFrameIndex = (walkFrameIndex + 1) % specifications.getWalkFrameSequence().length;
        }
    }

    protected final boolean frameChanged(
        final PlayerMovement state,
        final PlayerOrientationHorizontal orientation,
        final int frame
    ) {
        return lastRenderedState != state || lastOrientation != orientation || lastWalkFrame != frame;
    }

    protected final void markRendered(
        final PlayerMovement state,
        final PlayerOrientationHorizontal orientation,
        final int frame
    ) {
        lastRenderedState = state;
        lastOrientation = orientation;
        lastWalkFrame = frame;
    }

    protected final void renderStill(
        final Node node,
        final PlayerOrientationHorizontal orientation,
        final Texture stillTexture
    ) {
        walkAnimTicks = 0;
        walkFrameIndex = STANDING_WALK_FRAME;
        if (frameChanged(STILL, orientation, -1)) {
            rebuildWithTexture(node, stillTexture, orientation);
            markRendered(STILL, orientation, -1);
        }
    }

    protected final void renderSlide(
        final Node node,
        final PlayerOrientationHorizontal orientation,
        final Texture slideTexture
    ) {
        walkAnimTicks = 0;
        walkFrameIndex = 0;
        if (frameChanged(SLIDING, orientation, -1)) {
            rebuildWithTexture(node, slideTexture, orientation);
            markRendered(SLIDING, orientation, -1);
        }
    }

    protected final void renderWalkRun(
        final Node node,
        final LevelScenePlayer levelScenePlayer,
        final PlayerMovement movement,
        final PlayerOrientationHorizontal orientation
    ) {
        if (levelScenePlayer.isRunningOff()) {
            // The end-level walk-off steps at a fixed quick beat of its own, faster than a walk at its speed
            advanceWalkFrameEvery(RUN_OFF_WALK_TICKS_PER_FRAME);
        } else {
            // Walking uphill, the legs move one tick faster than the speed alone would have them
            if (levelScenePlayer.getRuntimeState().isWalkingUphill(levelScenePlayer.getPosition().getDX())) {
                walkAnimTicks++;
            }
            advanceWalkAnimation(abs(levelScenePlayer.getPosition().getDX()));
        }

        final boolean powerRunning = movement == POWER_RUNNING;
        final int[] frameSequence = powerRunning
            ? specifications.getRunFrameSequence() : specifications.getWalkFrameSequence();
        final int currentSpriteFrame = frameSequence[walkFrameIndex];
        if (frameChanged(movement, orientation, currentSpriteFrame)) {
            final Texture texture = powerRunning
                ? assets.run()[currentSpriteFrame]
                : assets.walk()[currentSpriteFrame];
            rebuildWithTexture(node, texture, orientation);
            markRendered(movement, orientation, currentSpriteFrame);
        }
    }

    /**
     * Draws the star invincibility's air flip, a somersault that turns upside down and back every few frames.
     *
     * @param somersault the four frames of the roll
     * @return {@code true} if the flip owns the drawing this tick
     */
    protected final boolean renderSomersault(
        final Node node,
        final LevelScenePlayer levelScenePlayer,
        final Texture[] somersault
    ) {
        final PlayerRuntimeState runtimeState = levelScenePlayer.getRuntimeState();
        if (!runtimeState.isAirFlipping() || !runtimeState.isInAir()) {
            if (wasSomersaulting) {
                wasSomersaulting = false;
                lastRenderedState = null;
                lastOrientation = null;
                lastWalkFrame = -1;
            }
            return false;
        }

        final int beat = levelScenePlayer.getGameEngine().getLevelFrameCounter().getTicks() >> 1;
        final int frame = beat & (somersault.length - 1);
        final boolean upsideDown = (beat & SOMERSAULT_BEATS_MASK) >= SOMERSAULT_BEATS_PER_HALF_TURN;
        final boolean mirrored = upsideDown ^ (levelScenePlayer.getPosition().getDX() < 0);
        final PlayerOrientationHorizontal orientation = mirrored ? RIGHT : LEFT;
        final int frameKey = SOMERSAULT_FRAME_KEY_BASE + frame + (upsideDown ? somersault.length : 0);
        final PlayerMovement movement = runtimeState.getMovement();
        if (!wasSomersaulting || frameChanged(movement, orientation, frameKey)) {
            // The roll is wider than the body, so it is centred on it
            final float centring = (specifications.getQuadWidth() - TILE_SPRITE_SIZE * PIXELS_TO_GAME_UNITS) / 2;
            rebuildWithTexture(
                node,
                somersault[frame],
                orientation,
                specifications.getQuadWidth(),
                specifications.getQuadHeight(),
                centring,
                centring
            );
            if (upsideDown) {
                turnUpsideDown(node, specifications.getQuadHeight());
            }
            markRendered(movement, orientation, frameKey);
        }
        wasSomersaulting = true;
        return true;
    }

    private void turnUpsideDown(
        final Node node,
        final float quadHeight
    ) {
        final Spatial quad = node.getChild(0);
        final Vector3f scale = quad.getLocalScale();
        quad.setLocalScale(scale.x, -1, scale.z);
        quad.move(0, quadHeight, 0);
        ((Geometry) quad).getMaterial().getAdditionalRenderState().setFaceCullMode(Off);
    }

    /**
     * Draws a swimmer off the pool floor: the stroke for each press of the jump key, at most one more queued behind
     * it, else the idle paddle. The frames step at the walk's pace for the speed. See kb/water.md, "Animation".
     *
     * @return {@code true} if the swim owns the drawing this tick
     */
    protected final boolean renderSwimPose(
        final Node node,
        final LevelScenePlayer levelScenePlayer,
        final PlayerOrientationHorizontal orientation
    ) {
        final PlayerRuntimeState runtimeState = levelScenePlayer.getRuntimeState();
        if (!runtimeState.isInWater()) {
            swimStrokes = 0;
        }
        if (runtimeState.getMovement() != SWIMMING) {
            if (wasSwimPosed) {
                wasSwimPosed = false;
                lastRenderedState = null;
                lastOrientation = null;
                lastWalkFrame = -1;
            }
            return false;
        }

        final double dx = levelScenePlayer.getPosition().getDX();
        final int frameKey = nextSwimFrameKey(
            dx,
            runtimeState.isSwimStroked(),
            levelScenePlayer.getGameEngine().getLevelFrameCounter().getTicks()
        );
        if (!wasSwimPosed || frameChanged(SWIMMING, orientation, frameKey)) {
            final Texture texture = frameKey >= SWIM_IDLE_FRAME_KEY_BASE
                ? assets.swimIdle()[frameKey - SWIM_IDLE_FRAME_KEY_BASE]
                : assets.swimStroke()[frameKey - SWIM_STROKE_FRAME_KEY_BASE];
            rebuildWithTexture(node, texture, orientation);
            markRendered(SWIMMING, orientation, frameKey);
        }
        wasSwimPosed = true;
        return true;
    }

    /** Advances the swim by one tick and returns the frame it shows, as a stroke or an idle frame key. */
    final int nextSwimFrameKey(
        final double dx,
        final boolean stroked,
        final int levelTicks
    ) {
        final int tickIndex = min(((int) (abs(dx) * TILE_SPRITE_SIZE)) >> 3, WALK_ANIM_TICK_MAX.length - 1);
        swimTicks++;
        if (swimTicks >= WALK_ANIM_TICK_MAX[tickIndex]) {
            swimTicks = 0;
            swimWalkFrame = (swimWalkFrame + 1) % SWIM_WALK_FRAMES;
            swimFrameCounter++;
        }
        if (stroked) {
            if (swimStrokes == 0) {
                swimFrameCounter = 0;
                swimTicks = 0;
            }
            swimStrokes++;
        }
        if (swimStrokes == 0) {
            if (dx == 0) {
                swimWalkFrame = (levelTicks & SWIM_IDLE_TICKS) >> SWIM_IDLE_SHIFT;
            }
            return SWIM_IDLE_FRAME_KEY_BASE + swimWalkFrame;
        }
        int strokeFrame = swimFrameCounter;
        if (swimFrameCounter >= STROKE_FRAMES) {
            swimStrokes--;
            if (swimStrokes > 0) {
                swimStrokes = 1;
                swimFrameCounter = 0;
                swimTicks = 0;
                strokeFrame = 0;
            } else {
                strokeFrame = STROKE_FRAMES - 1;
            }
        }
        return SWIM_STROKE_FRAME_KEY_BASE + strokeFrame % assets.swimStroke().length;
    }

    public void resetState() {
        lastRenderedState = null;
        lastOrientation = null;
        lastWalkFrame = -1;
        walkAnimTicks = 0;
        walkFrameIndex = 0;
        wasCarryPosed = false;
        wasKickPosed = false;
        wasPipePosed = false;
        wasSomersaulting = false;
        wasSwimPosed = false;
        swimFrameCounter = 0;
        swimStrokes = 0;
        swimTicks = 0;
        swimWalkFrame = 0;
    }

    @Override
    public void startWalkCycle() {
        walkFrameIndex = 0;
        walkAnimTicks = 0;
    }

    static int pipePoseFrame(final PlayerRuntimeState runtimeState, final int[] walkFrameSequence) {
        if (runtimeState.isEnteringSidePipe() || runtimeState.isExitingSidePipe()) {
            return walkFrameSequence[runtimeState.getPipeWalkBeat() % walkFrameSequence.length];
        }
        return FACE_FORWARD_FRAME;
    }

    /** A player held still is drawn standing, in the air too, whatever else it is doing. */
    protected final boolean renderHeldStill(
        final Node node,
        final LevelScenePlayer levelScenePlayer,
        final PlayerOrientationHorizontal orientation,
        final Texture stillTexture
    ) {
        if (!levelScenePlayer.getRuntimeState().isHeldStill()) {
            return false;
        }
        renderStill(node, orientation, stillTexture);
        return true;
    }

    protected final boolean renderPipePose(
        final Node node,
        final LevelScenePlayer levelScenePlayer,
        final PlayerOrientationHorizontal orientation
    ) {
        final PlayerRuntimeState runtimeState = levelScenePlayer.getRuntimeState();
        if (!runtimeState.isInPipe()) {
            if (wasPipePosed) {
                wasPipePosed = false;
                lastRenderedState = null;
                lastOrientation = null;
                lastWalkFrame = -1;
            }
            return false;
        }

        final PlayerMovement movement = runtimeState.getMovement();
        final int frame = pipePoseFrame(runtimeState, specifications.getWalkFrameSequence());
        if (!wasPipePosed || frameChanged(movement, orientation, frame)) {
            if (frame == FACE_FORWARD_FRAME) {
                // Texture-derived, as in renderCarryPose: every mode's camera-facing pose is narrower than its canvas
                rebuildWithTextureDerivedQuad(node, assets.faceForward(), orientation);
            } else {
                rebuildWithTexture(node, assets.walk()[frame], orientation);
            }
            markRendered(movement, orientation, frame);
        }
        wasPipePosed = true;
        return true;
    }

    protected final boolean renderKickPose(
        final Node node,
        final LevelScenePlayer levelScenePlayer,
        final PlayerOrientationHorizontal orientation
    ) {
        if (!levelScenePlayer.getRuntimeState().isKicking()) {
            if (wasKickPosed) {
                // The pose that follows may be the very state the kick rendered under, so the dedup cache
                // has to be invalidated outright or the quad would never be rebuilt.
                wasKickPosed = false;
                wasCarryPosed = false;
                lastRenderedState = null;
                lastOrientation = null;
                lastWalkFrame = -1;
            }
            return false;
        }

        final PlayerMovement movement = levelScenePlayer.getRuntimeState().getMovement();
        if (!wasKickPosed || frameChanged(movement, orientation, KICK_FRAME)) {
            rebuildWithTexture(
                node,
                assets.kick(),
                orientation,
                specifications.getQuadWidth(),
                specifications.getQuadHeight(),
                0f,
                specifications.getKickLeadingOffset()
            );
            markRendered(movement, orientation, KICK_FRAME);
        }
        wasKickPosed = true;
        return true;
    }

    protected final boolean renderCarryPose(
        final Node node,
        final LevelScenePlayer levelScenePlayer,
        final PlayerOrientationHorizontal orientation
    ) {
        final PlayerRuntimeState runtimeState = levelScenePlayer.getRuntimeState();
        final boolean turningAround = runtimeState.isTurningAroundWhileCarrying();
        if (!turningAround && !runtimeState.isCarrying()) {
            if (wasCarryPosed) {
                // Dropping back to the ordinary frames needs a forced rebuild, since the movement state
                // the carry rendered under may not have changed at all.
                wasCarryPosed = false;
                lastRenderedState = null;
                lastOrientation = null;
                lastWalkFrame = -1;
            }
            return false;
        }

        final PlayerMovement movement = runtimeState.getMovement();
        final int frame;
        final Texture texture;
        if (turningAround) {
            frame = FACE_FORWARD_FRAME;
            texture = assets.faceForward();
        } else if (runtimeState.isInAir()) {
            frame = isSmall() ? AIRBORNE_HOLD_FRAME_SMALL : AIRBORNE_HOLD_FRAME;
            texture = holdFrame(frame);
        } else {
            final double absDx = abs(levelScenePlayer.getPosition().getDX());
            if (absDx > 0) {
                advanceWalkAnimation(absDx);
            } else {
                walkAnimTicks = 0;
                walkFrameIndex = STANDING_WALK_FRAME;
            }
            frame = walkFrameIndex;
            texture = holdFrame(frame);
        }

        if (!wasCarryPosed || frameChanged(movement, orientation, frame)) {
            // Texture-derived rather than mode-derived: big Mario's hold poses and every mode's
            // camera-facing pose are narrower than their canvas. See rebuildWithTextureDerivedQuad.
            rebuildWithTextureDerivedQuad(node, texture, orientation);
            markRendered(movement, orientation, frame);
        }
        wasCarryPosed = true;
        return true;
    }

    private Texture holdFrame(final int beat) {
        final Texture[] hold = assets.hold();
        return hold[beat % hold.length];
    }

    protected final void rebuildWithTexture(
        final Node node,
        final Texture texture,
        final PlayerOrientationHorizontal orientation,
        final float quadWidth,
        final float rightPadding
    ) {
        rebuildWithTexture(
            node,
            texture,
            orientation,
            quadWidth,
            specifications.getQuadHeight(),
            rightPadding
        );
    }

    @Override
    public final void rebuildWithTexture(
        final Node node,
        final Texture texture,
        final PlayerOrientationHorizontal orientation
    ) {
        rebuildWithTexture(
            node,
            texture,
            orientation,
            specifications.getQuadWidth(),
            specifications.getRightPadding()
        );
    }

    public final void setMode(final PlayerMode playerMode) {
        throw new UnsupportedOperationException(
            "Implementations of BaseLevelScenePlayerAnimator cannot have player's mode changed. It must be final"
        );
    }
}
