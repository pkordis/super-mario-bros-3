package house.x1337.app.smb3.game.object.level.enemy.rotodisc;

import house.x1337.app.smb3.game.object.level.enemy.FortressEnemyTestWorld;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.model.service.LevelObjectData;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static house.x1337.app.smb3.enumeration.enemy.RotoDiscDirection.CLOCK_WISE;
import static house.x1337.app.smb3.enumeration.enemy.RotoDiscDirection.COUNTER_CLOCK_WISE;
import static house.x1337.app.smb3.enumeration.enemy.RotoDiscDirection.DIRECTION_ATTRIBUTE;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

class RotoDiscTest {
    private static final int PIVOT_COLUMN = 10;
    private static final int PIVOT_ROW = 8;
    private static final double PIVOT_X = PIVOT_COLUMN * 16.0;
    private static final double PIVOT_Y = PIVOT_ROW * 16.0;

    private final FortressEnemyTestWorld world = new FortressEnemyTestWorld();

    @AfterEach
    void tearDown() {
        world.close();
    }

    @Test
    @DisplayName("It starts due west of the tile it is placed on, clockwise unless its data says otherwise")
    void itStartsWestOfThePivot() {
        // Execute
        final RotoDisc byDefault = disc(Map.of());
        final RotoDisc counterClockWise = disc(Map.of(DIRECTION_ATTRIBUTE, COUNTER_CLOCK_WISE.name()));

        // Verify
        assertThat(byDefault.getDirection()).isEqualTo(CLOCK_WISE);
        assertThat(byDefault.getPosition().x()).isEqualTo(PIVOT_X - 48);
        assertThat(byDefault.getPosition().y()).isEqualTo(PIVOT_Y + 3);
        assertThat(counterClockWise.getDirection()).isEqualTo(COUNTER_CLOCK_WISE);
        assertThat(counterClockWise.getPosition().y()).isEqualTo(PIVOT_Y - 2);
    }

    @Test
    @DisplayName("It circles the pivot through walls, back where it started after 160 ticks")
    void itCirclesThroughWalls() {
        // Prepare
        for (int column = PIVOT_COLUMN - 4; column <= PIVOT_COLUMN + 4; column++) {
            world.wallAt(column, PIVOT_ROW - 3);
        }
        final RotoDisc disc = disc(Map.of(DIRECTION_ATTRIBUTE, CLOCK_WISE.name()));
        final double startX = disc.getPosition().x();
        final double startY = disc.getPosition().y();

        // Execute
        final List<Double> ys = new ArrayList<>();
        for (int tick = 0; tick < 160; tick++) {
            world.getLevelFrameCounter().tick();
            disc.motionUpdate();
            ys.add(disc.getPosition().y());
        }

        // Verify
        assertThat(ys).contains(PIVOT_Y - 50, PIVOT_Y + 50);
        assertThat(disc.getPosition().x()).isEqualTo(startX);
        assertThat(disc.getPosition().y()).isEqualTo(startY);
    }

    @Test
    @DisplayName("It hurts on every touch, a stomp included, and nothing harms it")
    void itHurtsAndCannotBeHarmed() {
        // Prepare
        final RotoDisc disc = disc(Map.of());
        final LevelScenePlayer player = world.playerAt(0, 0);

        // Execute
        disc.onCollisionFromAbove(player);
        disc.onPlayerOverlap(player);
        disc.onStruckByKickedObject(16);
        disc.onTailAttack(player);

        // Verify
        verify(player, times(2)).getHurtBy(disc);
        assertThat(disc.canBeStomped()).isFalse();
        assertThat(disc.isWeaponImmune()).as("Fireballs pass through").isTrue();
        assertThat(disc.isKilledByRammedObject()).as("A star-invincible player does not kill it").isFalse();
        assertThat(disc.isDefeated()).isFalse();
    }

    @Test
    @DisplayName("Its two pictures alternate every tick, and its colour changes every four ticks")
    void itFlashes() {
        // Prepare
        final RotoDisc disc = disc(Map.of());
        final List<Integer> frames = new ArrayList<>();
        final List<Integer> colours = new ArrayList<>();

        // Execute
        for (int tick = 0; tick < 24; tick++) {
            world.getLevelFrameCounter().tick();
            frames.add(disc.frameIndex());
            colours.add(disc.colourIndex());
        }

        // Verify
        assertThat(frames.subList(0, 4)).containsExactly(1, 0, 1, 0);
        assertThat(colours).containsExactly(
            1, 1, 1, 1, 1, 1, 1, 2, 2, 2, 2, 3, 3, 3, 3, 0, 0, 0, 0, 1, 1, 1, 1, 2
        );
    }

    private RotoDisc disc(final Map<String, Object> data) {
        final RotoDisc disc = new RotoDisc(world.getGameEngine(), of(PIVOT_COLUMN, PIVOT_ROW));
        disc.init();
        disc.configure(new LevelObjectData(data));
        disc.spawnIntoScene();
        return disc;
    }
}
