package house.x1337.app.smb3.game.map.run;

import house.x1337.app.smb3.enumeration.SoundEffect;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.enemy.EnemyStamp;
import house.x1337.app.smb3.model.ui.tile.Tile;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.random.RandomGenerator;

import static house.x1337.app.smb3.enumeration.SoundEffect.HAMMER_BRO_MOVEMENT;
import static house.x1337.app.smb3.enumeration.TileType.ENEMY_PART;
import static house.x1337.app.smb3.enumeration.enemy.EnemyType.HAMMER_BRO;
import static house.x1337.app.smb3.game.map.run.BrotherLanding.FORBIDDEN;
import static house.x1337.app.smb3.game.map.run.BrotherLanding.MARCH_OVER;
import static house.x1337.app.smb3.game.map.run.BrotherLanding.STOP;
import static house.x1337.app.smb3.game.map.run.WorldMapDirection.DOWN;
import static house.x1337.app.smb3.game.map.run.WorldMapDirection.LEFT;
import static house.x1337.app.smb3.game.map.run.WorldMapDirection.RIGHT;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * The brothers sway eight pixels either side of their cells, every other one the mirror of the first, and turn with
 * the sway. After a lost turn each marches two cells at a pixel a tick, never first the way he faces back, over level
 * tiles and around the cells he avoids. Outside a sway and a march they stand on their cells and only animate.
 */
class WorldMapPatrolTest {
    private static final Coordinates HOME = of(4, 4);
    private static final Coordinates PLAYER_AWAY = of(0, 0);
    private static final int LEG_TICKS = 32;

    private final TestGround ground = new TestGround();
    private final ScriptedRandom random = new ScriptedRandom();
    private final Set<Coordinates> stillNpcCells = new HashSet<>();

    @Test
    @DisplayName("A brother starts eight pixels left of his cell facing right, and steps a pixel every four ticks")
    void aBrotherSways() {
        // Prepare
        final WorldMapPatrol patrol = patrolOf(HOME);
        final WorldMapBrother brother = patrol.getBrothers().getFirst();

        // Execute & Verify
        assertThat(brother.getPixel()).isEqualTo(of(4 * 16 - 8, 4 * 16));
        assertThat(brother.getFacing()).isEqualTo(RIGHT);
        tick(patrol, 3);
        assertThat(brother.getPixel().x()).isEqualTo(4 * 16 - 8);
        tick(patrol, 1);
        assertThat(brother.getPixel().x()).isEqualTo(4 * 16 - 7);
    }

    @Test
    @DisplayName("At the end of the first half of the sway a brother is seven pixels right, then turns and walks back")
    void aBrotherTurnsHalfwayThroughTheSway() {
        // Prepare
        final WorldMapPatrol patrol = patrolOf(HOME);
        final WorldMapBrother brother = patrol.getBrothers().getFirst();

        // Execute & Verify
        tick(patrol, 15 * 4);
        assertThat(brother.getPixel().x()).isEqualTo(4 * 16 + 7);
        assertThat(brother.getFacing()).isEqualTo(RIGHT);
        tick(patrol, 4);
        assertThat(brother.getPixel().x()).isEqualTo(4 * 16 + 8);
        assertThat(brother.getFacing()).isEqualTo(LEFT);
        tick(patrol, 16 * 4);
        assertThat(brother.getPixel().x()).as("A full sway of 128 ticks").isEqualTo(4 * 16 - 8);
        assertThat(brother.getFacing()).isEqualTo(RIGHT);
    }

    @Test
    @DisplayName("The second brother sways as the mirror of the first")
    void theSecondBrotherIsMirrored() {
        // Prepare
        final WorldMapPatrol patrol = patrolOf(HOME, of(8, 4));
        final WorldMapBrother second = patrol.getBrothers().get(1);

        // Execute & Verify
        assertThat(second.getPixel().x()).isEqualTo(8 * 16 + 8);
        assertThat(second.getFacing()).isEqualTo(LEFT);
        tick(patrol, 4);
        assertThat(second.getPixel().x()).isEqualTo(8 * 16 + 7);
    }

