package house.x1337.app.smb3.game.object.level.projectile;

import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.enumeration.SoundEffect;
import house.x1337.app.smb3.game.collision.StaticEnvironmentCollisionGrid;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.object.level.ActiveLevelObject;
import house.x1337.app.smb3.game.object.level.LevelObject;
import house.x1337.app.smb3.game.object.level.enemy.base.EnemyLevelObject;
import house.x1337.app.smb3.game.object.level.reward.core.RewardLevelObject;
import house.x1337.app.smb3.game.sound.SoundPlayer;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.collision.AxisAlignedBoundingBox;
import house.x1337.app.smb3.model.game.collision.RampProfile;
import house.x1337.app.smb3.model.game.motion.PixelPosition;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.List;
import java.util.Optional;
import java.util.function.Function;

import static house.x1337.app.smb3.enumeration.SoundEffect.BLOCK;
import static house.x1337.app.smb3.enumeration.SoundEffect.KOOPA_SHELL;
import static house.x1337.app.smb3.game.object.level.enemy.base.EnemyLevelObject.FIREBALL_HIT_BOX;
import static house.x1337.app.smb3.model.game.collision.RampProfile.STEEP_FALLING;
import static house.x1337.app.smb3.model.game.collision.RampProfile.STEEP_RISING;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** A player fireball's flight, how it meets the world, and what it does to the objects it touches. */
class PlayerFireballTest {
    private static final int TILE = 16;
    private static final AxisAlignedBoundingBox SCREEN = new AxisAlignedBoundingBox(0, 0, 256, 240);

    private final GameEngine gameEngine = mock(GameEngine.class);
    private final SoundPlayer soundPlayer = mock(SoundPlayer.class);
    private final StaticEnvironmentCollisionGrid grid = mock(StaticEnvironmentCollisionGrid.class);
    private MockedStatic<StaticBeanFactory> staticBeanFactory;

    @BeforeEach
    void prepare() {
        staticBeanFactory = mockStatic(StaticBeanFactory.class);
        staticBeanFactory.when(() -> StaticBeanFactory.getBean(SoundPlayer.class)).thenReturn(soundPlayer);
        when(gameEngine.getSoundPlayer()).thenReturn(soundPlayer);
        terrain(cell -> null);
    }

    @AfterEach
    void tearDown() {
        staticBeanFactory.close();
    }

    // -------------------------------------------------------------------------
    // Flight
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("It starts 4 px right of the player, at the player's Y, at 3 px a tick the way the player faces")
    void itStartsBesideThePlayer() {
        // Execute
        final PlayerFireball right = new PlayerFireball(null, 100.5, 60, true);
        final PlayerFireball left = new PlayerFireball(null, 100, 60, false);

        // Verify
        assertThat(right.getX()).isEqualTo(104);
        assertThat(right.getY()).isEqualTo(60);
        assertThat(right.getXVelocity()).isEqualTo(3);
        assertThat(left.getXVelocity()).isEqualTo(-3);
        assertThat(right.getYVelocity()).as("Thrown downwards").isEqualTo(3);
    }

    @Test
    @DisplayName("It falls one more pixel a tick every fourth tick, up to 4")
    void itFallsFasterEveryFourthTick() {
        // Prepare
        final PlayerFireball fireball = new PlayerFireball(null, 100, 60, true);

        // Execute & Verify
        final int[] expectedYVelocity = {3, 3, 3, 4, 4, 4, 4, 4};
        for (final int velocity : expectedYVelocity) {
            fireball.fly();
            assertThat(fireball.getYVelocity()).isEqualTo(velocity);
        }
        assertThat(fireball.getX()).isEqualTo(104 + 3 * expectedYVelocity.length);
    }

    @Test
    @DisplayName("It leaves the screen 8 px from the left, past 244 px and from 192 px down")
    void itLeavesTheScreen() {
        // Execute & Verify
        assertThat(fireballAt(8, 100).isOffScreen(SCREEN)).as("X 8").isFalse();
        assertThat(fireballAt(7, 100).isOffScreen(SCREEN)).as("X 7").isTrue();
        assertThat(fireballAt(244, 100).isOffScreen(SCREEN)).as("X 244").isFalse();
        assertThat(fireballAt(245, 100).isOffScreen(SCREEN)).as("X 245").isTrue();
        assertThat(fireballAt(100, 191).isOffScreen(SCREEN)).as("Y 191").isFalse();
        assertThat(fireballAt(100, 192).isOffScreen(SCREEN)).as("Y 192").isTrue();
    }

