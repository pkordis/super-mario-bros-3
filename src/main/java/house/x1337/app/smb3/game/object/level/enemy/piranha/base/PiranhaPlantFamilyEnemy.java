package house.x1337.app.smb3.game.object.level.enemy.piranha.base;

import com.jme3.scene.Geometry;
import house.x1337.app.smb3.enumeration.enemy.PiranhaPlantState;
import house.x1337.app.smb3.game.object.level.effect.PoofMotionManager;
import house.x1337.app.smb3.game.object.level.effect.TailAttackFlashMotionManager;
import house.x1337.app.smb3.game.object.level.enemy.animator.EnemyAnimator;
import house.x1337.app.smb3.game.object.level.enemy.base.EnemyLevelObject;
import house.x1337.app.smb3.game.level.scene.LevelScene.LevelSceneLayer;
import house.x1337.app.smb3.game.object.level.enemy.piranha.animator.PiranhaPlantFamilyAnimator;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.model.game.DimensionsPixels;
import house.x1337.app.smb3.model.game.WorldOffset;
import house.x1337.app.smb3.model.game.collision.AxisAlignedBoundingBox;
import house.x1337.app.smb3.model.game.enemy.CeilingPipeRules;
import house.x1337.app.smb3.model.game.motion.FixedPointVelocity;
import house.x1337.app.smb3.model.game.motion.PixelPosition;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.util.CastCapable;

import static com.jme3.scene.Spatial.CullHint.Always;
import static com.jme3.scene.Spatial.CullHint.Inherit;
import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.GameConstants.Z_DEPTH_PIPE_PLANT;
import static house.x1337.app.smb3.GameConstants.Z_DEPTH_POOF;
import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static house.x1337.app.smb3.enumeration.SoundEffect.KOOPA_SHELL;
import static house.x1337.app.smb3.enumeration.enemy.PiranhaPlantMode.GREEN;
import static house.x1337.app.smb3.enumeration.enemy.PiranhaPlantState.HIDDEN;
import static house.x1337.app.smb3.enumeration.enemy.PiranhaPlantState.OUT;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static java.lang.Math.abs;
import static java.lang.Math.floor;

/**
 * A plant that comes out of a pipe. It grows upwards out of the pipe below its stamp, or, placed right under a ceiling
 * pipe, hangs from it: it starts fully out, grows downwards, ignores the player's nearness and is drawn upside down.
 * See kb/dynamic-entities.md, "Piranha Plant", "Hanging from a ceiling pipe".
 */
public interface PiranhaPlantFamilyEnemy extends EnemyLevelObject, CastCapable, CeilingPipeRules {
    int ANIMATION_COUNTER_MASK = 255;
    int BOUNDING_BOX_LEFT_OFFSET = 2;
    int BOUNDING_BOX_TOP_OFFSET = 2;
    int BOUNDING_BOX_WIDTH = 12;
    int CEILING_PIPE_ABOVE_STARTER_PIXELS = 2 * TILE_SPRITE_SIZE;
    int CENTRE_ON_PIPE_PIXELS = 8;
    int HEAD_FRAME_SHIFT = 3;
    int PART_SIZE_PIXELS = TILE_SPRITE_SIZE;
    int PIPE_TOP_BELOW_STARTER_PIXELS = TILE_SPRITE_SIZE;
    int PLAYER_TOO_CLOSE_PIXELS = 27;
    int RISE_SPEED_FIXED_POINT = 16;
    int STATE_WAIT_TICKS = 48;
    double WHAM_TAIL_OFFSET_PIXELS = 16;

    PiranhaPlantState getState();
    void setState(PiranhaPlantState state);
    int getStateTimer();
    void setStateTimer(int stateTimer);
    int getAnimationCounter();
    void setAnimationCounter(int animationCounter);
    int getHeadFrameIndex();
    void setHeadFrameIndex(int headFrameIndex);
    double getOriginY();
    void setOriginY(double originY);
    int getRiseDistancePixels();
    int getCeilingDropPixels();
    boolean isHangingFromCeiling();
    void setHangingFromCeiling(boolean hangingFromCeiling);
    boolean isKilled();
    void setKilled(boolean killed);
    void setPosition(PixelPosition position);
    void setVelocity(FixedPointVelocity velocity);
    Geometry getStemGeometry();
    void setStemGeometry(Geometry stemGeometry);
    void refreshHeadFrame();

    default int getStateWaitTicks() {
        return STATE_WAIT_TICKS;
    }

    default void faceThePlayer() {
        // Do nothing by default
    }

    default void attackWhileOut() {
        // Do nothing by default
    }

