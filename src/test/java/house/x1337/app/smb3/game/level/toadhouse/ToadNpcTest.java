package house.x1337.app.smb3.game.level.toadhouse;

import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.player.PlayerPosition;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Toad's head on cell (5, 2), so he stands on the ground of row 4. */
class ToadNpcTest {
    private final Set<Coordinates> ground = new HashSet<>(Set.of(of(5, 4), of(5, 8)));
    private final ToadNpc toad = new ToadNpc(of(5, 2), ground::contains);

    @Test
    @DisplayName("Toad turns to the side the player is on")
    void toadFacesThePlayer() {
        // Prepare
        final PlayerPosition position = new PlayerPosition();
        final LevelScenePlayer player = mock(LevelScenePlayer.class);
        when(player.getPosition()).thenReturn(position);
        position.setX(200);

        // Execute
        toad.tick(player);
        final boolean facingRightOfHim = toad.isFacingRight();
        position.setX(10);
        toad.tick(player);

        // Verify
        assertThat(facingRightOfHim).isTrue();
        assertThat(toad.isFacingRight()).isFalse();
    }

    @Test
    @DisplayName("Toad stays on his ground, and when it goes he falls onto the next ground below")
    void toadFallsWhenTheGroundGoes() {
        // Prepare
        toad.tick(null);
        final double standing = toad.getY();
        ground.remove(of(5, 4));

        // Execute
        for (int frame = 0; frame < 120; frame++) {
            toad.tick(null);
        }

        // Verify
        assertThat(standing).isCloseTo(32, within(1e-9));
        assertThat(toad.getY()).as("Feet on row 8").isCloseTo(8 * 16 - 32, within(1e-9));
        assertThat(toad.getYVelocity()).isZero();
    }
}
