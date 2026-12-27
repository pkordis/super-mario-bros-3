package house.x1337.app.smb3.game.object.level.enemy.koopa.base;

import com.jme3.scene.Geometry;
import house.x1337.app.smb3.enumeration.enemy.ShellBearingEnemyState;
import house.x1337.app.smb3.game.object.level.enemy.base.SlotSuccessor;
import house.x1337.app.smb3.game.object.level.enemy.shellbearing.base.ShellBearingEnemy;
import house.x1337.app.smb3.model.game.WorldOffset;

import static com.jme3.scene.Spatial.CullHint.Always;
import static com.jme3.scene.Spatial.CullHint.Inherit;
import static house.x1337.app.smb3.GameConstants.PIXELS_TO_GAME_UNITS;
import static house.x1337.app.smb3.GameConstants.Z_OFFSET_CARRIED_DETAIL_BEHIND_ITS_OBJECT;
import static house.x1337.app.smb3.enumeration.enemy.ShellBearingEnemyState.KICKED;
import static house.x1337.app.smb3.enumeration.enemy.ShellBearingEnemyState.KILLED;

/** A Koopa Troopa drawn as every shell-bearing enemy is, plus the feet that flicker out of its shell as it wakes. */
public interface KoopaTroopaFamilyEnemy extends ShellBearingEnemy, KoopaTroopaShellCapabilities, SlotSuccessor {
    int[] FEET_FLICKER_MASKS = {2, 3, 4, 8, 16, 16};
    int SHELL_FEET_THRESHOLD_TICKS = 80;
    int SHELL_FOOT_OUTWARD_OFFSET_PIXELS = 3;
    int SHELL_RIGHT_SPRITE_OFFSET_PIXELS = 8;

    Geometry getLeftShellFootGeometry();
    Geometry getRightShellFootGeometry();

    default boolean isWakingFeetShowing() {
        final ShellBearingEnemyState state = getState();
        final int wakeUpTicks = getWakeUpTicks();
        if (!isShellShowing() || state == KILLED || state == KICKED || wakeUpTicks >= SHELL_FEET_THRESHOLD_TICKS) {
            return false;
        }
        return (wakeUpTicks & FEET_FLICKER_MASKS[wakeUpTicks >> 4]) != 0;
    }

    /** The feet are driven per frame by {@link #positionSprite()}, so they are hidden outright here. */
    @Override
    default void showGeometryForState() {
        ShellBearingEnemy.super.showGeometryForState();
        showOrHide(getLeftShellFootGeometry(), false);
        showOrHide(getRightShellFootGeometry(), false);
    }

    @Override
    default void positionShellDetails(final WorldOffset shellOffset) {
        positionWakingFoot(getLeftShellFootGeometry(), shellOffset, true);
        positionWakingFoot(getRightShellFootGeometry(), shellOffset, false);
    }

    /**
     * Hangs one foot three pixels past its side of the shell, inverted with it, and shows it only on the
     * ticks the flicker says. Drawn just behind this shell's own depth, never at a depth shared with
     * other enemies, so the feet go wherever their shell goes in the draw order.
     */
    private void positionWakingFoot(
        final Geometry footGeometry,
        final WorldOffset shellOffset,
        final boolean leftFoot
    ) {
        if (footGeometry == null) {
            return;
        }
        footGeometry.setCullHint(isWakingFeetShowing() ? Inherit : Always);
        final int outwardPixels = leftFoot
            ? -SHELL_FOOT_OUTWARD_OFFSET_PIXELS
            : SHELL_RIGHT_SPRITE_OFFSET_PIXELS + SHELL_FOOT_OUTWARD_OFFSET_PIXELS;
        footGeometry.setLocalScale(1f, isUpsideDown() ? -1f : 1f, 1f);
        WorldOffset
            .of(
                shellOffset.x() + outwardPixels * PIXELS_TO_GAME_UNITS,
                shellOffset.y(),
                carriedDepthOr(depthBehindBody(), Z_OFFSET_CARRIED_DETAIL_BEHIND_ITS_OBJECT)
            )
            .applyTo(footGeometry, getScreenPixelGrid());
    }
}
