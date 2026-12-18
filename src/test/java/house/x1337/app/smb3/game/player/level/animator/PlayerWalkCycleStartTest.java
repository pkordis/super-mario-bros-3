package house.x1337.app.smb3.game.player.level.animator;

import com.jme3.asset.DesktopAssetManager;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.model.game.player.PlayerIdentity;
import house.x1337.app.smb3.model.game.player.PlayerOrientation;
import house.x1337.app.smb3.model.game.player.PlayerPosition;
import house.x1337.app.smb3.model.game.player.PlayerRuntimeState;
import house.x1337.app.smb3.model.game.player.level.asset.NormalAnimatorAssets;
import house.x1337.app.smb3.model.game.player.level.asset.ShrunkAnimatorAssets;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static house.x1337.app.smb3.enumeration.PlayerMovement.STILL;
import static house.x1337.app.smb3.enumeration.PlayerMovement.WALKING;
import static house.x1337.app.smb3.enumeration.PlayerOrientationHorizontal.RIGHT;
import static house.x1337.app.smb3.enumeration.PlayerOrientationVertical.SUSTAINED;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * A walk that starts from standing shows the standing picture on its first frame, unless its cycle was started over:
 * then the first frame shows the walk's first picture. Real animators with their real sprites, read back from the
 * player's node.
 */
class PlayerWalkCycleStartTest {
    private final PlayerRuntimeState runtimeState = new PlayerRuntimeState();
    private final PlayerPosition position = new PlayerPosition();

    private GameEngine gameEngine;
    private PlayerIdentity identity;
    private LevelScenePlayer player;

    @BeforeEach
    void prepare() {
        gameEngine = mock(GameEngine.class);
        when(gameEngine.getAssetManager()).thenReturn(new DesktopAssetManager(true));
        identity = mock(PlayerIdentity.class);
        when(identity.getAnimationFramesPath()).thenReturn("mario");
        player = mock(LevelScenePlayer.class);
        when(player.getNode()).thenReturn(new Node("player"));
        when(player.getOrientation()).thenReturn(new PlayerOrientation(RIGHT, SUSTAINED));
        when(player.getRuntimeState()).thenReturn(runtimeState);
        when(player.getPosition()).thenReturn(position);
    }

    @Test
    @DisplayName("Super Mario's first walking frame is walking_1 once the cycle is started over, still otherwise")
    void superMarioShowsTheFirstWalkingPicture() {
        // Prepare
        final NormalAnimator animator = new NormalAnimator(gameEngine, identity);
        NormalAnimatorAssets.loadFor(animator);
        final String fromStanding = firstWalkingFrame(animator, false);

        // Execute
        final String startedOver = firstWalkingFrame(animator, true);

        // Verify
        assertThat(fromStanding).as("From standing").endsWith("normal/still.png");
        assertThat(startedOver).endsWith("normal/walking_1.png");
    }

    @Test
    @DisplayName("Small Mario's first walking picture is his standing one, so he shows it either way")
    void smallMarioShowsHisStandingPicture() {
        // Prepare
        final ShrunkAnimator animator = new ShrunkAnimator(gameEngine, identity);
        ShrunkAnimatorAssets.loadFor(animator);

        // Execute
        final String startedOver = firstWalkingFrame(animator, true);

        // Verify
        assertThat(startedOver).endsWith("shrunk/still.png");
    }

    private String firstWalkingFrame(final BaseLevelScenePlayerAnimator<?> animator, final boolean startedOver) {
        runtimeState.setTo(STILL);
        position.setDX(0);
        animator.update(player);
        if (startedOver) {
            animator.startWalkCycle();
        }
        runtimeState.setTo(WALKING);
        position.setDX(0.0546875);
        animator.update(player);
        final Geometry geometry = (Geometry) player.getNode().getChild(0);
        return geometry.getMaterial().getTextureParam("ColorMap").getTextureValue().getKey().getName();
    }
}