    // -------------------------------------------------------------------------
    // The world
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("It bounces along a flat floor and is never absorbed by it")
    void itBouncesAlongAFloor() {
        // Prepare - solid from row 10 down
        final LevelObject solid = solid();
        terrain(cell -> cell.y() >= 10 ? solid : null);
        final PlayerFireball fireball = new PlayerFireball(null, 20, 100, true);

        // Execute & Verify
        int bounces = 0;
        for (int tick = 0; tick < 100; tick++) {
            fireball.fly();
            final int before = fireball.getYVelocity();
            assertThat(fireball.isAbsorbedByTheWorld(grid)).as("Tick %d", tick).isFalse();
            if (fireball.getYVelocity() == -3 && before != -3) {
                bounces++;
            }
            assertThat(fireball.testPointY()).as("Never deeper than 4 px").isLessThan(10 * TILE + 5);
        }
        assertThat(bounces).isGreaterThan(3);
    }

    @Test
    @DisplayName("A bounce lifts it 2 px, sends it up at 3 px a tick and steps gravity on the next tick")
    void aBounceOffSolidGround() {
        // Prepare - the test point 2 px into a solid tile
        final LevelObject solid = solid();
        terrain(cell -> cell.y() >= 10 ? solid : null);
        final PlayerFireball fireball = fireballWithTestPointAt(50, 10 * TILE + 2);

        // Execute
        final boolean absorbed = fireball.isAbsorbedByTheWorld(grid);

        // Verify
        assertThat(absorbed).isFalse();
        assertThat(fireball.testPointY()).isEqualTo(10 * TILE);
        assertThat(fireball.getYVelocity()).isEqualTo(-3);
        assertThat(fireball.getCounter()).isEqualTo(3);
    }

    @Test
    @DisplayName("A wall absorbs it on its second tick in a row inside a solid tile")
    void aWallAbsorbsIt() {
        // Prepare - a wall from column 10
        final LevelObject solid = solid();
        terrain(cell -> cell.x() >= 10 ? solid : null);
        final PlayerFireball fireball = fireballWithTestPointAt(10 * TILE + 6, 50);

        // Execute & Verify
        assertThat(fireball.isAbsorbedByTheWorld(grid)).as("First pass").isFalse();
        assertThat(fireball.isAbsorbedByTheWorld(grid)).as("Second pass").isTrue();
    }

    @Test
    @DisplayName("A flight into a wall ends in it being absorbed")
    void aFlightIntoAWall() {
        // Prepare
        final LevelObject solid = solid();
        terrain(cell -> cell.x() >= 10 ? solid : null);
        final PlayerFireball fireball = new PlayerFireball(null, 100, 20, true);

        // Execute
        boolean absorbed = false;
        for (int tick = 0; tick < 30 && !absorbed; tick++) {
            fireball.fly();
            absorbed = fireball.isAbsorbedByTheWorld(grid);
        }

        // Verify
        assertThat(absorbed).isTrue();
        assertThat(fireball.testPointX()).isBetween(10 * TILE, 10 * TILE + 6);
    }

    @Test
    @DisplayName("Air between two passes resets the count, so a single pass inside never absorbs it")
    void airResetsTheCount() {
        // Prepare
        final LevelObject solid = solid();
        terrain(cell -> cell.y() >= 10 ? solid : null);
        final PlayerFireball fireball = fireballWithTestPointAt(50, 10 * TILE + 1);
        fireball.isAbsorbedByTheWorld(grid);

        // Execute - in the air, then inside again
        terrain(cell -> null);
        fireball.isAbsorbedByTheWorld(grid);
        terrain(cell -> solid);
        final boolean absorbed = fireball.isAbsorbedByTheWorld(grid);

        // Verify
        assertThat(absorbed).isFalse();
        assertThat(fireball.getHitPasses()).isEqualTo(1);
    }

