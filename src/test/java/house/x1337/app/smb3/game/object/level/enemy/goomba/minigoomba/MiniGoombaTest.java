package house.x1337.app.smb3.game.object.level.enemy.goomba.minigoomba;

import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.engine.LevelFrameCounter;
import house.x1337.app.smb3.game.object.level.enemy.goomba.minigoomba.animator.MiniGoombaAnimator;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.model.game.motion.PixelPosition;
import house.x1337.app.smb3.model.game.player.PlayerPosition;
import house.x1337.app.smb3.model.game.player.PlayerRuntimeState;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import static house.x1337.app.smb3.enumeration.PlayerVisibility.FOREGROUND;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doCallRealMethod;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

/**
 * A mini-goomba sways down, clings to the player, orbits them and is shaken off. See kb/mini-goomba.md.
 */
class MiniGoombaTest {
    private static final int PLAYER_X = 100;
    private static final int PLAYER_Y = 64;

    private MockedStatic<StaticBeanFactory> staticBeanFactory;
    private LevelFrameCounter frameCounter;
    private GameEngine gameEngine;

    @BeforeEach
    void prepare() {
        frameCounter = new LevelFrameCounter();
        gameEngine = mock(GameEngine.class);
        when(gameEngine.getLevelFrameCounter()).thenReturn(frameCounter);
        staticBeanFactory = mockStatic(StaticBeanFactory.class);
        staticBeanFactory
            .when(() -> StaticBeanFactory.getBean(MiniGoombaAnimator.class))
            .thenReturn(new MiniGoombaAnimator());
    }

    @AfterEach
    void tearDown() {
        staticBeanFactory.close();
    }

    @Test
    @DisplayName("Falling it speeds up to 1 px a frame and sways from side to side by 1 a frame up to 16")
    void fallingSpeedsUpAndSways() {
        // Prepare
        final MiniGoomba miniGoomba = miniGoombaAt(50, 10);

        // Execute
        tick(miniGoomba, 16);

        // Verify
        assertThat(miniGoomba.getVelocity().y()).as("Fall speed, capped at 16").isEqualTo(16);
        assertThat(miniGoomba.getVelocity().x()).as("Swung all the way to the right").isEqualTo(16);

        // Execute - the next 32 ticks swing it all the way to the left
        tick(miniGoomba, 32);

        // Verify
        assertThat(miniGoomba.getVelocity().x()).as("Swung all the way to the left").isEqualTo(-16);
        assertThat(miniGoomba.getVelocity().y()).as("Still falling at the cap").isEqualTo(16);
    }

    @Test
    @DisplayName("It is drawn mirrored for 8 ticks out of every 16")
    void itIsMirroredForEightTicksOfSixteen() {
        // Prepare
        final MiniGoomba miniGoomba = miniGoombaAt(50, 10);

        // Execute & Verify
        for (int tick = 1; tick <= 32; tick++) {
            miniGoomba.advance(frameCounter.getTicks());
            assertThat(miniGoomba.isFlippedHorizontally())
                .as("Tick " + tick)
                .isEqualTo((tick & 8) != 0);
        }
    }

    @Test
    @DisplayName("The player's body window catches it, a little lower for a small player")
    void theBodyWindowCatchesIt() {
        // Prepare - a large player: Y window is [top + 2, top + 24), X window [left - 6, left + 10)
        final LevelScenePlayer large = player(false, false);
        final MiniGoomba inside = miniGoombaAt(PLAYER_X - 6, PLAYER_Y + 2);
        final MiniGoomba tooHigh = miniGoombaAt(PLAYER_X - 6, PLAYER_Y + 1);
        final MiniGoomba tooLow = miniGoombaAt(PLAYER_X - 6, PLAYER_Y + 24);
        final MiniGoomba tooFarLeft = miniGoombaAt(PLAYER_X - 7, PLAYER_Y + 2);
        final MiniGoomba tooFarRight = miniGoombaAt(PLAYER_X + 10, PLAYER_Y + 2);

        // Execute & Verify
        assertThat(inside.overlaps(large)).as("Inside").isTrue();
        assertThat(tooHigh.overlaps(large)).as("A pixel too high").isFalse();
        assertThat(tooLow.overlaps(large)).as("A pixel too low").isFalse();
        assertThat(tooFarLeft.overlaps(large)).as("A pixel too far left").isFalse();
        assertThat(tooFarRight.overlaps(large)).as("A pixel too far right").isFalse();

        // Prepare - a small player: Y window [top + 10, top + 26)
        final LevelScenePlayer small = player(true, false);
        final MiniGoomba aboveTheSmallOne = miniGoombaAt(PLAYER_X, PLAYER_Y + 9);
        final MiniGoomba onTheSmallOne = miniGoombaAt(PLAYER_X, PLAYER_Y + 10);

        // Execute & Verify
        assertThat(aboveTheSmallOne.overlaps(small)).as("Above a small player").isFalse();
        assertThat(onTheSmallOne.overlaps(small)).as("On a small player").isTrue();
    }