    @Override
    default void spawnIntoScene() {
        if (isSpawnedIntoScene()) {
            return;
        }
        final EnemyAnimator<?, ? extends PiranhaPlantFamilyEnemy> enemyAnimator = getAnimator();
        if (enemyAnimator instanceof PiranhaPlantFamilyAnimator<?, ? extends PiranhaPlantFamilyEnemy> animator) {
            final PiranhaPlantFamilyAnimator<?, PiranhaPlantFamilyEnemy> castedAnimator = checkedCast(animator);
            setSpawnedIntoScene(true);
            takeUpPlacement();

            setSpriteGeometry(castedAnimator.buildSprite(this));
            setStemGeometry(castedAnimator.buildStemSprite(this));
            getGameEngine().getRootNode().attachChild(getSpriteGeometry());
            getGameEngine().getRootNode().attachChild(getStemGeometry());
            positionPlantSprites();
        } else {
            throw new IllegalStateException(
                "Instances of this interface must have animators for the PiranhaPlantFamilyEnemy"
            );
        }
    }

    <T extends EnemyAnimator<?, ? extends PiranhaPlantFamilyEnemy>> T getAnimator();

    /**
     * Takes the pipe it was placed by. Right under a ceiling pipe it hangs from it, fully out at the start of its
     * cycle; otherwise it stays hidden in the pipe below. Either way its origin is where it is now.
     */
    default void takeUpPlacement() {
        final PixelPosition position = getPosition();
        final int starterX = (int) floor(position.x() - CENTRE_ON_PIPE_PIXELS);
        final int starterY = (int) floor(position.y() - PIPE_TOP_BELOW_STARTER_PIXELS);
        if (isUnderACeilingPipe(staticEnvironmentTiles(), starterX, starterY)) {
            setHangingFromCeiling(true);
            setPosition(position.plusY(
                getCeilingDropPixels() - CEILING_PIPE_ABOVE_STARTER_PIXELS - PIPE_TOP_BELOW_STARTER_PIXELS
            ));
            setState(OUT);
        }
        setOriginY(getPosition().y());
    }

    @Override
    default void motionUpdate() {
        if (isExpired()) {
            return;
        }
        if (isKilled()) {
            setExpired(true);
            return;
        }
        tickPipePlant();
        positionPlantSprites();
    }

    default void tickPipePlant() {
        if (getStateTimer() > 0) {
            setStateTimer(getStateTimer() - 1);
        }
        faceThePlayer();
        final int headFrame = (getAnimationCounter() >> HEAD_FRAME_SHIFT) & 1;
        if (headFrame != getHeadFrameIndex()) {
            setHeadFrameIndex(headFrame);
            refreshHeadFrame();
        }
        setAnimationCounter((getAnimationCounter() + 1) & ANIMATION_COUNTER_MASK);

        switch (getState()) {
            case HIDDEN -> hideInPipe();
            case EMERGING -> emerge();
            case OUT -> stayOut();
            case RETRACTING -> retract();
        }
    }

    default void hideInPipe() {
        if (getStateTimer() != 0 || !isHangingFromCeiling() && isPlayerTooClose()) {
            return;
        }
        advanceState();
    }

    default void emerge() {
        if (isHangingFromCeiling()) {
            lowerToOrigin();
        } else {
            raiseToTop();
        }
    }

    default void stayOut() {
        attackWhileOut();
        if (getStateTimer() != 0) {
            return;
        }
        advanceState();
    }

    default void retract() {
        if (isHangingFromCeiling()) {
            raiseToTop();
        } else {
            lowerToOrigin();
        }
    }

    default void advanceState() {
        setState(getState().next());
        setStateTimer(getStateWaitTicks());
    }

    default boolean isPlayerTooClose() {
        final PixelPosition position = getPosition();
        return getCollisionGrid()
            .findClosestPlayerTo(position.x(), position.y())
            .map(player -> abs(floor(player.getPosition().getX()) - floor(position.x())) <= PLAYER_TOO_CLOSE_PIXELS)
            .orElse(false);
    }

    default boolean isExposed() {
        return !isKilled() && getState() != HIDDEN;
    }

    @Override
    default AxisAlignedBoundingBox getBounds() {
        return AxisAlignedBoundingBox.ofSize(
            getPosition().plus(BOUNDING_BOX_LEFT_OFFSET, BOUNDING_BOX_TOP_OFFSET),
            getBoundsPixels()
        );
    }

    @Override
    default boolean canBeStomped() {
        return false;
    }

    @Override
    default boolean isHittable() {
        return !isKilled();
    }

    @Override
    default boolean isDefeated() {
        return isKilled();
    }

    @Override
    default boolean isKilledByRammedObject() {
        return isExposed();
    }

    @Override
    default void hurt(final LevelScenePlayer levelScenePlayer) {
        if (!canHurtPlayer()) {
            return;
        }
        levelScenePlayer.getHurtBy(this);
    }

    @Override
    default void onCollisionFromAbove(final LevelScenePlayer levelScenePlayer) {
        hurt(levelScenePlayer);
    }