    @Test
    @DisplayName("Thrown up a steep hill whose fill is plain solid, it is never absorbed")
    void aHillNeverAbsorbsIt() {
        // Prepare - a floor at row 10 up to column 6, then a steep ramp rising a row a column over solid fill
        final LevelObject fill = solid();
        final LevelObject ramp = ramp(STEEP_RISING);
        terrain(cell -> {
            final int surfaceRow = cell.x() < 6 ? 10 : 9 - (cell.x() - 6);
            if (cell.x() >= 6 && cell.y() == surfaceRow) {
                return ramp;
            }
            return cell.y() >= surfaceRow ? fill : null;
        });

        // Execute & Verify - from every start in the air
        for (int startX = 0; startX < 96; startX += 3) {
            for (int startY = 100; startY < 146; startY += 2) {
                final PlayerFireball fireball = new PlayerFireball(null, startX, startY, true);
                if (grid.isGroundSolidTile(Coordinates.of(fireball.testPointX() / TILE, fireball.testPointY() / TILE))) {
                    continue;
                }
                for (int tick = 0; tick < 60; tick++) {
                    fireball.fly();
                    assertThat(fireball.isAbsorbedByTheWorld(grid))
                        .as("Thrown from (%d, %d), tick %d", startX, startY, tick)
                        .isFalse();
                }
            }
        }
    }
    @Test
    @DisplayName("A one-way platform bounces it within its top 5 px and lets it through below")
    void aOneWayPlatformBouncesOnlyNearItsTop() {
        // Prepare
        final LevelObject platform = mock(LevelObject.class);
        when(platform.isOneWayPlatform()).thenReturn(true);
        when(platform.findSlopeProfile()).thenReturn(Optional.empty());
        terrain(cell -> cell.y() == 10 ? platform : null);
        final PlayerFireball shallow = fireballWithTestPointAt(50, 10 * TILE + 4);
        final PlayerFireball deep = fireballWithTestPointAt(50, 10 * TILE + 5);

        // Execute
        final boolean shallowAbsorbed = shallow.isAbsorbedByTheWorld(grid);
        final boolean deepAbsorbed = deep.isAbsorbedByTheWorld(grid);

        // Verify
        assertThat(shallowAbsorbed).isFalse();
        assertThat(shallow.getYVelocity()).isEqualTo(-3);
        assertThat(deepAbsorbed).isFalse();
        assertThat(deep.getYVelocity()).as("Passes through").isEqualTo(3);
    }

    @Test
    @DisplayName("Going up a ramp it bounces at 5 px a tick, going down at 2, and above the surface it flies on")
    void rampsBounceByDirection() {
        // Prepare - a steep ramp rising to the right: at column 8 the surface is 7 px down
        final LevelObject ramp = ramp(STEEP_RISING);
        terrain(cell -> cell.x() == 2 && cell.y() == 5 ? ramp : null);
        final PlayerFireball uphill = fireballWithTestPointAt(2 * TILE + 8, 5 * TILE + 7, true);
        final PlayerFireball downhill = fireballWithTestPointAt(2 * TILE + 8, 5 * TILE + 7, false);
        final PlayerFireball above = fireballWithTestPointAt(2 * TILE + 8, 5 * TILE + 6, true);

        // Execute
        uphill.isAbsorbedByTheWorld(grid);
        downhill.isAbsorbedByTheWorld(grid);
        above.isAbsorbedByTheWorld(grid);

        // Verify
        assertThat(uphill.getYVelocity()).isEqualTo(-5);
        assertThat(downhill.getYVelocity()).isEqualTo(-2);
        assertThat(above.getYVelocity()).isEqualTo(3);
    }

    @Test
    @DisplayName("Deeper than 12 px into a ramp it bounces wherever the surface is")
    void deepInARampItBounces() {
        // Prepare - at column 0 the surface is 15 px down
        final LevelObject ramp = ramp(STEEP_RISING);
        terrain(cell -> cell.x() == 2 && cell.y() == 5 ? ramp : null);
        final PlayerFireball fireball = fireballWithTestPointAt(2 * TILE, 5 * TILE + 12, true);

        // Execute
        final boolean absorbed = fireball.isAbsorbedByTheWorld(grid);

        // Verify
        assertThat(absorbed).isFalse();
        assertThat(fireball.getYVelocity()).isEqualTo(-5);
    }