    @Test
    @DisplayName("A march leg crosses a path cell and lands two cells on in 32 ticks, holding the player meanwhile")
    void aLegTakesThirtyTwoTicks() {
        // Prepare
        final WorldMapPatrol patrol = patrolOf(HOME);
        ground.walkable.add(of(4, 5));
        random.next.add(1);

        // Execute
        patrol.marchAfterTheTurn();
        tick(patrol, LEG_TICKS - 1);
        final WorldMapBrother brother = patrol.getBrothers().getFirst();
        final boolean marchingBeforeTheLastTick = brother.isMarching();
        tick(patrol, 1);

        // Verify
        assertThat(marchingBeforeTheLastTick).isTrue();
        assertThat(brother.isMarching()).isFalse();
        assertThat(brother.getCell()).isEqualTo(of(4, 6));
        assertThat(brother.getPixel()).as("Standing on the cell").isEqualTo(of(4 * 16, 6 * 16));
        assertThat(patrol.isMarchUnderway()).as("Over on the landing").isFalse();
    }

    @Test
    @DisplayName("After a march the sway resumes from the middle, the brother standing on his new cell")
    void theSwayResumesFromTheCellAfterAMarch() {
        // Prepare
        final WorldMapPatrol patrol = patrolOf(HOME);
        ground.walkable.add(of(4, 5));
        random.next.add(1);
        patrol.marchAfterTheTurn();
        tick(patrol, LEG_TICKS);

        // Execute
        for (int tick = 0; tick < 8; tick++) {
            patrol.animateInPlace();
        }
        tick(patrol, 1);

        // Verify
        assertThat(patrol.getBrothers().getFirst().getPixel()).isEqualTo(of(4 * 16, 6 * 16));
    }

    @Test
    @DisplayName("Standing still, the brothers keep to their cells and their frames run on")
    void animatingInPlace() {
        // Prepare
        final WorldMapPatrol patrol = patrolOf(HOME);
        final WorldMapBrother brother = patrol.getBrothers().getFirst();

        // Execute
        patrol.standOnTheCells();
        for (int tick = 0; tick < 8; tick++) {
            patrol.animateInPlace();
        }

        // Verify
        assertThat(brother.getPixel()).as("No sway").isEqualTo(HOME.toTileSpriteSize());
        assertThat(patrol.frameOf(brother)).isOne();
    }

    @Test
    @DisplayName("Facing right, a brother first tries every way but left, and goes left only when they are all shut")
    void theWayBackIsTheLastResort() {
        // Prepare
        final WorldMapPatrol patrol = patrolOf(HOME);
        ground.walkable.add(of(3, 4));
        random.next.addAll(List.of(0, 1, 2));

        // Execute
        patrol.marchAfterTheTurn();
        tick(patrol, 1);

        // Verify
        final WorldMapBrother brother = patrol.getBrothers().getFirst();
        assertThat(brother.getHeading()).isEqualTo(LEFT);
        assertThat(random.bounds).as("Three tries among the other ways").containsExactly(3, 3, 3);
    }

    @Test
    @DisplayName("A brother with no way to go stays, and the march is over on its first tick")
    void noWayToGo() {
        // Prepare
        final WorldMapPatrol patrol = patrolOf(HOME);
        random.next.addAll(List.of(0, 1, 2));

        // Execute
        patrol.marchAfterTheTurn();
        final boolean underwayBefore = patrol.isMarchUnderway();
        tick(patrol, 1);

        // Verify
        assertThat(patrol.getBrothers().getFirst().getCell()).isEqualTo(HOME);
        assertThat(underwayBefore).isTrue();
        assertThat(patrol.isMarchUnderway()).isFalse();
    }

    @Test
    @DisplayName("A brother does not land on a cell he avoids, even with a path to it")
    void aForbiddenLanding() {
        // Prepare
        final WorldMapPatrol patrol = patrolOf(HOME);
        ground.walkable.addAll(List.of(of(4, 3), of(4, 5)));
        ground.landings.put(of(4, 2), FORBIDDEN);
        random.next.addAll(List.of(2, 1));

        // Execute
        patrol.marchAfterTheTurn();
        tick(patrol, 1);

        // Verify
        assertThat(patrol.getBrothers().getFirst().getHeading()).as("Up first, refused").isEqualTo(DOWN);
    }