    @Override
    default void onCollisionFromBelow(final LevelScenePlayer levelScenePlayer) {
        hurt(levelScenePlayer);
    }

    @Override
    default void onPlayerOverlap(final LevelScenePlayer levelScenePlayer) {
        hurt(levelScenePlayer);
    }

    @Override
    default void onTailAttack(final LevelScenePlayer levelScenePlayer) {
        if (!isExposed()) {
            return;
        }
        final double playerX = levelScenePlayer.getPosition().getX();
        final boolean playerOnTheLeft = playerX < getPosition().x();
        final double tailSideOffset = playerOnTheLeft ? WHAM_TAIL_OFFSET_PIXELS : -WHAM_TAIL_OFFSET_PIXELS;
        getBean(TailAttackFlashMotionManager.class).spawn(
            getGameEngine(),
            of(
                playerX + tailSideOffset,
                levelScenePlayer.getPosition().getY() + WHAM_TAIL_OFFSET_PIXELS
            )
        );
        setPendingScoreReward(levelScenePlayer.currentKillChain());
        getSoundPlayer().play(KOOPA_SHELL);
        killInAPoof();
    }

    @Override
    default void onStruckByKickedObject(final int knockXVelocityFixedPoint) {
        if (!isExposed()) {
            return;
        }
        killInAPoof();
    }

    @Override
    default DimensionsPixels getFireballHitBox() {
        return getMode() == GREEN ? FIREBALL_HIT_BOX_TALL : FIREBALL_HIT_BOX_MEDIUM;
    }

    default void killInAPoof() {
        setKilled(true);
        getBean(PoofMotionManager.class).spawnPoofDeath(
            getGameEngine(),
            partWorldOffset(getPosition().y(), Z_DEPTH_POOF)
        );
    }

    /**
     * Places the head over the stem, both at the plant's X, in the baked layers' bucket behind the pipe. A plant
     * hanging from a ceiling pipe has its head under its stem.
     */
    default void positionPlantSprites() {
        final Geometry head = getSpriteGeometry();
        final Geometry stem = getStemGeometry();
        if (head == null || stem == null) {
            return;
        }
        final boolean drawn = isExposed();
        head.setCullHint(drawn ? Inherit : Always);
        stem.setCullHint(drawn ? Inherit : Always);
        if (!drawn) {
            return;
        }
        final double top = getPosition().y();
        final boolean hanging = isHangingFromCeiling();
        placeHead(head, partWorldOffset(hanging ? top + PART_SIZE_PIXELS : top, Z_DEPTH_PIPE_PLANT));
        placeFlipped(stem, partWorldOffset(hanging ? top : top + PART_SIZE_PIXELS, Z_DEPTH_PIPE_PLANT), false, hanging);
    }

    /** Puts the head quad at its offset, upside down when hanging. The fire plant overrides it to aim the head. */
    default void placeHead(final Geometry head, final WorldOffset offset) {
        placeFlipped(head, offset, false, isHangingFromCeiling());
    }

    default void placeFlipped(
        final Geometry part,
        final WorldOffset offset,
        final boolean horizontally,
        final boolean vertically
    ) {
        part.setLocalScale(horizontally ? -1f : 1f, vertically ? -1f : 1f, 1f);
        placePart(
            part,
            horizontally ? offset.x() + getSpriteDimensions().width() : offset.x(),
            vertically ? offset.y() + getSpriteDimensions().height() : offset.y(),
            offset.z()
        );
    }

    default WorldOffset partWorldOffset(final double pixelTop, final float depth) {
        final int rows = getGameEngine().getLevelScene().getDimensions().rows();
        return WorldOffset.of(
            (float) (getPosition().x() / TILE_SPRITE_SIZE),
            rows - (float) ((pixelTop + PART_SIZE_PIXELS) / TILE_SPRITE_SIZE) - 1f / TILE_SPRITE_SIZE,
            depth
        );
    }

    @Override
    default void detach() {
        EnemyLevelObject.super.detach();
        detachPart(getStemGeometry());
    }

    private void raiseToTop() {
        if (getPosition().y() <= getOriginY() - getRiseDistancePixels()) {
            advanceState();
            return;
        }
        moveVertically(-RISE_SPEED_FIXED_POINT);
    }

    private void lowerToOrigin() {
        if (getPosition().y() + 1 >= getOriginY()) {
            advanceState();
            return;
        }
        moveVertically(RISE_SPEED_FIXED_POINT);
    }

    private Tile[][] staticEnvironmentTiles() {
        final LevelSceneLayer layer = getGameEngine().getLevelScene().getStaticEnvironmentLayer();
        return layer == null ? null : layer.getTiles();
    }

    private void moveVertically(final int yVelocityFixedPoint) {
        final FixedPointVelocity velocity = getVelocity().withY(yVelocityFixedPoint);
        setVelocity(velocity);
        setPosition(getPosition().steppedY(velocity));
    }
}
