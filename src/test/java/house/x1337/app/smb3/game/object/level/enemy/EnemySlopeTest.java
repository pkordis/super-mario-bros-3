package house.x1337.app.smb3.game.object.level.enemy;

import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.enumeration.enemy.KoopaTroopaMode;
import house.x1337.app.smb3.game.collision.SlopeTerrain;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.level.scene.LevelScene;
import house.x1337.app.smb3.game.object.level.enemy.base.GroundWalkingEnemy;
import house.x1337.app.smb3.game.object.level.enemy.goomba.goomba.Goomba;
import house.x1337.app.smb3.game.object.level.enemy.goomba.goomba.animator.GoombaAnimator;
import house.x1337.app.smb3.game.object.level.enemy.goomba.paragoomba.ParaGoomba;
import house.x1337.app.smb3.game.object.level.enemy.goomba.paragoomba.animator.ParaGoombaAnimator;
import house.x1337.app.smb3.game.object.level.enemy.koopa.koopatroopa.KoopaTroopa;
import house.x1337.app.smb3.game.object.level.enemy.koopa.koopatroopa.animator.KoopaTroopaAnimator;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.game.sound.SoundPlayer;
import house.x1337.app.smb3.model.game.LevelSceneDimensions;
import house.x1337.app.smb3.model.game.motion.FixedPointVelocity;
import house.x1337.app.smb3.model.game.motion.PixelPosition;
import house.x1337.app.smb3.model.game.player.PlayerPosition;
import house.x1337.app.smb3.model.game.player.PlayerRuntimeState;
import house.x1337.app.smb3.model.service.LevelObjectData;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.mockito.MockedStatic;

import java.util.Map;

import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.enumeration.enemy.EnemyMode.MODE_ATTRIBUTE;
import static house.x1337.app.smb3.enumeration.enemy.KoopaTroopaMode.GREEN;
import static house.x1337.app.smb3.enumeration.enemy.KoopaTroopaMode.RED;
import static house.x1337.app.smb3.enumeration.enemy.ShellBearingEnemyState.KICKED;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.junit.jupiter.api.TestInstance.Lifecycle.PER_CLASS;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

/**
 * Ground-walking enemies over real ramp tiles: a steep hill (up three tiles, a plateau, down three tiles) and a gentle
 * one.
 */
@TestInstance(PER_CLASS)
class EnemySlopeTest {
    private static final double TOLERANCE = 1e-9;
    private static final int BODY_SIZE = 16;
    private static final int FLOOR_ROW = 11;

    private final SlopeTerrain steepHill = new SlopeTerrain(
        "........................................",
        "........................................",
        "........................................",
        "........................................",
        "........................................",
        "........................................",
        "........................................",
        "........................................",
        "............/##\\........................",
        ".........../####\\.......................",
        "........../######\\......................",
        "########################################"
    );

    private final SlopeTerrain gentleHill = new SlopeTerrain(
        "........................................",
        "........................................",
        "........................................",
        "........................................",
        "........................................",
        "........................................",
        "........................................",
        "........................................",
        "........................................",
        "............ab##########################",
        "..........ab############################",
        "########################################"
    );

    private final SlopeTerrain stepUnderAHill = new SlopeTerrain(
        "........................................",
        "........................................",
        "........................................",
        "........................................",
        "........................................",
        "........................................",
        "........................................",
        "........................................",
        "........................................",
        "............/##\\........................",
        "............####........................",
        "########################################"
    );

    private MockedStatic<StaticBeanFactory> staticBeanFactory;
    private GameEngine gameEngine;

    private final SlopeTerrain lowCeilingRamp = new SlopeTerrain(
        "........................",
        "........................",
        "........................",
        "........................",
        "........................",
        "........................",
        "........................",
        "........................",
        "........................",
        "..........#.............",
        "..........P.............",
        "########################"
    );

