package house.x1337.app.smb3.input;

import house.x1337.app.smb3.game.engine.GameEngine;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static house.x1337.app.smb3.input.PlayerInputHandler.HANDLER_JUMP;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

/** While held the player reads no key, and a press made meanwhile is gone once the hold ends. */
class PlayerInputHandlerHoldTest {
    private final PlayerInputHandler handler = new PlayerInputHandler(mock(GameEngine.class));

    @Test
    @DisplayName("A held handler reads every key as released and gives no press")
    void aHeldHandlerReadsNothing() {
        // Prepare
        handler.holdPlayerInput(true);

        // Execute
        handler.onAction(HANDLER_JUMP, true, 0f);

        // Verify
        assertThat(handler.isActive(HANDLER_JUMP)).isFalse();
        assertThat(handler.consumePress(HANDLER_JUMP)).isFalse();
    }

    @Test
    @DisplayName("A press made during the hold is used up; the key held on reads as held afterwards")
    void aPressDuringTheHoldIsUsedUp() {
        // Prepare
        handler.holdPlayerInput(true);
        handler.onAction(HANDLER_JUMP, true, 0f);
        handler.consumePress(HANDLER_JUMP);

        // Execute
        handler.holdPlayerInput(false);

        // Verify
        assertThat(handler.consumePress(HANDLER_JUMP)).isFalse();
        assertThat(handler.isActive(HANDLER_JUMP)).isTrue();
    }

    @Test
    @DisplayName("A fresh press after the hold works")
    void aPressAfterTheHoldWorks() {
        // Prepare
        handler.holdPlayerInput(true);
        handler.holdPlayerInput(false);

        // Execute
        handler.onAction(HANDLER_JUMP, true, 0f);

        // Verify
        assertThat(handler.consumePress(HANDLER_JUMP)).isTrue();
    }
}
