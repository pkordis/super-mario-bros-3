package house.x1337.app.smb3.game.level.hammerbro;

import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import static house.x1337.app.smb3.enumeration.ItemType.SUPER_MUSHROOM;
import static house.x1337.app.smb3.game.level.hammerbro.HammerBroBattle.END_WAIT_TICKS;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

/** When the boxes drop in and when the battle's level completes. */
class HammerBroBattleTest {
    private static final int FLOOR_ROW = 10;

    private final AtomicLong unbeaten = new AtomicLong(1);
    private final List<LevelScenePlayer> completions = new ArrayList<>();
    private FakeTreasureBoxSurroundings surroundings;

    @BeforeEach
    void prepare() {
        surroundings = new FakeTreasureBoxSurroundings();
        surroundings.floorRows.add(FLOOR_ROW);
    }

    @Test
    @DisplayName("No box drops in while a brother is left to beat")
    void noBoxWhileABrotherIsLeft() {
        // Prepare
        final HammerBroBattle battle = battleWith(1);

        // Execute
        tick(battle, 100);

        // Verify
        assertThat(battle.getBoxes()).isEmpty();
        assertThat(completions).isEmpty();
    }

    @Test
    @DisplayName("With no box, the level completes 96 ticks after the last brother is beaten")
    void completesWithoutBoxes() {
        // Prepare
        final HammerBroBattle battle = battleWith(0);
        tick(battle, 10);
        unbeaten.set(0);
        tick(battle, END_WAIT_TICKS);
        final boolean completedTooSoon = !completions.isEmpty();

        // Execute
        tick(battle, 1);

        // Verify
        assertThat(completedTooSoon).isFalse();
        assertThat(completions).isEmpty();
    }

    @Test
    @DisplayName("Every box drops in at once, and the level completes 96 ticks after the last one gives its item")
    void completesAfterTheLastBox() {
        // Prepare
        final HammerBroBattle battle = battleWith(2);
        final LevelScenePlayer player = mock(LevelScenePlayer.class);
        unbeaten.set(0);
        tick(battle, 40);
        final int boxesOut = battle.getBoxes().size();
        surroundings.touchingPlayer = player;
        tick(battle, 1);
        surroundings.touchingPlayer = null;

        // Execute - 48 rising ticks, 111 showing ticks give the items, then the wait
        // Note: N_SPADE_CLEAR plays during rising (8 ticks after open), but wait starts when box grants
        tick(battle, 48 + 111 + END_WAIT_TICKS - 1);
        final boolean completedTooSoon = !completions.isEmpty();
        tick(battle, 1);

        // Verify
        assertThat(boxesOut).isEqualTo(2);
        assertThat(surroundings.granted).containsExactly(SUPER_MUSHROOM, SUPER_MUSHROOM);
        assertThat(completedTooSoon).isFalse();
        assertThat(completions).containsExactly(player);
    }

    private HammerBroBattle battleWith(final int boxes) {
        return new HammerBroBattle(
            unbeaten::get,
            unbeaten::get,
            () -> {
                final List<TreasureBox> dropped = new ArrayList<>();
                for (int box = 0; box < boxes; box++) {
                    dropped.add(new TreasureBox(of(3 + box * 2, FLOOR_ROW - 1), SUPER_MUSHROOM));
                }
                return dropped;
            },
            surroundings,
            completions::add
        );
    }

    private void tick(final HammerBroBattle battle, final int ticks) {
        for (int tick = 0; tick < ticks; tick++) {
            battle.tick();
        }
    }
}