    @BeforeEach
    void prepare() {
        final GoombaAnimator goombaAnimator = mock(GoombaAnimator.class);
        when(goombaAnimator.walkFrameCount(any())).thenReturn(2);
        final KoopaTroopaAnimator koopaTroopaAnimator = mock(KoopaTroopaAnimator.class);
        when(koopaTroopaAnimator.walkFrameCount(any())).thenReturn(2);
        final ParaGoombaAnimator paraGoombaAnimator = mock(ParaGoombaAnimator.class);
        when(paraGoombaAnimator.walkFrameCount(any())).thenReturn(2);
        staticBeanFactory = mockStatic(StaticBeanFactory.class, invocation -> {
            final Class<?> type = invocation.getArgument(0);
            if (type == GoombaAnimator.class) {
                return goombaAnimator;
            }
            if (type == KoopaTroopaAnimator.class) {
                return koopaTroopaAnimator;
            }
            if (type == ParaGoombaAnimator.class) {
                return paraGoombaAnimator;
            }
            return mock(type);
        });
    }

    @AfterEach
    void tearDown() {
        staticBeanFactory.close();
    }

    @Test
    @DisplayName("A Goomba walks over a steep hill on its surface, every frame")
    void aGoombaWalksOverASteepHill() {
        // Prepare
        final Goomba goomba = goombaOn(steepHill, 7, true);

        // Execute & Verify
        for (int frame = 0; frame < 600; frame++) {
            goomba.motionUpdate();
            assertOnTheSurface(goomba, steepHill, frame);
        }
        assertThat(goomba.getPosition().x()).as("Over the hill").isGreaterThan(18 * TILE_SPRITE_SIZE);
        assertThat(goomba.isFacingRight()).as("Never turned back").isTrue();
    }

    @Test
    @DisplayName("A Goomba walks uphill at 5/16 px a frame on a steep slope and 6/16 on a gentle one, downhill at 8/16")
    void aGoombaWalksSlowerUphill() {
        // Prepare
        final Goomba upSteep = goombaOn(steepHill, 11, true);
        final Goomba upGentle = goombaOn(gentleHill, 11, true);
        final Goomba downSteep = goombaOn(steepHill, 11, false);
        settle(upSteep, upGentle, downSteep);
        final double upSteepX = upSteep.getPosition().x();
        final double upGentleX = upGentle.getPosition().x();
        final double downSteepX = downSteep.getPosition().x();

        // Execute
        settle(upSteep, upGentle, downSteep);

        // Verify
        assertThat(upSteep.getPosition().x() - upSteepX).isCloseTo(5 / 16.0, within(TOLERANCE));
        assertThat(upGentle.getPosition().x() - upGentleX).isCloseTo(6 / 16.0, within(TOLERANCE));
        assertThat(downSteepX - downSteep.getPosition().x()).isCloseTo(8 / 16.0, within(TOLERANCE));
    }

    @Test
    @DisplayName("A Para-Goomba walks up a slope at 8/16 px a frame, as on the flat")
    void aParaGoombaWalksUphillAtItsFlatSpeed() {
        // Prepare - on the gentle ramp, walking uphill, with the hop cooldown keeping it on the ground
        final ParaGoomba paraGoomba = new ParaGoomba(engineFor(gentleHill), of(11, 0));
        paraGoomba.init();
        paraGoomba.setPosition(paraGoomba.getPosition().withY(gentleHill.surfaceYAt(11 * TILE_SPRITE_SIZE + 8)
            - BODY_SIZE));
        paraGoomba.setFacingRight(true);
        paraGoomba.setHopCooldownTicks(80);
        paraGoomba.motionUpdate();
        final double startX = paraGoomba.getPosition().x();

        // Execute
        paraGoomba.motionUpdate();

        // Verify
        assertThat(paraGoomba.isGrounded()).as("Still walking on the ramp").isTrue();
        assertThat(paraGoomba.getPosition().x() - startX).isCloseTo(8 / 16.0, within(TOLERANCE));
    }

    @Test
    @DisplayName("Falling onto the flat ground beside a ramp, a Goomba lands only once its feet reach the ground")
    void aFallingGoombaIsNotPulledDownOntoTheGround() {
        // Prepare - over the flat top next to the gentle ramp, falling, its feet 1.5 px above the ground
        final Goomba goomba = goombaOn(gentleHill, 14, true);
        final double startY = goomba.getPosition().y() - 1.5;
        goomba.setPosition(goomba.getPosition().withY(startY));
        goomba.setVelocity(new FixedPointVelocity(0, 4));
        goomba.setGrounded(false);

        // Execute
        goomba.motionUpdate();

        // Verify
        assertThat(goomba.isGrounded()).as("Still in the air").isFalse();
        assertThat(goomba.getPosition().y()).as("Moved down by its velocity only").isCloseTo(startY + 0.25,
            within(TOLERANCE));
    }

