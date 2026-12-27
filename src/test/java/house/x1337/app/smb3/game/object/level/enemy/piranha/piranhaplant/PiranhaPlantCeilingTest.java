package house.x1337.app.smb3.game.object.level.enemy.piranha.piranhaplant;

import com.jme3.scene.Geometry;
import house.x1337.app.smb3.enumeration.enemy.PiranhaPlantState;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.jme3.scene.Spatial.CullHint.Always;
import static com.jme3.scene.Spatial.CullHint.Inherit;
import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.enumeration.enemy.PiranhaPlantMode.GREEN;
import static house.x1337.app.smb3.enumeration.enemy.PiranhaPlantMode.RED;
import static house.x1337.app.smb3.enumeration.enemy.PiranhaPlantState.EMERGING;
import static house.x1337.app.smb3.enumeration.enemy.PiranhaPlantState.HIDDEN;
import static house.x1337.app.smb3.enumeration.enemy.PiranhaPlantState.OUT;
import static house.x1337.app.smb3.enumeration.enemy.PiranhaPlantState.RETRACTING;
import static house.x1337.app.smb3.game.object.level.enemy.piranha.piranhaplant.PiranhaPlantTestWorld.CEILING_PIPE_ROW;
import static house.x1337.app.smb3.game.object.level.enemy.piranha.piranhaplant.PiranhaPlantTestWorld.ORIGIN_Y;
import static house.x1337.app.smb3.game.object.level.enemy.piranha.piranhaplant.PiranhaPlantTestWorld.PLANT_X;
import static house.x1337.app.smb3.game.object.level.enemy.piranha.piranhaplant.PiranhaPlantTestWorld.ROWS;
import static house.x1337.app.smb3.game.object.level.enemy.piranha.piranhaplant.PiranhaPlantTestWorld.STARTER_ROW;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

/**
 * A plant whose stamp sits right under a ceiling pipe's termination tile hangs from that pipe. It spawns fully out,
 * its top 8 px (green) or 16 px (red) below the termination tile's top, and runs the same cycle grown downwards:
 * out, up into the pipe, hidden, back down. The player's nearness never keeps it in, and it is drawn upside down,
 * its head under its stem.
 */
class PiranhaPlantCeilingTest {
    private static final double TOLERANCE = 1e-9;
    private static final float WORLD_TOLERANCE = 1e-5f;
    private static final double PIPE_TOP = CEILING_PIPE_ROW * (double) TILE_SPRITE_SIZE;
    private static final double GREEN_OUT_Y = PIPE_TOP + 8;

    /**
     * {tick, state after the tick, pixels above the fully-out position after the tick} for a green plant with no
     * player near. The first retract starts fully out; the way back down stops 1 px short of it.
     */
    private static final Object[][] GREEN_CYCLE = {
        {1, RETRACTING, 0},
        {2, RETRACTING, 1},
        {26, RETRACTING, 25},
        {27, HIDDEN, 25},
        {74, HIDDEN, 25},
        {75, EMERGING, 25},
        {76, EMERGING, 24},
        {99, EMERGING, 1},
        {100, OUT, 1},
        {147, OUT, 1},
        {148, RETRACTING, 1},
        {173, HIDDEN, 25}
    };

    private PiranhaPlantTestWorld world;

    @BeforeEach
    void prepare() {
        world = new PiranhaPlantTestWorld();
        world.ceilingPipeAbove();
    }

    @AfterEach
    void tearDown() {
        world.close();
    }

    // -------------------------------------------------------------------------
    // Placement
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("Under a ceiling pipe a green plant spawns hanging fully out, 8 px below the pipe's last tile top")
    void aGreenPlantSpawnsHangingOut() {
        // Prepare & Execute
        final PiranhaPlant plant = world.spawnedPlant(GREEN);

        // Verify
        assertThat(plant.isHangingFromCeiling()).isTrue();
        assertThat(plant.getState()).isEqualTo(OUT);
        assertThat(plant.getStateTimer()).isZero();
        assertThat(plant.getPosition().x()).isCloseTo(PLANT_X, within(TOLERANCE));
        assertThat(plant.getPosition().y()).isCloseTo(GREEN_OUT_Y, within(TOLERANCE));
        assertThat(plant.getOriginY()).isCloseTo(GREEN_OUT_Y, within(TOLERANCE));
    }

    @Test
    @DisplayName("Fully out, a red plant fills its stamp: its top is the stamp's top, right under the pipe")
    void aRedPlantFillsItsStamp() {
        // Prepare & Execute
        final PiranhaPlant plant = world.spawnedPlant(RED);

        // Verify
        final double stampTop = (STARTER_ROW - 1) * (double) TILE_SPRITE_SIZE;
        assertThat(plant.getPosition().y()).isCloseTo(stampTop, within(TOLERANCE));
    }