    @Test
    @DisplayName("Clinging, it orbits the player on two triangle waves, 3 px left of them")
    void clingingItOrbitsThePlayer() {
        // Prepare
        final LevelScenePlayer player = player(false, false);
        final MiniGoomba miniGoomba = clingingMiniGoomba(player, 0);

        // Execute - the first tick of the orbit
        miniGoomba.advance(frameCounter.getTicks());

        // Verify - X wave at 1, Y wave at 0
        assertThat(miniGoomba.getPosition().x()).as("X").isEqualTo(PLAYER_X + 1 - 3);
        assertThat(miniGoomba.getPosition().y()).as("Y").isEqualTo(PLAYER_Y);

        // Execute - 16 ticks on the X wave is at its peak of 16, and 4 ticks per Y step
        tick(miniGoomba, 15);

        // Verify
        assertThat(miniGoomba.getPosition().x()).as("X at the peak").isEqualTo(PLAYER_X + 16 - 3);
        assertThat(miniGoomba.getPosition().y()).as("Y 4 steps in").isEqualTo(PLAYER_Y + 4);

        // Execute - and it comes back down the other side
        tick(miniGoomba, 16);

        // Verify
        assertThat(miniGoomba.getPosition().x()).as("X back at the start").isEqualTo(PLAYER_X - 3);
    }

    @Test
    @DisplayName("Clinging to a small or ducking player it rides lower, half as far")
    void clingingToASmallPlayerRidesLower() {
        // Prepare
        final LevelScenePlayer small = player(true, false);
        final LevelScenePlayer ducking = player(false, true);
        final MiniGoomba onTheSmallOne = clingingMiniGoomba(small, 0);
        final MiniGoomba onTheDuckingOne = clingingMiniGoomba(ducking, 0);

        // Execute - 16 ticks puts the Y wave at 4, which halves to 2
        tick(onTheSmallOne, 16);
        tick(onTheDuckingOne, 16);

        // Verify
        assertThat(onTheSmallOne.getPosition().y()).as("Small").isEqualTo(PLAYER_Y + 8 + 2);
        assertThat(onTheDuckingOne.getPosition().y()).as("Ducking").isEqualTo(PLAYER_Y + 8 + 2);
    }

    @Test
    @DisplayName("It passes in front of the player for 16 ticks and behind for 16, out of step with its neighbour")
    void itPassesInFrontAndBehind() {
        // Prepare
        final LevelScenePlayer player = player(false, false);
        final MiniGoomba first = clingingMiniGoomba(player, 0);
        final MiniGoomba second = clingingMiniGoomba(player, 1);

        // Execute & Verify
        for (int tick = 0; tick < 64; tick++) {
            assertThat(first.isInFrontOfHost()).as("First at " + tick).isEqualTo((tick / 16) % 2 == 0);
            assertThat(second.isInFrontOfHost()).as("Second at " + tick).isEqualTo((tick / 16) % 2 == 1);
            first.advance(frameCounter.getTicks());
            second.advance(frameCounter.getTicks());
        }
    }

