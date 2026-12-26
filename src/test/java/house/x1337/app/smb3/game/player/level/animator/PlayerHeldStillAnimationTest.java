package house.x1337.app.smb3.game.player.level.animator;

import com.jme3.asset.DesktopAssetManager;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.texture.Texture;
import house.x1337.app.smb3.enumeration.PlayerMode;
import house.x1337.app.smb3.enumeration.PlayerMovement;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.model.game.player.PlayerIdentity;
import house.x1337.app.smb3.model.game.player.PlayerOrientation;
import house.x1337.app.smb3.model.game.player.PlayerPosition;
import house.x1337.app.smb3.model.game.player.PlayerRuntimeState;
import house.x1337.app.smb3.model.game.player.level.asset.NormalAnimatorAssets;
import house.x1337.app.smb3.model.game.player.level.asset.RaccoonAnimatorAssets;
import house.x1337.app.smb3.model.game.player.level.asset.ShrunkAnimatorAssets;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static house.x1337.app.smb3.enumeration.PlayerMode.NORMAL;
import static house.x1337.app.smb3.enumeration.PlayerMode.RACCOON;
import static house.x1337.app.smb3.enumeration.PlayerMode.SHRUNK;
import static house.x1337.app.smb3.enumeration.PlayerMovement.FALLING;
import static house.x1337.app.smb3.enumeration.PlayerMovement.WALKING;
import static house.x1337.app.smb3.enumeration.PlayerOrientationHorizontal.RIGHT;
import static house.x1337.app.smb3.enumeration.PlayerOrientationVertical.SUSTAINED;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.TestInstance.Lifecycle.PER_CLASS;
import static org.junit.jupiter.params.provider.Arguments.arguments;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * A player held still after taking a boss's prize is drawn with its standing picture, walking or in the air alike.
 * Real animators with their real sprites are run against a stand-in player, and the texture they draw is read back
 * from the player's node.
 */
@TestInstance(PER_CLASS)
class PlayerHeldStillAnimationTest {
    private GameEngine gameEngine;
    private PlayerIdentity identity;

    @BeforeEach
    void prepare() {
        gameEngine = mock(GameEngine.class);
        when(gameEngine.getAssetManager()).thenReturn(new DesktopAssetManager(true));
        identity = mock(PlayerIdentity.class);
        when(identity.getAnimationFramesPath()).thenReturn("mario");
    }

    Stream<Arguments> suitsAndMovements() {
        return Stream.of(SHRUNK, NORMAL, RACCOON)
            .flatMap(mode -> Stream.of(arguments(mode, WALKING), arguments(mode, FALLING)));
    }

    @ParameterizedTest
    @MethodSource("suitsAndMovements")
    @DisplayName("A player held still is drawn standing, whatever the suit and the movement")
    void aPlayerHeldStillIsDrawnStanding(final PlayerMode mode, final PlayerMovement movement) {
        // Prepare
        final LevelScenePlayer player = playerHeldStill(movement);
        final BaseLevelScenePlayerAnimator<?> animator = animatorFor(mode);

        // Execute
        animator.update(player);

        // Verify
        final Geometry geometry = (Geometry) player.getNode().getChild(0);
        final Texture shown = geometry.getMaterial().getTextureParam("ColorMap").getTextureValue();
        assertThat(shown).as("The standing picture").isSameAs(stillTextureOf(animator));
    }

    // -------------------------------------------------------------------------
    // Fixtures
    // -------------------------------------------------------------------------

    private BaseLevelScenePlayerAnimator<?> animatorFor(final PlayerMode mode) {
        return switch (mode) {
            case SHRUNK -> shrunkAnimator();
            case NORMAL -> normalAnimator();
            case RACCOON -> raccoonAnimator();
            default -> throw new IllegalArgumentException("No animator for " + mode);
        };
    }

    private Texture stillTextureOf(final BaseLevelScenePlayerAnimator<?> animator) {
        return switch (animator) {
            case final ShrunkAnimator shrunk -> shrunk.getAssets().still();
            case final NormalAnimator normal -> normal.getAssets().still();
            case final RaccoonAnimator raccoon -> raccoon.getAssets().still();
            default -> throw new IllegalArgumentException("No still picture for " + animator);
        };
    }
    private ShrunkAnimator shrunkAnimator() {
        final ShrunkAnimator animator = new ShrunkAnimator(gameEngine, identity);
        ShrunkAnimatorAssets.loadFor(animator);
        return animator;
    }

    private NormalAnimator normalAnimator() {
        final NormalAnimator animator = new NormalAnimator(gameEngine, identity);
        NormalAnimatorAssets.loadFor(animator);
        return animator;
    }

    private RaccoonAnimator raccoonAnimator() {
        final RaccoonAnimator animator = new RaccoonAnimator(gameEngine, identity);
        RaccoonAnimatorAssets.loadFor(animator);
        return animator;
    }

    private LevelScenePlayer playerHeldStill(final PlayerMovement movement) {
        final PlayerRuntimeState runtimeState = new PlayerRuntimeState();
        runtimeState.setTo(movement);
        runtimeState.setHeldStill(true);
        final PlayerPosition position = new PlayerPosition();
        position.setDX(1.5);

        final LevelScenePlayer player = mock(LevelScenePlayer.class);
        when(player.getNode()).thenReturn(new Node("player"));
        when(player.getOrientation()).thenReturn(new PlayerOrientation(RIGHT, SUSTAINED));
        when(player.getRuntimeState()).thenReturn(runtimeState);
        when(player.getPosition()).thenReturn(position);
        return player;
    }
}