    @Test
    @DisplayName("Landing, a Goomba keeps how far to follow the ground: 1 px down a ramp, 1 up one, none on the flat")
    void landingKeepsHowFarToFollowTheRamp() {
        // Prepare
        final Goomba downhill = goombaOn(steepHill, 16, true);
        final Goomba uphill = goombaOn(steepHill, 11, true);
        final Goomba flat = goombaOn(steepHill, 5, true);

        // Execute
        settle(downhill, uphill, flat);

        // Verify
        assertThat(downhill.isGrounded()).isTrue();
        assertThat(downhill.getSlopeFollowPixels()).as("Down the ramp").isEqualTo(1);
        assertThat(uphill.isGrounded()).isTrue();
        assertThat(uphill.getSlopeFollowPixels()).as("Up the ramp").isEqualTo(-1);
        assertThat(flat.isGrounded()).isTrue();
        assertThat(flat.getSlopeFollowPixels()).as("On the flat").isZero();
    }

    @Test
    @DisplayName("Falling without touching the ground, a Goomba is moved by the ramp it last landed on, once")
    void aFallingGoombaFollowsTheRampItLastLandedOnOnce() {
        // Prepare - high above the hill, falling, having last landed walking down a ramp
        final Goomba goomba = goombaOn(steepHill, 16, true);
        goomba.setPosition(goomba.getPosition().withY(0));
        goomba.setVelocity(new FixedPointVelocity(8, 4));
        goomba.setSlopeFollowPixels(1);
        final PixelPosition proposed = goomba.getPosition().steppedY(goomba.getVelocity());

        // Execute & Verify
        assertThat(goomba.followSlope(proposed).y()).as("Moved down 1 px").isCloseTo(proposed.y() + 1,
            within(TOLERANCE));
        assertThat(goomba.followSlope(proposed).y()).as("Only once").isCloseTo(proposed.y(), within(TOLERANCE));

        // Execute & Verify - rising, it keeps it for later
        goomba.setSlopeFollowPixels(1);
        goomba.setVelocity(new FixedPointVelocity(8, -4));
        assertThat(goomba.followSlope(proposed).y()).as("Not while rising").isCloseTo(proposed.y(),
            within(TOLERANCE));
        assertThat(goomba.getSlopeFollowPixels()).isEqualTo(1);
    }

    @Test
    @DisplayName("Up a gentle slope a red Koopa Troopa walks at 8/16 px a frame, as on the flat, a green one at 6/16")
    void aRedKoopaTroopaWalksUphillAtItsFlatSpeed() {
        // Prepare
        final KoopaTroopa red = troopaOn(gentleHill, 11, RED);
        final KoopaTroopa green = troopaOn(gentleHill, 11, GREEN);
        red.motionUpdate();
        green.motionUpdate();
        final double redX = red.getPosition().x();
        final double greenX = green.getPosition().x();

        // Execute
        red.motionUpdate();
        green.motionUpdate();

        // Verify
        assertThat(red.isGrounded()).as("Red still on the ramp").isTrue();
        assertThat(red.getPosition().x() - redX).as("Red").isCloseTo(8 / 16.0, within(TOLERANCE));
        assertThat(green.isGrounded()).as("Green still on the ramp").isTrue();
        assertThat(green.getPosition().x() - greenX).as("Green").isCloseTo(6 / 16.0, within(TOLERANCE));
    }

    @Test
    @DisplayName("A Goomba walking into a solid step with a ramp on top turns back at either side")
    void aGoombaTurnsBackAtAStepUnderARamp() {
        // Prepare
        final Goomba fromTheLeft = goombaOn(stepUnderAHill, 8, true);
        final Goomba fromTheRight = goombaOn(stepUnderAHill, 19, false);

        // Execute
        for (int frame = 0; frame < 120; frame++) {
            fromTheLeft.motionUpdate();
            fromTheRight.motionUpdate();
        }

        // Verify
        assertThat(fromTheLeft.isFacingRight()).as("Turned back from the left side").isFalse();
        assertThat(fromTheLeft.getPosition().x() + BODY_SIZE).isLessThanOrEqualTo(12.0 * TILE_SPRITE_SIZE);
        assertThat(fromTheRight.isFacingRight()).as("Turned back from the right side").isTrue();
        assertThat(fromTheRight.getPosition().x()).isGreaterThanOrEqualTo(16.0 * TILE_SPRITE_SIZE);
    }

