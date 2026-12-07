package house.x1337.app.smb3.game.map.run;

import house.x1337.app.smb3.enumeration.SoundEffect;
import house.x1337.app.smb3.model.game.Coordinates;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

import static house.x1337.app.smb3.enumeration.SoundEffect.BLOCK;
import static house.x1337.app.smb3.enumeration.SoundEffect.MOVE_CURSOR;
import static house.x1337.app.smb3.game.map.run.WorldMapDirection.DOWN;
import static house.x1337.app.smb3.game.map.run.WorldMapDirection.LEFT;
import static house.x1337.app.smb3.game.map.run.WorldMapDirection.RIGHT;
import static house.x1337.app.smb3.game.map.run.WorldMapDirection.UP;
import static house.x1337.app.smb3.game.map.run.WorldMapPad.RELEASED;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * A step crosses one path cell and lands two cells on, two pixels a tick. A held direction waits 23 ticks before the
 * second step and none after. A Level not cleared yet lets the player leave only the way they came in.
 */
class WorldMapWalkTest {
    private static final Coordinates START = of(2, 4);

    private final TestGround ground = new TestGround();

    @Test
    @DisplayName("A press onto a path steps two cells in 16 ticks, with the path move sound")
    void aStepCrossesOnePathCell() {
        // Prepare
        ground.walkable.add(of(3, 4));
        final WorldMapWalk walk = new WorldMapWalk(START.toTileSpriteSize());

        // Execute
        final Optional<SoundEffect> sound = walk.tick(press(RIGHT), ground);
        for (int tick = 1; tick < 16; tick++) {
            walk.tick(hold(RIGHT), ground);
        }

        // Verify
        assertThat(sound).contains(MOVE_CURSOR);
        assertThat(walk.isMoving()).isFalse();
        assertThat(walk.cell()).isEqualTo(of(4, 4));
        assertThat(walk.getCoordinates().x()).isEqualTo(4 * 16);
    }

    @Test
    @DisplayName("A step is under way after 15 ticks and over after 16")
    void aStepLastsSixteenTicks() {
        // Prepare
        ground.walkable.add(of(2, 5));
        final WorldMapWalk walk = new WorldMapWalk(START.toTileSpriteSize());

        // Execute & Verify
        walk.tick(press(DOWN), ground);
        for (int tick = 1; tick < 15; tick++) {
            walk.tick(RELEASED, ground);
        }
        assertThat(walk.isMoving()).isTrue();
        assertThat(walk.getCoordinates().y()).isEqualTo(4 * 16 + 30);
        walk.tick(RELEASED, ground);
        assertThat(walk.isMoving()).isFalse();
        assertThat(walk.cell()).isEqualTo(of(2, 6));
    }

    @Test
    @DisplayName("A press where no path leads bumps and stays")
    void noPathBumps() {
        // Prepare
        final WorldMapWalk walk = new WorldMapWalk(START.toTileSpriteSize());

        // Execute
        final Optional<SoundEffect> sound = walk.tick(press(UP), ground);

        // Verify
        assertThat(sound).contains(BLOCK);
        assertThat(walk.isMoving()).isFalse();
        assertThat(walk.cell()).isEqualTo(START);
    }

    @Test
    @DisplayName("Holding a direction with no path bumps only on the press")
    void holdingAgainstNothingIsQuiet() {
        // Prepare
        final WorldMapWalk walk = new WorldMapWalk(START.toTileSpriteSize());
        walk.tick(press(UP), ground);

        // Execute
        final Optional<SoundEffect> sound = walk.tick(hold(UP), ground);

        // Verify
        assertThat(sound).isEmpty();
    }

    @Test
    @DisplayName("Two directions held at once move nowhere")
    void twoDirectionsMoveNowhere() {
        // Prepare
        ground.walkable.add(of(3, 4));
        ground.walkable.add(of(2, 3));
        final WorldMapWalk walk = new WorldMapWalk(START.toTileSpriteSize());

        // Execute
        walk.tick(new WorldMapPad(Set.of(RIGHT, UP), true), ground);

        // Verify
        assertThat(walk.isMoving()).isFalse();
    }

    @Test
    @DisplayName("Held on, the second step starts on the 24th tick after the first one ends, the third at once")
    void aHeldDirectionPausesOnceThenRepeats() {
        // Prepare
        for (int column = 3; column < 12; column += 2) {
            ground.walkable.add(of(column, 4));
        }
        final WorldMapWalk walk = new WorldMapWalk(START.toTileSpriteSize());
        walk.tick(press(RIGHT), ground);
        for (int tick = 1; tick < 16; tick++) {
            walk.tick(hold(RIGHT), ground);
        }

        // Execute & Verify
        for (int tick = 1; tick < 24; tick++) {
            walk.tick(hold(RIGHT), ground);
            assertThat(walk.isMoving()).as("Still waiting on tick %d", tick).isFalse();
        }
        assertThat(walk.tick(hold(RIGHT), ground)).contains(MOVE_CURSOR);
        for (int tick = 1; tick < 16; tick++) {
            walk.tick(hold(RIGHT), ground);
        }
        assertThat(walk.cell()).isEqualTo(of(6, 4));
        assertThat(walk.tick(hold(RIGHT), ground)).as("No pause any more").contains(MOVE_CURSOR);
    }

