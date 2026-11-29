package house.x1337.app.smb3.game.player.level;

import house.x1337.app.smb3.game.sound.SoundPlayer;
import house.x1337.app.smb3.input.PlayerInputHandler;
import house.x1337.app.smb3.model.game.player.PlayerOrientation;
import house.x1337.app.smb3.model.game.player.PlayerPosition;
import house.x1337.app.smb3.model.game.player.PlayerRuntimeState;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static house.x1337.app.smb3.enumeration.PlayerMovement.JUMPING;
import static house.x1337.app.smb3.enumeration.PlayerOrientationHorizontal.RIGHT;
import static house.x1337.app.smb3.enumeration.PlayerOrientationVertical.UP;
import static house.x1337.app.smb3.input.PlayerInputHandler.HANDLER_JUMP;
import static house.x1337.app.smb3.input.PlayerInputHandler.HANDLER_RUN;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.Mockito.doCallRealMethod;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Mini-goombas clinging to the player cap their walking speed, cut their jumps short and read their jumps and tail
 * attacks as shakes. See kb/mini-goomba.md, "The player".
 */
class ClingingMiniGoombaMovementTest {
    private static final double TOLERANCE = 1e-9;

    private final PlayerPosition position = new PlayerPosition();
    private final PlayerRuntimeState runtimeState = new PlayerRuntimeState();
    private final LevelScenePlayerMoveCapable player = mock(LevelScenePlayerMoveCapable.class);

    @ParameterizedTest
    @CsvSource({"1,22", "2,21", "3,20", "4,19", "9,14", "10,13", "12,13"})
    @DisplayName("The top speed on the ground drops by a sixteenth of a pixel a frame for each one clinging")
    void clingingCapsTheTopSpeed(final int clinging, final int sixteenths) {
        // Prepare
        doCallRealMethod().when(player).clingingTopSpeed(clinging);

        // Execute
        final double topSpeed = player.clingingTopSpeed(clinging);

        // Verify
        assertThat(topSpeed).isCloseTo(sixteenths / 16.0, within(TOLERANCE));
    }

    @ParameterizedTest
    @CsvSource({
        "1,-3.0,true",
        "1,-3.0625,false",
        "2,-3.125,true",
        "2,-3.1875,false",
        "3,-3.125,true",
        "4,-3.25,true",
        "4,-3.3125,false",
        "6,-3.375,true",
        "6,-3.4375,false",
        "9,-3.375,true"
    })
    @DisplayName("A rise that has slowed to a crawl is cut short and the player sent back down at 2 px a frame")
    void clingingCutsTheRiseShort(
        final int clinging,
        final double upwardSpeed,
        final boolean cut
    ) {
        // Prepare
        givenPlayerRisingAt(upwardSpeed, clinging);

        // Execute
        player.cutJumpShortWhileClinging();

        // Verify
        assertThat(position.getDY()).isCloseTo(cut ? 2.0 : upwardSpeed, within(TOLERANCE));
    }

    @Test
    @DisplayName("With nothing clinging a rise is left alone")
    void nothingClingingNothingCut() {
        // Prepare
        givenPlayerRisingAt(-1.0, 0);

        // Execute
        player.cutJumpShortWhileClinging();

        // Verify
        assertThat(position.getDY()).isCloseTo(-1.0, within(TOLERANCE));
    }

    @Test
    @DisplayName("A fall is left alone")
    void aFallIsLeftAlone() {
        // Prepare
        givenPlayerRisingAt(1.5, 3);

        // Execute
        player.cutJumpShortWhileClinging();

        // Verify
        assertThat(position.getDY()).isCloseTo(1.5, within(TOLERANCE));
    }

    @Test
    @DisplayName("A jump press counts as a shake")
    void aJumpPressIsAShake() {
        // Prepare
        givenPlayerRisingAt(-2.0, 0);
        final PlayerInputHandler inputHandler = mock(PlayerInputHandler.class);
        when(inputHandler.consumePress(HANDLER_JUMP)).thenReturn(true);
        when(player.getOrientation()).thenReturn(new PlayerOrientation(RIGHT, UP));
        doCallRealMethod().when(player).handleVerticalMovement(inputHandler);

        // Execute
        player.handleVerticalMovement(inputHandler);

        // Verify
        assertThat(runtimeState.getShakeInputs()).isEqualTo(1);
    }

    @Test
    @DisplayName("A tail attack counts as a shake")
    void aTailAttackIsAShake() {
        // Prepare
        final LevelScenePlayerActionCapable attacker = mock(LevelScenePlayerActionCapable.class);
        final PlayerInputHandler inputHandler = mock(PlayerInputHandler.class);
        when(inputHandler.consumePress(HANDLER_RUN)).thenReturn(true);
        when(attacker.getRuntimeState()).thenReturn(runtimeState);
        when(attacker.getSoundPlayer()).thenReturn(mock(SoundPlayer.class));
        doCallRealMethod().when(attacker).handleTailAttack(inputHandler);

        // Execute
        attacker.handleTailAttack(inputHandler);

        // Verify
        assertThat(runtimeState.getShakeInputs()).isEqualTo(1);
    }
    private void givenPlayerRisingAt(
        final double upwardSpeed,
        final int clinging
    ) {
        position.setDY(upwardSpeed);
        runtimeState.setTo(JUMPING);
        runtimeState.setMiniGoombasClinging(clinging);
        when(player.getPosition()).thenReturn(position);
        when(player.getRuntimeState()).thenReturn(runtimeState);
        doCallRealMethod().when(player).cutJumpShortWhileClinging();
    }
}