    @Test
    @DisplayName("A Goomba walks on under a ceiling ramp that reaches down to its body: a ceiling ramp is not a wall")
    void aCeilingRampIsNotAWallToAGoomba() {
        // Prepare
        final Goomba goomba = goombaOn(lowCeilingRamp, 8, true);

        // Execute
        for (int frame = 0; frame < 120; frame++) {
            goomba.motionUpdate();
        }

        // Verify
        assertThat(goomba.isFacingRight()).as("Never turned back").isTrue();
        assertThat(goomba.getPosition().x()).as("Walked past it").isGreaterThan(11.0 * TILE_SPRITE_SIZE);
    }

    @Test
    @DisplayName("Walking up and down a steep hill, a Goomba is drawn rising and falling as far as it moves")
    void aGoombaIsDrawnGlidingOnASteepHill() {
        // Prepare - the ramps' centre columns: up 160 to 207, down 240 to 287
        final Goomba goomba = goombaOn(steepHill, 7, true);
        int framesOnTheRamps = 0;

        // Execute & Verify
        for (int frame = 0; frame < 600; frame++) {
            final double previousCentreX = goomba.getPosition().x() + BODY_SIZE / 2.0;
            final double previousDrawY = drawY(goomba);
            goomba.motionUpdate();
            final double centreX = goomba.getPosition().x() + BODY_SIZE / 2.0;
            final boolean goingUp = previousCentreX >= 160 && centreX < 207;
            final boolean goingDown = previousCentreX >= 240 && centreX < 287;
            if (goingUp || goingDown) {
                framesOnTheRamps++;
                assertThat(drawY(goomba) - previousDrawY)
                    .as("Frame %d: drawn drop at x %s", frame, goomba.getPosition().x())
                    .isCloseTo(goingUp ? previousCentreX - centreX : centreX - previousCentreX, within(TOLERANCE));
            }
        }
        assertThat(framesOnTheRamps).as("Walked both ramps").isGreaterThan(150);
    }

    @Test
    @DisplayName("Walking up a gentle hill, a Goomba is drawn rising half as far as it moves, across both ramp tiles")
    void aGoombaIsDrawnGlidingUpAGentleHill() {
        // Prepare - the ramps' centre columns: 160 to 224
        final Goomba goomba = goombaOn(gentleHill, 7, true);
        int framesOnTheRamps = 0;

        // Execute & Verify
        for (int frame = 0; frame < 300; frame++) {
            final double previousCentreX = goomba.getPosition().x() + BODY_SIZE / 2.0;
            final double previousDrawY = drawY(goomba);
            goomba.motionUpdate();
            final double centreX = goomba.getPosition().x() + BODY_SIZE / 2.0;
            if (previousCentreX >= 160 && centreX < 224) {
                framesOnTheRamps++;
                assertThat(previousDrawY - drawY(goomba))
                    .as("Frame %d: drawn rise at x %s", frame, goomba.getPosition().x())
                    .isCloseTo((centreX - previousCentreX) / 2, within(TOLERANCE));
            }
        }
        assertThat(framesOnTheRamps).as("Walked the ramps").isGreaterThan(100);
    }

    @Test
    @DisplayName("Off the ramps, nothing is drawn off its position")
    void noDrawOffsetOnTheFlat() {
        // Prepare
        final Goomba goomba = goombaOn(steepHill, 3, true);

        // Execute
        goomba.motionUpdate();

        // Verify
        assertThat(goomba.slopeDrawOffsetPixels(goomba.getPosition())).isZero();
    }

