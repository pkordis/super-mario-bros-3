package house.x1337.app.smb3.game.player.level.animator;

import com.jme3.scene.Node;
import com.jme3.texture.Texture;
import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.enumeration.PlayerMode;
import house.x1337.app.smb3.enumeration.PlayerOrientationHorizontal;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.model.game.player.PlayerIdentity;
import house.x1337.app.smb3.model.game.player.PlayerRuntimeState;
import house.x1337.app.smb3.model.game.player.level.asset.FireAnimatorAssets;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import static house.x1337.app.smb3.enumeration.PlayerMode.FIRE;
import static java.lang.Math.clamp;

/**
 * Fire Mario: Super Mario's poses, and the throw pose over them for as long as the throw countdown runs.
 */
@Getter
@Prototype
@RequiredArgsConstructor
public final class FireAnimator extends LargeTaillessAnimator<FireAnimatorAssets> {
    static final int THROW_FRAME_KEY_BASE = 200;
    static final int TICKS_PER_THROW_FRAME_SHIFT = 2;

    private final PlayerMode mode = FIRE;
    private final GameEngine gameEngine;
    private final PlayerIdentity identity;
    private boolean wasThrowPosed;

    @Override
    protected boolean renderSuitPose(
        final Node node,
        final LevelScenePlayer levelScenePlayer,
        final PlayerOrientationHorizontal orientation
    ) {
        final PlayerRuntimeState runtimeState = levelScenePlayer.getRuntimeState();
        if (!runtimeState.isThrowingFireball()) {
            if (wasThrowPosed) {
                wasThrowPosed = false;
                setLastRenderedState(null);
                setLastOrientation(null);
                setLastWalkFrame(-1);
            }
            return false;
        }
        final boolean inAir = runtimeState.isInAir();
        final Texture[] frames = inAir ? getAssets().throwInAir() : getAssets().throwOnGround();
        final int frame = throwFrame(runtimeState.getFireballThrowCountdown(), frames.length);
        final int frameKey = THROW_FRAME_KEY_BASE + frame + (inAir ? frames.length : 0);
        if (!wasThrowPosed || frameChanged(runtimeState.getMovement(), orientation, frameKey)) {
            rebuildWithTexture(node, frames[frame], orientation);
            markRendered(runtimeState.getMovement(), orientation, frameKey);
        }
        wasThrowPosed = true;
        return true;
    }

    /** @return the frame shown at this countdown: the first for the highest counts, the last as it runs out */
    int throwFrame(
        final int countdown,
        final int frames
    ) {
        return clamp(frames - 1 - (countdown >> TICKS_PER_THROW_FRAME_SHIFT), 0, frames - 1);
    }

    @Override
    public void resetState() {
        super.resetState();
        wasThrowPosed = false;
    }
}