    @Test
    @DisplayName("A ceiling ramp absorbs it on its first tick inside, below its underside or not")
    void aCeilingRampAbsorbsItAtOnce() {
        // Prepare - a ceiling ramp falling to the right: at column 8 the underside is 8 px down
        final LevelObject ceilingRamp = mock(LevelObject.class);
        when(ceilingRamp.findCeilingSlopeProfile()).thenReturn(Optional.of(STEEP_FALLING));
        terrain(cell -> cell.x() == 2 && cell.y() == 5 ? ceilingRamp : null);
        final PlayerFireball inside = fireballWithTestPointAt(2 * TILE + 8, 5 * TILE + 4, true);
        final PlayerFireball below = fireballWithTestPointAt(2 * TILE + 8, 5 * TILE + 12, true);

        // Execute
        final boolean insideAbsorbed = inside.isAbsorbedByTheWorld(grid);
        final boolean belowAbsorbed = below.isAbsorbedByTheWorld(grid);

        // Verify
        assertThat(insideAbsorbed).isTrue();
        assertThat(belowAbsorbed).isTrue();
    }

    // -------------------------------------------------------------------------
    // Objects
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("An enemy it reaches is struck, knocked the way it flew, with the kick sound, and it poofs")
    void itKillsAnEnemy() {
        // Prepare
        final EnemyLevelObject enemy = enemyAt(100, 100);
        final PlayerFireball fireball = fireballWithTestPointAt(105, 110);

        // Execute
        fireball.strikeObjects(List.of(enemy), SCREEN);

        // Verify
        verify(enemy).onStruckByFireball(12);
        verify(soundPlayer).play(KOOPA_SHELL);
        assertThat(fireball.isPoofing()).isTrue();
    }

    @Test
    @DisplayName("A fireball flying left knocks the enemy left")
    void aLeftwardFireballKnocksLeft() {
        // Prepare
        final EnemyLevelObject enemy = enemyAt(100, 100);
        final PlayerFireball fireball = fireballWithTestPointAt(105, 110, false);

        // Execute
        fireball.strikeObjects(List.of(enemy), SCREEN);

        // Verify
        verify(enemy).onStruckByFireball(-12);
    }

    @Test
    @DisplayName("The hit box spans 16 px across and 24 px down from the enemy's position")
    void theHitBox() {
        // Execute & Verify
        assertStruck(100, 100, true);
        assertStruck(115, 123, true);
        assertStruck(99, 110, false);
        assertStruck(116, 110, false);
        assertStruck(105, 99, false);
        assertStruck(105, 124, false);
    }

    @Test
    @DisplayName("A weapon-immune object lets it through untouched")
    void weaponImmuneObjectsAreSkipped() {
        // Prepare
        final EnemyLevelObject enemy = enemyAt(100, 100);
        when(enemy.isWeaponImmune()).thenReturn(true);
        final PlayerFireball fireball = fireballWithTestPointAt(105, 110);

        // Execute
        fireball.strikeObjects(List.of(enemy), SCREEN);

        // Verify
        verify(enemy, never()).onStruckByFireball(anyInt());
        assertThat(fireball.isPoofing()).isFalse();
    }

    @Test
    @DisplayName("A coin lets it through untouched")
    void coinsAreSkipped() {
        // Prepare
        final RewardLevelObject coin = mock(RewardLevelObject.class);
        when(coin.getPosition()).thenReturn(new PixelPosition(100, 100));
        when(coin.isWeaponImmune()).thenReturn(true);
        final PlayerFireball fireball = fireballWithTestPointAt(105, 110);

        // Execute
        fireball.strikeObjects(List.<ActiveLevelObject>of(coin), SCREEN);

        // Verify
        assertThat(fireball.isPoofing()).isFalse();
        verify(soundPlayer, never()).play(any(SoundEffect.class));
    }