    @Test
    @DisplayName("A red Koopa Troopa walks down a slope instead of turning back at its top")
    void aRedKoopaTroopaWalksDownASlope() {
        // Prepare - on the plateau, heading for the way down
        final KoopaTroopa troopa = new KoopaTroopa(engineFor(steepHill), of(14, 7));
        troopa.init();
        troopa.configure(new LevelObjectData(Map.of(MODE_ATTRIBUTE, RED.name())));
        troopa.setFacingRight(true);

        // Execute & Verify
        for (int frame = 0; frame < 160; frame++) {
            troopa.motionUpdate();
            assertOnTheSurface(troopa, steepHill, frame);
        }
        assertThat(troopa.isFacingRight()).as("Never turned back").isTrue();
        assertThat(troopa.getPosition().x()).as("Down on the flat").isGreaterThan(17 * TILE_SPRITE_SIZE);
    }

    @Test
    @DisplayName("A kicked shell rolls up and over a steep hill on its surface")
    void aKickedShellRollsOverASteepHill() {
        // Prepare
        final KoopaTroopa troopa = new KoopaTroopa(engineFor(steepHill), of(7, FLOOR_ROW - 1));
        troopa.init();
        troopa.enterShell();
        troopa.onKicked(kickingPlayer(), true);
        assertThat(troopa.getState()).isEqualTo(KICKED);

        // Execute & Verify
        for (int frame = 0; frame < 100; frame++) {
            troopa.motionUpdate();
            assertOnTheSurface(troopa, steepHill, frame);
        }
        assertThat(troopa.getPosition().x()).as("Over the hill").isGreaterThan(18 * TILE_SPRITE_SIZE);
    }

    // -------------------------------------------------------------------------
    // Fixtures
    // -------------------------------------------------------------------------

    private void assertOnTheSurface(
        final GroundWalkingEnemy enemy,
        final SlopeTerrain terrain,
        final int frame
    ) {
        final int centreX = (int) Math.floor(enemy.getPosition().x() + BODY_SIZE / 2.0);
        assertThat(enemy.getPosition().y() + BODY_SIZE)
            .as("Frame %d: feet on the surface at x %s", frame, enemy.getPosition().x())
            .isCloseTo(terrain.surfaceYAt(centreX), within(TOLERANCE));
    }

    private double drawY(final Goomba goomba) {
        return goomba.getPosition().y() + goomba.slopeDrawOffsetPixels(goomba.getPosition());
    }

    private void settle(final Goomba... goombas) {
        for (final Goomba goomba : goombas) {
            goomba.motionUpdate();
        }
    }

    private Goomba goombaOn(
        final SlopeTerrain terrain,
        final int column,
        final boolean facingRight
    ) {
        final Goomba goomba = new Goomba(engineFor(terrain), of(column, 0));
        goomba.init();
        goomba.setPosition(goomba.getPosition().withY(terrain.surfaceYAt(column * TILE_SPRITE_SIZE + 8) - BODY_SIZE));
        goomba.setFacingRight(facingRight);
        return goomba;
    }

    private KoopaTroopa troopaOn(
        final SlopeTerrain terrain,
        final int column,
        final KoopaTroopaMode mode
    ) {
        final KoopaTroopa troopa = new KoopaTroopa(engineFor(terrain), of(column, 0));
        troopa.init();
        troopa.configure(new LevelObjectData(Map.of(MODE_ATTRIBUTE, mode.name())));
        troopa.setPosition(troopa.getPosition().withY(terrain.surfaceYAt(column * TILE_SPRITE_SIZE + 8) - BODY_SIZE));
        troopa.setFacingRight(true);
        return troopa;
    }

    private GameEngine engineFor(final SlopeTerrain terrain) {
        final LevelScene levelScene = mock(LevelScene.class);
        when(levelScene.getDimensions()).thenReturn(new LevelSceneDimensions(terrain.columns(), terrain.rowCount()));
        gameEngine = mock(GameEngine.class);
        when(gameEngine.getSoundPlayer()).thenAnswer(invocation -> StaticBeanFactory.getBean(SoundPlayer.class));
        when(gameEngine.getLevelScene()).thenReturn(levelScene);
        when(gameEngine.getCollisionGrid()).thenReturn(terrain.toGrid(gameEngine));
        return gameEngine;
    }

    private LevelScenePlayer kickingPlayer() {
        final PlayerPosition position = new PlayerPosition();
        position.setX(6 * TILE_SPRITE_SIZE);
        final LevelScenePlayer player = mock(LevelScenePlayer.class);
        when(player.getPosition()).thenReturn(position);
        when(player.getRuntimeState()).thenReturn(new PlayerRuntimeState());
        return player;
    }
}