    @Test
    @DisplayName("Five jumps or tail attacks in quick succession shake it off, four do not")
    void fiveShakesShakeItOff() {
        // Prepare
        final LevelScenePlayer player = player(false, false);
        final MiniGoomba miniGoomba = clingingMiniGoomba(player, 0);

        // Execute & Verify - four presses, one tick apart, leave it holding on
        for (int press = 1; press <= 4; press++) {
            player.getRuntimeState().registerShakeInput();
            frameCounter.tick();
            miniGoomba.advance(frameCounter.getTicks());
            assertThat(miniGoomba.isClinging()).as("After press " + press).isTrue();
        }

        // Execute - the fifth
        player.getRuntimeState().registerShakeInput();
        frameCounter.tick();
        miniGoomba.advance(frameCounter.getTicks());

        // Verify
        assertThat(miniGoomba.isDead()).as("Shaken off").isTrue();
        assertThat(miniGoomba.getHost()).as("No longer attached").isNull();
        assertThat(miniGoomba.isFlippedVertically()).as("Upside down").isTrue();
    }

    @Test
    @DisplayName("It takes a firmer hold every 16 ticks, so slow presses never shake it off")
    void itRegainsItsHoldEverySixteenTicks() {
        // Prepare
        final LevelScenePlayer player = player(false, false);
        final MiniGoomba miniGoomba = clingingMiniGoomba(player, 0);

        // Execute & Verify - a press every 16 ticks is cancelled out by the hold it regains
        for (int press = 0; press < 20; press++) {
            player.getRuntimeState().registerShakeInput();
            for (int tick = 0; tick < 16; tick++) {
                frameCounter.tick();
                miniGoomba.advance(frameCounter.getTicks());
            }
            assertThat(miniGoomba.isClinging()).as("After press " + press).isTrue();
        }
    }

    @Test
    @DisplayName("A mini-goomba thrown off is thrown up at 2 px a frame and 8 sideways, then falls under gravity of 2")
    void aShakenOffOneTumbles() {
        // Prepare
        final MiniGoomba miniGoomba = miniGoombaAt(50, 10);

        // Execute
        miniGoomba.shakeOff();

        // Verify
        assertThat(miniGoomba.getVelocity().y()).as("Thrown up").isEqualTo(-32);
        assertThat(Math.abs(miniGoomba.getVelocity().x())).as("Thrown sideways").isEqualTo(8);

        // Execute
        miniGoomba.advance(frameCounter.getTicks());

        // Verify
        assertThat(miniGoomba.getPosition().y()).as("Moved up by its throw").isEqualTo(10 - 2);
        assertThat(miniGoomba.getVelocity().y()).as("Gravity of 2").isEqualTo(-30);
    }

    @Test
    @DisplayName("A tumbling mini-goomba's fall speed stops growing at 110")
    void aTumblingOneHasAFallLimit() {
        // Prepare
        final MiniGoomba miniGoomba = miniGoombaAt(50, 10);
        miniGoomba.shakeOff();

        // Execute
        tick(miniGoomba, 200);

        // Verify
        assertThat(miniGoomba.getVelocity().y()).isBetween(110, 111);
    }

    private MiniGoomba miniGoombaAt(final int x, final int y) {
        final MiniGoomba miniGoomba = new MiniGoomba(gameEngine);
        miniGoomba.setPosition(new PixelPosition(x, y));
        return miniGoomba;
    }

    private MiniGoomba clingingMiniGoomba(
        final LevelScenePlayer player,
        final int ringIndex
    ) {
        final MiniGoomba miniGoomba = miniGoombaAt(PLAYER_X, PLAYER_Y);
        miniGoomba.clingTo(player, ringIndex);
        return miniGoomba;
    }

    private void tick(final MiniGoomba miniGoomba, final int ticks) {
        for (int tick = 0; tick < ticks; tick++) {
            miniGoomba.advance(frameCounter.getTicks());
        }
    }

    private LevelScenePlayer player(final boolean small, final boolean ducking) {
        final PlayerPosition position = new PlayerPosition();
        position.setX(PLAYER_X);
        position.setY(PLAYER_Y);
        final PlayerRuntimeState runtimeState = new PlayerRuntimeState();
        if (ducking) {
            runtimeState.duck();
        }
        final LevelScenePlayer player = mock(LevelScenePlayer.class);
        when(player.getPosition()).thenReturn(position);
        when(player.getRuntimeState()).thenReturn(runtimeState);
        when(player.isSmall()).thenReturn(small);
        doCallRealMethod().when(player).isCompact();
        when(player.getVisibility()).thenReturn(FOREGROUND);
        return player;
    }
}
