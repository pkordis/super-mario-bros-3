package house.x1337.app.smb3.game.object.level.enemy.shellbearing.base;

import com.jme3.scene.Geometry;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.model.game.WorldOffset;
import house.x1337.app.smb3.model.game.motion.PixelPosition;

import static com.jme3.scene.Spatial.CullHint.Always;
import static com.jme3.scene.Spatial.CullHint.Inherit;
import static house.x1337.app.smb3.GameConstants.PIXELS_TO_GAME_UNITS;
import static house.x1337.app.smb3.GameConstants.TILE_SIZE_GAME_UNITS;
import static house.x1337.app.smb3.GameConstants.Z_OFFSET_CARRIED_BEHIND_PLAYER;
import static house.x1337.app.smb3.GameConstants.Z_OFFSET_CARRIED_IN_FRONT_OF_PLAYER;
import static house.x1337.app.smb3.enumeration.enemy.ShellBearingEnemyState.HELD;
import static house.x1337.app.smb3.enumeration.enemy.ShellBearingEnemyState.NORMAL;
import static house.x1337.app.smb3.enumeration.enemy.ShellBearingEnemyState.SHELLED;

/** How a shell-bearing enemy is drawn: the walker, or its one-tile shell, shaking, flipped and carried. */
public interface ShellBearingEnemy extends ShellBearingEnemyCapabilities {
    int SHAKE_PHASE_MASK = 7;
    int SHELL_JITTER_PIXELS = 1;

    Geometry getShellGeometry();

    default boolean isShellShowing() {
        return getState() != NORMAL;
    }

    default boolean isShellShaking() {
        return (getState() == SHELLED || getState() == HELD) && getWakeUpTicks() < SHELL_SHAKE_THRESHOLD_TICKS;
    }

    default int getShellJitterPixels() {
        if (!isShellShaking()) {
            return 0;
        }
        final int phase = getWakeUpTicks() & SHAKE_PHASE_MASK;
        return phase != 0 && phase % 2 == 0 ? SHELL_JITTER_PIXELS : 0;
    }

    /** How many pixels below its position the shell is drawn. */
    default int getShellDropPixels() {
        return 0;
    }

    /** Only the walker is mirrored by its facing; a shell's art is the same whichever way it travels. */
    @Override
    default boolean isSpriteMirrored() {
        return !isShellShowing() && isFacingRight();
    }

    /**
     * Places the sprite for this tick, the walker or the shell. Bails out before touching anything when the sprites
     * have not been built, which keeps {@code motionUpdate()} free of the scene graph and therefore unit-testable.
     */
    @Override
    default void positionSprite() {
        positionSpriteAt(getPosition());
    }

    @Override
    default void drawCarriedAt(final PixelPosition anchor) {
        positionSpriteAt(anchor);
    }

    @Override
    default void showGeometryForState() {
        final boolean shelled = isShellShowing();
        showOrHide(getSpriteGeometry(), !shelled);
        showOrHide(getShellGeometry(), shelled);
    }

    /**
     * Where the shell quad is translated to: shifted for the mirror, jittered while it shakes, lowered by
     * {@link #getShellDropPixels()}, lifted a tile when it is upside down (the flip turns the quad about its bottom
     * edge), and drawn in front of or behind its holder while carried.
     *
     * @param feetAnchor the quad's unmirrored bottom-left corner, from {@code pixelToWorldOffset}
     * @return the translation to apply
     */
    default WorldOffset shellDrawOffset(final WorldOffset feetAnchor) {
        final float invertedLift = isUpsideDown() ? TILE_SIZE_GAME_UNITS : 0f;
        return WorldOffset.of(
            feetAnchor.x()
                + mirrorCompensation(TILE_SIZE_GAME_UNITS)
                - getShellJitterPixels() * PIXELS_TO_GAME_UNITS,
            feetAnchor.y() + invertedLift - getShellDropPixels() * PIXELS_TO_GAME_UNITS,
            carriedDepthOr(feetAnchor.z(), 0f)
        );
    }

    /** Places what is drawn along with the shell, at the shell's own translation; nothing by default. */
    default void positionShellDetails(final WorldOffset shellOffset) {
        // Nothing by default
    }

    private void positionSpriteAt(final PixelPosition drawPosition) {
        if (!isShellShowing()) {
            positionWalkingSprite();
            return;
        }
        final Geometry shellGeometry = getShellGeometry();
        if (shellGeometry == null) {
            return;
        }
        final WorldOffset feetAnchor = pixelToWorldOffset(drawPosition);
        if (feetAnchor == null) {
            return;
        }
        final WorldOffset shellOffset = shellDrawOffset(feetAnchor);
        shellGeometry.setLocalScale(isSpriteMirrored() ? -1f : 1f, isUpsideDown() ? -1f : 1f, 1f);
        shellOffset.applyTo(shellGeometry, getScreenPixelGrid());
        positionShellDetails(shellOffset);
    }

    /**
     * @param ownDepth   the depth to draw at when not carried
     * @param detailStep how far behind the carried shell itself to draw
     * @return the depth to draw a part of the shell at
     */
    default float carriedDepthOr(final float ownDepth, final float detailStep) {
        final LevelScenePlayer carrier = getCarrier();
        if (getState() != HELD || carrier == null) {
            return ownDepth;
        }
        final float holderDepth = carrier.getVisibility().getPlayerZ();
        final float carriedDepth = carrier.getRuntimeState().isCarriedObjectInFront()
            ? holderDepth + Z_OFFSET_CARRIED_IN_FRONT_OF_PLAYER
            : holderDepth - Z_OFFSET_CARRIED_BEHIND_PLAYER;
        return carriedDepth - detailStep;
    }

    default void showOrHide(final Geometry geometry, final boolean visible) {
        if (geometry != null) {
            geometry.setCullHint(visible ? Inherit : Always);
        }
    }
}