    @Test
    @DisplayName("Letting go and pressing again steps at once")
    void aNewPressStepsAtOnce() {
        // Prepare
        ground.walkable.add(of(3, 4));
        ground.walkable.add(of(5, 4));
        final WorldMapWalk walk = new WorldMapWalk(START.toTileSpriteSize());
        walk.tick(press(RIGHT), ground);
        for (int tick = 1; tick < 16; tick++) {
            walk.tick(RELEASED, ground);
        }
        walk.tick(RELEASED, ground);

        // Execute
        final Optional<SoundEffect> sound = walk.tick(press(RIGHT), ground);

        // Verify
        assertThat(sound).contains(MOVE_CURSOR);
    }

    @Test
    @DisplayName("A cell that blocks passage lets the player go back the way they came, and bumps the other ways")
    void aBlockingCellOnlyLetsThePlayerBack() {
        // Prepare
        ground.walkable.add(of(3, 4));
        ground.walkable.add(of(5, 4));
        ground.blocking.add(of(4, 4));
        final WorldMapWalk walk = new WorldMapWalk(START.toTileSpriteSize());
        walk.tick(press(RIGHT), ground);
        for (int tick = 1; tick < 16; tick++) {
            walk.tick(RELEASED, ground);
        }

        // Execute & Verify
        assertThat(walk.tick(press(RIGHT), ground)).as("Onward is refused").contains(BLOCK);
        assertThat(walk.isMoving()).isFalse();
        walk.tick(RELEASED, ground);
        assertThat(walk.tick(press(LEFT), ground)).as("Back is allowed").contains(MOVE_CURSOR);
        assertThat(walk.getHeading()).isEqualTo(LEFT);
    }

    @Test
    @DisplayName("A step that would land off the map is not taken")
    void noStepOffTheMap() {
        // Prepare
        ground.walkable.add(of(3, 4));
        ground.columns = 4;
        final WorldMapWalk walk = new WorldMapWalk(of(2, 4).toTileSpriteSize());

        // Execute
        walk.tick(press(RIGHT), ground);

        // Verify
        assertThat(walk.isMoving()).isFalse();
    }

    @Test
    @DisplayName("After standing, a direction still held steps at once, as a new press does")
    void standingForgetsTheHold() {
        // Prepare
        ground.walkable.add(of(3, 4));
        ground.walkable.add(of(5, 4));
        final WorldMapWalk walk = new WorldMapWalk(START.toTileSpriteSize());
        walk.tick(press(RIGHT), ground);
        for (int tick = 1; tick < 17; tick++) {
            walk.tick(hold(RIGHT), ground);
        }

        // Execute
        walk.stand();

        // Verify
        assertThat(walk.tick(hold(RIGHT), ground)).contains(MOVE_CURSOR);
    }

    @Test
    @DisplayName("Sent back halfway through a step, the player stands on the cell it set off from")
    void backToTheStepStart() {
        // Prepare
        ground.walkable.add(of(3, 4));
        final WorldMapWalk walk = new WorldMapWalk(START.toTileSpriteSize());
        walk.tick(press(RIGHT), ground);
        for (int tick = 1; tick < 8; tick++) {
            walk.tick(RELEASED, ground);
        }

        // Execute
        walk.returnToStepStart();

        // Verify
        assertThat(walk.isMoving()).isFalse();
        assertThat(walk.getCoordinates()).isEqualTo(START.toTileSpriteSize());
    }

    @Test
    @DisplayName("Sent back before any step, the player stays where they are")
    void backWithoutAStep() {
        // Prepare
        final WorldMapWalk walk = new WorldMapWalk(START.toTileSpriteSize());

        // Execute
        walk.returnToStepStart();

        // Verify
        assertThat(walk.cell()).isEqualTo(START);
    }

    private WorldMapPad press(final WorldMapDirection direction) {
        return new WorldMapPad(Set.of(direction), true);
    }

    private WorldMapPad hold(final WorldMapDirection direction) {
        return new WorldMapPad(Set.of(direction), false);
    }

    private static final class TestGround implements WorldMapGround {
        private final Set<Coordinates> walkable = new HashSet<>();
        private final Set<Coordinates> blocking = new HashSet<>();
        private int columns = 16;

        @Override
        public boolean isOnTheMap(final Coordinates cell) {
            return cell.x() >= 0 && cell.y() >= 0 && cell.x() < columns && cell.y() < 9;
        }

        @Override
        public boolean isWalkable(final Coordinates cell) {
            return walkable.contains(cell);
        }

        @Override
        public boolean blocksPassage(final Coordinates cell) {
            return blocking.contains(cell);
        }
    }
}
