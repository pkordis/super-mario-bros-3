package house.x1337.app.smb3.game.level.hammerbro;

import house.x1337.app.smb3.enumeration.ItemType;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static house.x1337.app.smb3.enumeration.ItemType.SUPER_LEAF;
import static house.x1337.app.smb3.enumeration.SoundEffect.N_SPADE_CLEAR;
import static house.x1337.app.smb3.enumeration.SoundEffect.POWER_UP_BLOCK;
import static house.x1337.app.smb3.enumeration.SoundEffect.TANOOKI;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.Mockito.mock;

/** A treasure box from its puff to the item going into the inventory. */
class TreasureBoxTest {
    private static final double TOLERANCE = 1e-9;
    private static final int FLOOR_ROW = 10;
    private static final double RESTING_Y = (FLOOR_ROW - 1) * 16.0;

    private FakeTreasureBoxSurroundings surroundings;

    @BeforeEach
    void prepare() {
        surroundings = new FakeTreasureBoxSurroundings();
        surroundings.floorRows.add(FLOOR_ROW);
    }

    @Test
    @DisplayName("It is unseen for 30 ticks, puffs with the poof sound on the 7th, and shows on the 31st")
    void appearsWithAPuff() {
        // Prepare
        final TreasureBox box = new TreasureBox(of(5, 5), SUPER_LEAF);

        // Execute & Verify
        for (int tick = 1; tick <= 30; tick++) {
            box.tick(surroundings);
            assertThat(box.isVisible()).as("Unseen on tick %d", tick).isFalse();
            assertThat(surroundings.puffs).as("Puffs by tick %d", tick).hasSize(tick >= 7 ? 1 : 0);
        }
        box.tick(surroundings);
        assertThat(box.isVisible()).isTrue();
        assertThat(surroundings.sounds).containsExactly(TANOOKI);
    }

    @Test
    @DisplayName("It falls, bounces off its first landing and comes to rest on the floor")
    void fallsAndBounces() {
        // Prepare
        final TreasureBox box = new TreasureBox(of(5, 5), SUPER_LEAF);
        boolean bounced = false;

        // Execute
        for (int tick = 0; tick < 200; tick++) {
            box.tick(surroundings);
            bounced |= box.getYVelocity() < 0;
        }

        // Verify
        assertThat(bounced).isTrue();
        assertThat(box.getPosition().y()).isCloseTo(RESTING_Y, within(TOLERANCE));
        assertThat(box.getYVelocity()).isZero();
    }

    @Test
    @DisplayName("Touched, it rises 73.5 px in 48 ticks, flashes, and gives its item 111 ticks on")
    void opensRisesFlashesAndGrants() {
        // Prepare
        final TreasureBox box = restingBox(SUPER_LEAF);
        final LevelScenePlayer player = mock(LevelScenePlayer.class);
        surroundings.touchingPlayer = player;
        surroundings.sounds.clear();

        // Execute
        box.tick(surroundings);
        surroundings.touchingPlayer = null;
        final double openedY = box.getPosition().y();
        for (int tick = 0; tick < 48; tick++) {
            box.tick(surroundings);
        }
        final double apexY = box.getPosition().y();
        int darkTicks = 0;
        for (int tick = 1; tick < 111; tick++) {
            box.tick(surroundings);
            darkTicks += box.isVisible() ? 0 : 1;
        }
        final boolean grantedBeforeTheLastTick = !surroundings.granted.isEmpty();
        box.tick(surroundings);

        // Verify
        assertThat(surroundings.sounds).containsExactly(POWER_UP_BLOCK, N_SPADE_CLEAR);
        assertThat(surroundings.clockStops)
            .as("Clock stopping is handled by HammerBroBattle, not individual boxes")
            .isZero();
        assertThat(surroundings.puffs).as("The appearing puff and the opening one").hasSize(2);
        assertThat(box.findCollector()).contains(player);
        assertThat(openedY - apexY).isCloseTo(73.5, within(TOLERANCE));
        assertThat(darkTicks).as("Dark 4 ticks of every 16").isBetween(24, 28);
        assertThat(grantedBeforeTheLastTick).isFalse();
        assertThat(surroundings.granted).containsExactly(SUPER_LEAF);
        assertThat(box.isGranted()).isTrue();
        assertThat(box.isVisible()).isFalse();
    }

    @Test
    @DisplayName("A box with no reward opens and gives nothing")
    void noRewardGivesNothing() {
        // Prepare
        final TreasureBox box = restingBox(null);
        surroundings.touchingPlayer = mock(LevelScenePlayer.class);

        // Execute
        for (int tick = 0; tick < 200; tick++) {
            box.tick(surroundings);
        }

        // Verify
        assertThat(box.isGranted()).isTrue();
        assertThat(surroundings.granted).isEmpty();
    }

    private TreasureBox restingBox(final ItemType reward) {
        final TreasureBox box = new TreasureBox(of(5, FLOOR_ROW - 1), reward);
        for (int tick = 0; tick < 40; tick++) {
            box.tick(surroundings);
        }
        return box;
    }
}
