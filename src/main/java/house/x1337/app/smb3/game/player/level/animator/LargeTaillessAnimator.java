package house.x1337.app.smb3.game.player.level.animator;

import com.jme3.scene.Node;
import com.jme3.texture.Texture;
import house.x1337.app.smb3.enumeration.PlayerMovement;
import house.x1337.app.smb3.enumeration.PlayerOrientationHorizontal;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.model.game.player.PlayerRuntimeState;
import house.x1337.app.smb3.model.game.player.level.asset.LargeTaillessAnimatorAssets;

import static house.x1337.app.smb3.enumeration.PlayerMovement.DUCKING;
import static house.x1337.app.smb3.enumeration.PlayerMovement.FALLING;
import static house.x1337.app.smb3.enumeration.PlayerMovement.JUMPING;
import static house.x1337.app.smb3.enumeration.PlayerMovement.POWER_RUNNING;
import static house.x1337.app.smb3.enumeration.PlayerMovement.RUNNING;
import static house.x1337.app.smb3.enumeration.PlayerMovement.SKIDDING;
import static house.x1337.app.smb3.enumeration.PlayerMovement.SLIDING;
import static house.x1337.app.smb3.enumeration.PlayerMovement.STILL;
import static house.x1337.app.smb3.enumeration.PlayerMovement.WALKING;

/**
 * Draws a large suit without a tail (Super and Fire Mario): the raccoon's grounded states and walk timing, and small
 * Mario's single jump frame, swapped for the fast one while the full-P launch lasts. A suit with a pose of its own
 * draws it from {@link #renderSuitPose}, which comes after the pipe, kick, carry and somersault poses.
 */
public abstract class LargeTaillessAnimator<A extends LargeTaillessAnimatorAssets>
    extends BaseLevelScenePlayerAnimator<A> {
    @Override
    public void update(final LevelScenePlayer levelScenePlayer) {
        final Node node = levelScenePlayer.getNode();
        final A assets = getAssets();
        final PlayerOrientationHorizontal orientation = levelScenePlayer.getOrientation().getHorizontal();
        final PlayerRuntimeState runtimeState = levelScenePlayer.getRuntimeState();
        final PlayerMovement movement = runtimeState.getMovement();

        if (renderHeldStill(node, levelScenePlayer, orientation, assets.still())
            || renderPipePose(node, levelScenePlayer, orientation)
            || renderKickPose(node, levelScenePlayer, orientation)
            || renderCarryPose(node, levelScenePlayer, orientation)
            || renderSomersault(node, levelScenePlayer, assets.somersault())
            || renderSuitPose(node, levelScenePlayer, orientation)
            || renderSwimPose(node, levelScenePlayer, orientation)) {
            return;
        }

        if (movement == SLIDING) {
            renderSlide(node, orientation, assets.slide());
            return;
        }

        if (runtimeState.isDucking()) {
            renderFixedPose(node, DUCKING, orientation, assets.duck());
            return;
        }

        if (movement == STILL) {
            renderStill(node, orientation, assets.still());
            return;
        }

        if (movement == SKIDDING) {
            renderFixedPose(node, SKIDDING, orientation, assets.skid());
            return;
        }

        if (movement == JUMPING || movement == FALLING) {
            final boolean boosted = runtimeState.getPlayerFlyTime() > 0;
            final int airFrame = boosted ? 1 : 0;
            if (frameChanged(movement, orientation, airFrame)) {
                rebuildWithTexture(node, boosted ? assets.fastJump() : assets.jump(), orientation);
                markRendered(movement, orientation, airFrame);
            }
            return;
        }

        if (movement == POWER_RUNNING || movement == RUNNING || movement == WALKING) {
            renderWalkRun(node, levelScenePlayer, movement, orientation);
            return;
        }

        // Unhandled state: reset so the next handled state forces a rebuild
        setLastRenderedState(null);
        setLastOrientation(null);
        setLastWalkFrame(-1);
    }

    /**
     * Draws a pose only this suit has, over the movement frames.
     *
     * @return {@code true} if the pose owns the drawing this tick
     */
    protected boolean renderSuitPose(
        final Node node,
        final LevelScenePlayer levelScenePlayer,
        final PlayerOrientationHorizontal orientation
    ) {
        return false;
    }

    private void renderFixedPose(
        final Node node,
        final PlayerMovement state,
        final PlayerOrientationHorizontal orientation,
        final Texture texture
    ) {
        setWalkAnimTicks(0);
        setWalkFrameIndex(0);
        if (frameChanged(state, orientation, -1)) {
            rebuildWithTexture(node, texture, orientation);
            markRendered(state, orientation, -1);
        }
    }
}