    @Test
    @DisplayName("A fire-immune enemy or a power-up poofs it with the bump sound and is left alone")
    void fireImmuneObjectsPoofIt() {
        // Prepare
        final EnemyLevelObject enemy = enemyAt(100, 100);
        when(enemy.isFireImmune()).thenReturn(true);
        final RewardLevelObject reward = mock(RewardLevelObject.class);
        when(reward.getPosition()).thenReturn(new PixelPosition(100, 100));
        final PlayerFireball first = fireballWithTestPointAt(105, 110);
        final PlayerFireball second = fireballWithTestPointAt(105, 110);

        // Execute
        first.strikeObjects(List.of(enemy), SCREEN);
        second.strikeObjects(List.<ActiveLevelObject>of(reward), SCREEN);

        // Verify
        verify(enemy, never()).onStruckByFireball(anyInt());
        assertThat(first.isPoofing()).isTrue();
        assertThat(second.isPoofing()).isTrue();
        verify(soundPlayer, times(2)).play(BLOCK);
    }

    @Test
    @DisplayName("An enemy not wholly on screen is not tested")
    void offScreenEnemiesAreSkipped() {
        // Prepare
        final EnemyLevelObject enemy = enemyAt(245, 100);
        final PlayerFireball fireball = fireballWithTestPointAt(250, 110);

        // Execute
        fireball.strikeObjects(List.of(enemy), SCREEN);

        // Verify
        verify(enemy, never()).onStruckByFireball(anyInt());
    }

    // -------------------------------------------------------------------------
    // The poof
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("The poof runs from 3 to 16, a new frame every 4 ticks")
    void thePoofRunsItsFrames() {
        // Prepare
        final PlayerFireball fireball = fireballAt(100, 100);
        fireball.poof();

        // Execute & Verify
        assertThat(fireball.poofFrame()).isZero();
        final int[] frames = {1, 1, 1, 1, 2, 2, 2, 2, 3, 3, 3, 3};
        for (final int frame : frames) {
            assertThat(fireball.advancePoof(SCREEN)).isFalse();
            assertThat(fireball.poofFrame()).isEqualTo(frame);
        }
        assertThat(fireball.advancePoof(SCREEN)).as("Over at 16").isTrue();
    }

    private void assertStruck(final int testX, final int testY, final boolean struck) {
        final EnemyLevelObject enemy = enemyAt(100, 100);
        final PlayerFireball fireball = fireballWithTestPointAt(testX, testY);
        fireball.strikeObjects(List.of(enemy), SCREEN);
        assertThat(fireball.isPoofing()).as("Test point (%d, %d)", testX, testY).isEqualTo(struck);
    }

    private EnemyLevelObject enemyAt(final double x, final double y) {
        final EnemyLevelObject enemy = mock(EnemyLevelObject.class);
        when(enemy.getPosition()).thenReturn(new PixelPosition(x, y));
        when(enemy.isHittable()).thenReturn(true);
        when(enemy.getFireballHitBox()).thenReturn(FIREBALL_HIT_BOX);
        return enemy;
    }

    private PlayerFireball fireballAt(final int x, final int y) {
        return new PlayerFireball(null, x - 4, y, true);
    }

    private PlayerFireball fireballWithTestPointAt(final int testX, final int testY) {
        return fireballWithTestPointAt(testX, testY, true);
    }

    private PlayerFireball fireballWithTestPointAt(final int testX, final int testY, final boolean movingRight) {
        return new PlayerFireball(gameEngine, testX - 8, testY - 14, movingRight);
    }

    private LevelObject solid() {
        final LevelObject solid = mock(LevelObject.class);
        when(solid.findSlopeProfile()).thenReturn(Optional.empty());
        return solid;
    }

    private LevelObject ramp(final RampProfile profile) {
        final LevelObject ramp = mock(LevelObject.class);
        when(ramp.findSlopeProfile()).thenReturn(Optional.of(profile));
        return ramp;
    }

    private void terrain(final Function<Coordinates, LevelObject> tiles) {
        doAnswer(invocation -> tiles.apply(invocation.getArgument(0)) != null).when(grid).isGroundSolidTile(any());
        doAnswer(invocation -> tiles.apply(invocation.getArgument(0))).when(grid).getLevelObjectAt(any());
    }
}
