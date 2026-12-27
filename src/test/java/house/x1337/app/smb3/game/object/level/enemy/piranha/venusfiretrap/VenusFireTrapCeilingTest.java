package house.x1337.app.smb3.game.object.level.enemy.piranha.venusfiretrap;

import com.jme3.scene.Geometry;
import house.x1337.app.smb3.model.game.motion.PixelPosition;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.enumeration.enemy.PiranhaPlantMode.GREEN;
import static house.x1337.app.smb3.enumeration.enemy.PiranhaPlantState.HIDDEN;
import static house.x1337.app.smb3.enumeration.enemy.PiranhaPlantState.OUT;
import static house.x1337.app.smb3.game.object.level.enemy.piranha.venusfiretrap.VenusFireTrapTestWorld.PLANT_X;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

/**
 * A fire plant hanging from a ceiling pipe: it spits while out, as a floor plant does, from the top of its head,
 * which is one 16 px part below its top. Its stem is drawn upside down, and its head looks at the player as a floor
 * plant's does.
 */
class VenusFireTrapCeilingTest {
    private static final double TOLERANCE = 1e-9;

    private VenusFireTrapTestWorld world;

    @BeforeEach
    void prepare() {
        world = new VenusFireTrapTestWorld();
        world.ceilingPipeAbove();
    }

    @AfterEach
    void tearDown() {
        world.close();
    }

    @Test
    @DisplayName("It spits once while out in World 1, 56 ticks after coming back down, from the top of its head")
    void itSpitsFromItsHead() {
        // Prepare - back down and out again, with a player below it
        final VenusFireTrap plant = world.spawnedPlant(GREEN);
        world.playerAt(PLANT_X + 40, plant.getPosition().y() + 3 * TILE_SPRITE_SIZE);
        world.tickUntil(plant, HIDDEN);
        world.tickUntil(plant, OUT);
        final double outY = plant.getPosition().y();

        // Execute
        world.tick(plant, 55);
        final int beforeTheSpit = world.fireballCount();
        world.tick(plant, 1);

        // Verify
        assertThat(beforeTheSpit).isZero();
        assertThat(world.fireballCount()).isEqualTo(1);
        final PixelPosition start = world.getFireballMotionManager().getActiveFireballs().getFirst().getPosition();
        assertThat(start.x()).isCloseTo(PLANT_X + 3, within(TOLERANCE));
        assertThat(start.y()).isCloseTo(outY + TILE_SPRITE_SIZE, within(TOLERANCE));
    }

    @Test
    @DisplayName("Hidden in the ceiling pipe, it never spits")
    void hiddenItNeverSpits() {
        // Prepare
        final VenusFireTrap plant = world.spawnedPlant(GREEN);
        world.playerAt(PLANT_X + 40, plant.getPosition().y() + 3 * TILE_SPRITE_SIZE);
        world.tickUntil(plant, HIDDEN);

        // Execute
        while (plant.getState() == HIDDEN) {
            world.tick(plant, 1);
        }

        // Verify
        assertThat(world.fireballCount()).isZero();
    }

    @Test
    @DisplayName("Its stem is upside down and its head, under the stem, looks down at a player below it")
    void itsHeadLooksAtThePlayer() {
        // Prepare
        final VenusFireTrap plant = world.spawnedPlant(GREEN);
        world.playerAt(PLANT_X + 40, plant.getPosition().y() + 3 * TILE_SPRITE_SIZE);

        // Execute
        world.tick(plant, 1);

        // Verify - the art looks down, so a head looking down is not flipped
        final Geometry head = plant.getSpriteGeometry();
        final Geometry stem = plant.getStemGeometry();
        assertThat(stem.getLocalScale().y).isEqualTo(-1f);
        assertThat(head.getLocalScale().y).isEqualTo(1f);
        assertThat(stem.getLocalTranslation().y - head.getLocalTranslation().y)
            .as("The head's bottom edge two 16 px quads below the stem's top edge")
            .isCloseTo(2f, within(1e-5f));
    }
}