    @Test
    @DisplayName("A plant with no ceiling pipe above it still spawns hidden in the pipe below")
    void withoutACeilingPipeItGrowsUpwards() {
        // Prepare - a world with no ceiling pipe in place of the one with it
        world.close();
        world = new PiranhaPlantTestWorld();

        // Execute
        final PiranhaPlant plant = world.spawnedPlant(GREEN);

        // Verify
        assertThat(plant.isHangingFromCeiling()).isFalse();
        assertThat(plant.getState()).isEqualTo(HIDDEN);
    }

    @Test
    @DisplayName("A pixel lower leaves a gap under the pipe: it grows upwards, its origin moved with it")
    void aPixelLowerGrowsUpwards() {
        // Prepare
        final PiranhaPlant plant = world.plant(GREEN);
        plant.shiftPosition(of(3, 1));

        // Execute
        plant.spawnIntoScene();

        // Verify
        assertThat(plant.isHangingFromCeiling()).isFalse();
        assertThat(plant.getPosition().x()).isCloseTo(PLANT_X + 3, within(TOLERANCE));
        assertThat(plant.getOriginY()).isCloseTo(ORIGIN_Y + 1, within(TOLERANCE));
    }

    // -------------------------------------------------------------------------
    // Cycle
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("It goes up into the pipe, waits hidden, comes back down and waits out, 48 ticks a wait")
    void theCycleRunsDownwards() {
        // Prepare
        final PiranhaPlant plant = world.spawnedPlant(GREEN);

        // Execute & Verify
        int ticked = 0;
        for (final Object[] row : GREEN_CYCLE) {
            final int tick = (int) row[0];
            world.tick(plant, tick - ticked);
            ticked = tick;
            assertThat(plant.getState()).as("State after tick %d", tick).isEqualTo((PiranhaPlantState) row[1]);
            assertThat(GREEN_OUT_Y - plant.getPosition().y())
                .as("Pixels above fully out after tick %d", tick)
                .isCloseTo((int) row[2], within(TOLERANCE));
        }
    }

    @Test
    @DisplayName("A player right beside it does not keep it in the pipe")
    void thePlayerDoesNotKeepItIn() {
        // Prepare
        final PiranhaPlant plant = world.spawnedPlant(GREEN);
        world.playerAtPixelX(PLANT_X);

        // Execute
        world.tick(plant, 75);

        // Verify
        assertThat(plant.getState()).isEqualTo(EMERGING);
    }

    // -------------------------------------------------------------------------
    // Drawing
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("Out, it is drawn upside down: the stem at its top, the head under it, both flipped")
    void itIsDrawnUpsideDown() {
        // Prepare & Execute
        final PiranhaPlant plant = world.spawnedPlant(GREEN);

        // Verify - a flipped quad's origin is its top edge, one world unit above an unflipped quad's
        final Geometry head = plant.getSpriteGeometry();
        final Geometry stem = plant.getStemGeometry();
        final float stemTop = (float) (ROWS - plant.getPosition().y() / TILE_SPRITE_SIZE - 1.0 / TILE_SPRITE_SIZE);
        assertThat(head.getLocalCullHint()).isEqualTo(Inherit);
        assertThat(head.getLocalScale().y).isEqualTo(-1f);
        assertThat(stem.getLocalScale().y).isEqualTo(-1f);
        assertThat(stem.getLocalTranslation().y).isCloseTo(stemTop, within(WORLD_TOLERANCE));
        assertThat(stem.getLocalTranslation().y - head.getLocalTranslation().y)
            .as("The head one 16 px quad below the stem")
            .isCloseTo(1f, within(WORLD_TOLERANCE));
        assertThat(head.getLocalTranslation().x)
            .isCloseTo((float) (PLANT_X / TILE_SPRITE_SIZE), within(WORLD_TOLERANCE));
    }

    @Test
    @DisplayName("Hidden in the ceiling pipe, it draws nothing")
    void hiddenItDrawsNothing() {
        // Prepare
        final PiranhaPlant plant = world.spawnedPlant(GREEN);

        // Execute
        world.tick(plant, 27);

        // Verify
        assertThat(plant.getState()).isEqualTo(HIDDEN);
        assertThat(plant.getSpriteGeometry().getLocalCullHint()).isEqualTo(Always);
        assertThat(plant.getStemGeometry().getLocalCullHint()).isEqualTo(Always);
    }
}