    @Test
    @DisplayName("A brother landing on a level tile marches on, not back the way he came")
    void aLevelTileIsMarchedOver() {
        // Prepare
        final WorldMapPatrol patrol = patrolOf(HOME);
        ground.walkable.addAll(List.of(of(4, 5), of(4, 7)));
        ground.landings.put(of(4, 6), MARCH_OVER);
        random.next.addAll(List.of(1, 2));

        // Execute
        patrol.marchAfterTheTurn();
        tick(patrol, 2 * LEG_TICKS);

        // Verify
        assertThat(patrol.getBrothers().getFirst().getCell()).isEqualTo(of(4, 8));
        assertThat(random.bounds).as("The way back, up, left out of the second pick").containsExactly(3, 3);
    }

    @Test
    @DisplayName("A brother on the player's cell does not march, and one marching onto the player stops there")
    void thePlayerStopsABrother() {
        // Prepare
        final WorldMapPatrol patrol = patrolOf(HOME, of(8, 4));
        ground.walkable.addAll(List.of(of(4, 5), of(8, 5), of(8, 7)));
        ground.landings.put(of(8, 6), MARCH_OVER);
        random.next.addAll(List.of(1, 1, 1));

        // Execute
        patrol.marchAfterTheTurn();
        for (int tick = 0; tick < 2 * LEG_TICKS; tick++) {
            patrol.tick(of(8, 6));
        }

        // Verify
        assertThat(patrol.getBrothers().getFirst().getCell()).isEqualTo(of(4, 6));
        assertThat(patrol.getBrothers().get(1).getCell()).as("Stopped on the player").isEqualTo(of(8, 6));
    }

    @Test
    @DisplayName("A brother standing on the player's cell stays put")
    void aBrotherOnThePlayerStays() {
        // Prepare
        final WorldMapPatrol patrol = patrolOf(HOME);
        ground.walkable.add(of(4, 5));

        // Execute
        patrol.marchAfterTheTurn();
        patrol.tick(HOME);

        // Verify
        assertThat(patrol.getBrothers().getFirst().isMarching()).isFalse();
        assertThat(random.bounds).isEmpty();
    }

    @Test
    @DisplayName("A brother landing on an NPC that never moves marches again")
    void landingOnAnNpcMarchesAgain() {
        // Prepare
        stillNpcCells.add(of(4, 6));
        final WorldMapPatrol patrol = patrolOf(HOME);
        ground.walkable.addAll(List.of(of(4, 5), of(4, 7)));
        random.next.addAll(List.of(1, 2));

        // Execute
        patrol.marchAfterTheTurn();
        tick(patrol, 2 * LEG_TICKS);

        // Verify
        assertThat(patrol.getBrothers().getFirst().getCell()).isEqualTo(of(4, 8));
    }

    @Test
    @DisplayName("A brother landing on another who stands still sends both marching again")
    void landingOnAnotherBrotherMarchesBoth() {
        // Prepare
        final WorldMapPatrol patrol = patrolOf(HOME, of(4, 6));
        ground.walkable.addAll(List.of(of(4, 5), of(4, 7)));
        random.next.addAll(List.of(1, 0, 0, 0, 2, 2));

        // Execute
        patrol.marchAfterTheTurn();
        tick(patrol, 2 * LEG_TICKS);

        // Verify
        assertThat(patrol.getBrothers().getFirst().getCell()).as("On, downwards").isEqualTo(of(4, 8));
        assertThat(patrol.getBrothers().get(1).getCell()).as("Off, upwards").isEqualTo(HOME);
    }

    @Test
    @DisplayName("The march sound plays every 16 ticks while a brother marches")
    void theMarchSound() {
        // Prepare
        final WorldMapPatrol patrol = patrolOf(HOME);
        ground.walkable.add(of(4, 5));
        random.next.add(1);
        patrol.marchAfterTheTurn();

        // Execute
        final List<Integer> soundTicks = new ArrayList<>();
        for (int tick = 1; tick <= LEG_TICKS + 16; tick++) {
            final Optional<SoundEffect> sound = patrol.tick(PLAYER_AWAY);
            if (sound.isPresent()) {
                assertThat(sound).contains(HAMMER_BRO_MOVEMENT);
                soundTicks.add(tick);
            }
        }

        // Verify
        assertThat(soundTicks).containsExactly(16, 32);
    }

