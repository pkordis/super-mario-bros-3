package house.x1337.app.smb3.game.object.level.enemy.rotodisc.motion;

import house.x1337.app.smb3.game.object.level.enemy.FortressEnemyTestWorld;
import house.x1337.app.smb3.game.object.level.enemy.rotodisc.RotoDisc;
import house.x1337.app.smb3.model.game.collision.AxisAlignedBoundingBox;
import house.x1337.app.smb3.model.service.LevelObjectData;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;

class RotoDiscMotionManagerTest {
    private static final int PIVOT_COLUMN = 10;
    private static final int PIVOT_ROW = 8;
    private static final int SCREEN_WIDTH = 256;
    private static final int TICKS_PER_TURN = 160;

    private final FortressEnemyTestWorld world = new FortressEnemyTestWorld();
    private final RotoDiscMotionManager manager = new RotoDiscMotionManager();

    @AfterEach
    void tearDown() {
        world.close();
    }

    @Test
    @DisplayName("A disc spawned by the look-ahead left of the screen stays for its whole turn")
    void aDiscSpawnedLeftOfTheScreenStays() {
        // Prepare
        final AxisAlignedBoundingBox screen = screenFrom(200);
        final RotoDisc disc = disc();

        // Execute & Verify
        assertThat(manager.isPastTheDeletionEdge(disc, screen)).as("Deleted as it spawns").isFalse();
        for (int tick = 0; tick < TICKS_PER_TURN; tick++) {
            disc.motionUpdate();
            assertThat(manager.isPastTheDeletionEdge(disc, screen)).as("Deleted at tick %d", tick).isFalse();
        }
    }

    @Test
    @DisplayName("A disc spawned by the look-ahead right of the screen stays for its whole turn")
    void aDiscSpawnedRightOfTheScreenStays() {
        // Prepare
        final AxisAlignedBoundingBox screen = screenFrom(144 - SCREEN_WIDTH);
        final RotoDisc disc = disc();

        // Execute & Verify
        for (int tick = 0; tick < TICKS_PER_TURN; tick++) {
            disc.motionUpdate();
            assertThat(manager.isPastTheDeletionEdge(disc, screen)).as("Deleted at tick %d", tick).isFalse();
        }
    }

    @Test
    @DisplayName("A disc is deleted once it is 128 px past either edge of the screen")
    void aDiscIsDeletedOnce128PixelsPastAnEdge() {
        // Prepare
        final RotoDisc disc = disc();
        final double x = disc.getPosition().x();

        // Execute & Verify
        assertThat(manager.isPastTheDeletionEdge(disc, screenFrom(x + 127))).isFalse();
        assertThat(manager.isPastTheDeletionEdge(disc, screenFrom(x + 128))).isTrue();
        assertThat(manager.isPastTheDeletionEdge(disc, screenFrom(x - 128 - SCREEN_WIDTH))).isFalse();
        assertThat(manager.isPastTheDeletionEdge(disc, screenFrom(x - 129 - SCREEN_WIDTH))).isTrue();
    }

    private AxisAlignedBoundingBox screenFrom(final double left) {
        return new AxisAlignedBoundingBox(left, -1000, left + SCREEN_WIDTH, 1000);
    }

    private RotoDisc disc() {
        final RotoDisc disc = new RotoDisc(world.getGameEngine(), of(PIVOT_COLUMN, PIVOT_ROW));
        disc.init();
        disc.configure(new LevelObjectData(Map.of()));
        disc.spawnIntoScene();
        return disc;
    }
}