    @Test
    @DisplayName("A brother's frame changes every 8 ticks, and every 4 while he marches")
    void theFrames() {
        // Prepare
        final WorldMapPatrol patrol = patrolOf(HOME);
        final WorldMapBrother brother = patrol.getBrothers().getFirst();
        ground.walkable.add(of(4, 5));
        random.next.add(1);

        // Execute & Verify
        tick(patrol, 7);
        assertThat(patrol.frameOf(brother)).isZero();
        tick(patrol, 1);
        assertThat(patrol.frameOf(brother)).isOne();
        patrol.marchAfterTheTurn();
        tick(patrol, 4);
        assertThat(patrol.frameOf(brother)).as("Tick 12").isOne();
        tick(patrol, 4);
        assertThat(patrol.frameOf(brother)).as("Tick 16").isZero();
    }

    @Test
    @DisplayName("The player meets a brother standing exactly on his cell, never while the brothers march")
    void meetingABrother() {
        // Prepare
        final WorldMapPatrol patrol = patrolOf(HOME);
        final WorldMapBrother brother = patrol.getBrothers().getFirst();

        // Execute & Verify
        assertThat(patrol.findMetBy(HOME.toTileSpriteSize())).contains(brother);
        assertThat(patrol.findMetBy(of(4 * 16 + 2, 4 * 16))).isEmpty();
        patrol.marchAfterTheTurn();
        assertThat(patrol.findMetBy(HOME.toTileSpriteSize())).isEmpty();
    }

    @Test
    @DisplayName("A beaten brother neither sways, marches nor is met, and with none left there is no march")
    void aBeatenBrotherIsGone() {
        // Prepare
        final WorldMapPatrol patrol = patrolOf(HOME);
        final WorldMapBrother brother = patrol.getBrothers().getFirst();

        // Execute
        brother.defeat();
        patrol.marchAfterTheTurn();

        // Verify
        assertThat(patrol.activeBrothers()).isEmpty();
        assertThat(patrol.isMarchUnderway()).isFalse();
        assertThat(patrol.findMetBy(HOME.toTileSpriteSize())).isEmpty();
    }

    private void tick(final WorldMapPatrol patrol, final int ticks) {
        for (int tick = 0; tick < ticks; tick++) {
            patrol.tick(PLAYER_AWAY);
        }
    }

    private WorldMapPatrol patrolOf(final Coordinates... cells) {
        final List<WorldMapBrother> brothers = new ArrayList<>();
        for (final Coordinates cell : cells) {
            brothers.add(new WorldMapBrother(npcAt(cell), brothers.size() % 2 == 1));
        }
        return new WorldMapPatrol(brothers, stillNpcCells, ground, random);
    }

    private WorldMapNpc npcAt(final Coordinates cell) {
        final EnemyStamp stamp = EnemyStamp.builder()
            .id("hammer")
            .enemyType(HAMMER_BRO)
            .tiles(new Tile[][] {{Tile.builder().id(3000).type(ENEMY_PART).build()}})
            .renderingStarter(of(0, 0))
            .build();
        return new WorldMapNpc(stamp.placedAt(cell), stamp);
    }

    private static final class TestGround implements WorldMapPatrolGround {
        private final Set<Coordinates> walkable = new HashSet<>();
        private final Map<Coordinates, BrotherLanding> landings = new HashMap<>();

        @Override
        public boolean isWalkable(final Coordinates cell) {
            return walkable.contains(cell);
        }

        @Override
        public BrotherLanding brotherLandingOn(final Coordinates cell) {
            return landings.getOrDefault(cell, STOP);
        }
    }

    /** Answers the queued picks in order, then 0, and records the bound of every pick. */
    private static final class ScriptedRandom implements RandomGenerator {
        private final Deque<Integer> next = new ArrayDeque<>();
        private final List<Integer> bounds = new ArrayList<>();

        @Override
        public int nextInt(final int bound) {
            bounds.add(bound);
            return next.isEmpty() ? 0 : next.poll();
        }

        @Override
        public long nextLong() {
            return 0;
        }
    }
}
