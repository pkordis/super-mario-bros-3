package house.x1337.app.smb3.game.object.level.enemy.buzzybeetle;

import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.game.collision.StaticEnvironmentCollisionGrid;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.engine.LevelFrameCounter;
import house.x1337.app.smb3.game.level.scene.LevelScene;
import house.x1337.app.smb3.game.object.level.effect.TailAttackFlashMotionManager;
import house.x1337.app.smb3.game.object.level.enemy.buzzybeetle.animator.BuzzyBeetleAnimator;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.game.sound.SoundPlayer;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.LevelSceneDimensions;
import house.x1337.app.smb3.model.game.WorldOffset;
import house.x1337.app.smb3.model.game.player.PlayerPosition;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

import static house.x1337.app.smb3.GameConstants.PIXELS_TO_GAME_UNITS;
import static house.x1337.app.smb3.GameConstants.TILE_SIZE_GAME_UNITS;
import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.GameConstants.Z_DEPTH_ENEMY;
import static house.x1337.app.smb3.enumeration.Reward.SCORE_100;
import static house.x1337.app.smb3.enumeration.Reward.SCORE_200;
import static house.x1337.app.smb3.enumeration.enemy.ShellBearingEnemyState.KICKED;
import static house.x1337.app.smb3.enumeration.enemy.ShellBearingEnemyState.KILLED;
import static house.x1337.app.smb3.enumeration.enemy.ShellBearingEnemyState.NORMAL;
import static house.x1337.app.smb3.enumeration.enemy.ShellBearingEnemyState.SHELLED;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static java.lang.Math.abs;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

/**
 * The Buzzy Beetle on the ground and on a ceiling. The scene has a floor on row 8 and a ceiling on row 2 from column 4
 * to column 15; a Buzzy Beetle placed on row 3 under it hangs from it, one placed on row 7 walks on the floor.
 */
class BuzzyBeetleTest {
    private static final double TOLERANCE = 1e-9;
    private static final int COLUMNS = 24;
    private static final int ROWS = 10;
    private static final int WALK_FRAME_COUNT = 2;
    private static final int FLOOR_ROW = 8;
    private static final int WALK_ROW = FLOOR_ROW - 1;
    private static final int CEILING_ROW = 2;
    private static final int HANG_ROW = CEILING_ROW + 1;
    private static final int CEILING_FIRST_COLUMN = 4;
    private static final int CEILING_LAST_COLUMN = 15;
    private static final double HANGING_PIXEL_Y = HANG_ROW * (double) TILE_SPRITE_SIZE - 1;
    private static final double WALK_ROW_PIXEL_Y = WALK_ROW * (double) TILE_SPRITE_SIZE;

    private MockedStatic<StaticBeanFactory> staticBeanFactory;
    private StaticEnvironmentCollisionGrid collisionGrid;
    private GameEngine gameEngine;
    private LevelFrameCounter frameCounter;
    private boolean[][] solids;
    private Set<Coordinates> bumpedBlockCells;

    @BeforeEach
    void prepare() {
        solids = new boolean[ROWS][COLUMNS];
        for (int column = 0; column < COLUMNS; column++) {
            solids[FLOOR_ROW][column] = true;
        }
        for (int column = CEILING_FIRST_COLUMN; column <= CEILING_LAST_COLUMN; column++) {
            solids[CEILING_ROW][column] = true;
        }
        bumpedBlockCells = new HashSet<>();
        frameCounter = new LevelFrameCounter();

        collisionGrid = mock(StaticEnvironmentCollisionGrid.class);
        when(collisionGrid.isGroundSolidTile(any())).thenAnswer(invocation -> isSolid(invocation.getArgument(0)));
        when(collisionGrid.isWallOrCeilingSolidTile(any()))
            .thenAnswer(invocation -> isSolid(invocation.getArgument(0)));
        when(collisionGrid.findClosestPlayerTo(anyDouble(), anyDouble())).thenReturn(Optional.empty());
        when(collisionGrid.isBlockBumpActiveAt(any()))
            .thenAnswer(invocation -> bumpedBlockCells.contains(invocation.<Coordinates>getArgument(0)));

        final LevelScene levelScene = mock(LevelScene.class);
        when(levelScene.getDimensions()).thenReturn(new LevelSceneDimensions(COLUMNS, ROWS));

        gameEngine = mock(GameEngine.class);
        when(gameEngine.getSoundPlayer()).thenAnswer(invocation -> StaticBeanFactory.getBean(SoundPlayer.class));
        when(gameEngine.getLevelScene()).thenReturn(levelScene);
        when(gameEngine.getCollisionGrid()).thenReturn(collisionGrid);
        when(gameEngine.getLevelFrameCounter()).thenReturn(frameCounter);

        final BuzzyBeetleAnimator animator = mock(BuzzyBeetleAnimator.class);
        when(animator.walkFrameCount(any())).thenReturn(WALK_FRAME_COUNT);
        staticBeanFactory = mockStatic(StaticBeanFactory.class);
        staticBeanFactory.when(() -> StaticBeanFactory.getBean(SoundPlayer.class)).thenReturn(mock(SoundPlayer.class));
        staticBeanFactory.when(() -> StaticBeanFactory.getBean(BuzzyBeetleAnimator.class)).thenReturn(animator);
        staticBeanFactory
            .when(() -> StaticBeanFactory.getBean(TailAttackFlashMotionManager.class))
            .thenReturn(mock(TailAttackFlashMotionManager.class));
    }

    @AfterEach
    void tearDown() {
        staticBeanFactory.close();
    }

    // -------------------------------------------------------------------------
    // On the ground
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("On the ground it walks at half a pixel per frame and bumps off other objects")
    void walksOnTheGround() {
        // Prepare
        final BuzzyBeetle buzzyBeetle = placedAt(6, WALK_ROW);
        final double startX = buzzyBeetle.getPosition().x();

        // Execute
        tick(buzzyBeetle, 16);

        // Verify
        assertThat(buzzyBeetle.isCeilingWalking()).as("Air above it: a ground walker").isFalse();
        assertThat(buzzyBeetle.getPosition().x()).isCloseTo(startX - 8.0, within(TOLERANCE));
        assertThat(buzzyBeetle.getPosition().y()).isCloseTo(WALK_ROW_PIXEL_Y, within(TOLERANCE));
        assertThat(buzzyBeetle.isGrounded()).isTrue();
        assertThat(buzzyBeetle.bouncesOffOtherObjects()).isTrue();
        assertThat(buzzyBeetle.isWalkingUpsideDown()).isFalse();
    }

    @Test
    @DisplayName("On the ground it walks off a ledge rather than turning back")
    void walksOffLedges() {
        // Prepare - the floor ends right of column 3
        for (int column = 0; column <= 3; column++) {
            solids[FLOOR_ROW][column] = false;
        }
        final BuzzyBeetle buzzyBeetle = placedAt(4, WALK_ROW);

        // Execute - 24 frames is 12 px, past the ledge for its centre
        tick(buzzyBeetle, 24);

        // Verify
        assertThat(buzzyBeetle.isFacingRight()).as("Still walking left").isFalse();
        assertThat(buzzyBeetle.isGrounded()).as("Over the pit and falling").isFalse();
    }

    @Test
    @DisplayName("A stomp on the ground puts it in its shell, the right way up")
    void stompShellsIt() {
        // Prepare
        final BuzzyBeetle buzzyBeetle = placedAt(6, WALK_ROW);

        // Execute
        buzzyBeetle.onCollisionFromAbove(player(6 * TILE_SPRITE_SIZE));

        // Verify
        assertThat(buzzyBeetle.getState()).isEqualTo(SHELLED);
        assertThat(buzzyBeetle.isUpsideDown()).isFalse();
        assertThat(buzzyBeetle.getPendingScoreReward()).isEqualTo(SCORE_200);
    }

    @Test
    @DisplayName("Fireballs never hurt it, walking, in its shell or on a ceiling")
    void isFireImmune() {
        // Prepare
        final BuzzyBeetle walker = placedAt(6, WALK_ROW);
        final BuzzyBeetle shelled = placedAt(8, WALK_ROW);
        shelled.enterShell();
        final BuzzyBeetle hanging = placedAt(6, HANG_ROW);

        // Execute & Verify
        assertThat(walker.isFireImmune()).isTrue();
        assertThat(shelled.isFireImmune()).isTrue();
        assertThat(hanging.isFireImmune()).isTrue();
    }

    // -------------------------------------------------------------------------
    // On a ceiling
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("Placed right under a solid tile it hangs from it, upside down and a pixel up into it")
    void hangsFromTheCeilingAboveIt() {
        // Prepare & Execute
        final BuzzyBeetle buzzyBeetle = placedAt(6, HANG_ROW);

        // Verify
        assertThat(buzzyBeetle.isCeilingWalking()).isTrue();
        assertThat(buzzyBeetle.isWalkingUpsideDown()).isTrue();
        assertThat(buzzyBeetle.isUpsideDown()).isTrue();
        assertThat(buzzyBeetle.getPosition().y()).isCloseTo(HANGING_PIXEL_Y, within(TOLERANCE));
        assertThat(buzzyBeetle.bouncesOffOtherObjects()).as("It passes through other enemies").isFalse();
    }

    @Test
    @DisplayName("On a ceiling it walks at half a pixel per frame without falling")
    void walksOnTheCeiling() {
        // Prepare
        final BuzzyBeetle buzzyBeetle = placedAt(8, HANG_ROW);
        final double startX = buzzyBeetle.getPosition().x();

        // Execute
        tick(buzzyBeetle, 16);

        // Verify
        assertThat(buzzyBeetle.getState()).isEqualTo(NORMAL);
        assertThat(buzzyBeetle.isCeilingWalking()).isTrue();
        assertThat(buzzyBeetle.getPosition().x()).isCloseTo(startX - 8.0, within(TOLERANCE));
        assertThat(buzzyBeetle.getPosition().y()).isCloseTo(HANGING_PIXEL_Y, within(TOLERANCE));
    }

    @Test
    @DisplayName("On a ceiling its two frames alternate every 8 frames of the level")
    void ceilingWalkFramesFollowTheLevelClock() {
        // Prepare
        final BuzzyBeetle buzzyBeetle = placedAt(8, HANG_ROW);

        // Execute & Verify
        for (int frame = 0; frame < 32; frame++) {
            buzzyBeetle.motionUpdate();
            assertThat(buzzyBeetle.getWalkFrameIndex())
                .as("Level frame %d", frameCounter.getTicks())
                .isEqualTo((frameCounter.getTicks() & 8) == 0 ? 0 : 1);
            frameCounter.tick();
        }
    }

    @Test
    @DisplayName("On a ceiling it turns around at a wall")
    void turnsAtAWallOnTheCeiling() {
        // Prepare - a wall on column 5, under the ceiling
        solids[HANG_ROW][5] = true;
        final BuzzyBeetle buzzyBeetle = placedAt(7, HANG_ROW);

        // Execute - 40 frames is 20 px, more than the 16 px to the wall
        tick(buzzyBeetle, 40);

        // Verify
        assertThat(buzzyBeetle.isFacingRight()).isTrue();
        assertThat(buzzyBeetle.isCeilingWalking()).isTrue();
        assertThat(buzzyBeetle.getPosition().x()).isGreaterThanOrEqualTo(6 * (double) TILE_SPRITE_SIZE);
    }

    @Test
    @DisplayName("On a ceiling it turns back where the ceiling ends instead of dropping")
    void turnsBackAtTheCeilingsEnd() {
        // Prepare
        final BuzzyBeetle buzzyBeetle = placedAt(CEILING_FIRST_COLUMN, HANG_ROW);

        // Execute - long enough to walk its centre past the ceiling's left end
        tick(buzzyBeetle, 40);

        // Verify
        assertThat(buzzyBeetle.isCeilingWalking()).isTrue();
        assertThat(buzzyBeetle.isFacingRight()).as("Turned back toward the ceiling").isTrue();
        assertThat(buzzyBeetle.getPosition().x() + TILE_SPRITE_SIZE / 2.0)
            .as("Its centre stays under the ceiling")
            .isGreaterThanOrEqualTo(CEILING_FIRST_COLUMN * (double) TILE_SPRITE_SIZE - 1);
    }

    @Test
    @DisplayName("On a ceiling with no ceiling either way any more, it drops on the second frame")
    void dropsWhenTheCeilingIsGone() {
        // Prepare
        final BuzzyBeetle buzzyBeetle = placedAt(8, HANG_ROW);
        tick(buzzyBeetle, 1);
        solids[CEILING_ROW][8] = false;

        // Execute & Verify
        tick(buzzyBeetle, 1);
        assertThat(buzzyBeetle.isCeilingWalking()).as("The first frame without a ceiling turns it").isTrue();

        tick(buzzyBeetle, 1);
        assertThat(buzzyBeetle.getState()).as("The second one drops it").isEqualTo(KICKED);
    }

    @Test
    @DisplayName("It drops when the player is from 48 pixels left of it to 47 pixels right of it, at any height")
    void dropsWithinTheHorizontalRange() {
        // Execute & Verify
        assertThat(dropsWithPlayerAt(-49)).isFalse();
        assertThat(dropsWithPlayerAt(-48)).isTrue();
        assertThat(dropsWithPlayerAt(47)).isTrue();
        assertThat(dropsWithPlayerAt(48)).isFalse();
    }

    @Test
    @DisplayName("It drops as a kicked shell, upside down with no speed across, then lands and rolls toward the player")
    void dropsAndRollsTowardThePlayer() {
        // Prepare - the player two tiles to the right of it, on the floor
        final BuzzyBeetle buzzyBeetle = placedAt(8, HANG_ROW);
        givenClosestPlayer(player(10 * TILE_SPRITE_SIZE));

        // Execute & Verify
        tick(buzzyBeetle, 1);
        assertThat(buzzyBeetle.getState()).isEqualTo(KICKED);
        assertThat(buzzyBeetle.isCeilingWalking()).isFalse();
        assertThat(buzzyBeetle.isUpsideDown()).isTrue();
        assertThat(buzzyBeetle.getVelocity().x()).isZero();
        assertThat(buzzyBeetle.isKickedHazard()).as("Falling, it is a kicked shell").isTrue();
        assertThat(buzzyBeetle.canHurtPlayer()).isTrue();

        tick(buzzyBeetle, 40);
        assertThat(buzzyBeetle.getPosition().y()).isCloseTo(WALK_ROW_PIXEL_Y, within(1.0));
        assertThat(buzzyBeetle.getVelocity().x()).as("Launched toward the player on the right").isEqualTo(24);
        assertThat(buzzyBeetle.getState()).isEqualTo(KICKED);
    }

    @Test
    @DisplayName("A bump of the block it hangs from knocks it off dead, for 100 points")
    void aBumpedCeilingBlockKillsIt() {
        // Prepare
        final BuzzyBeetle buzzyBeetle = placedAt(8, HANG_ROW);
        bumpedBlockCells.add(of(8, CEILING_ROW));

        // Execute
        tick(buzzyBeetle, 1);

        // Verify
        assertThat(buzzyBeetle.getState()).as("Killed, not shelled").isEqualTo(KILLED);
        assertThat(buzzyBeetle.getPendingScoreReward()).isEqualTo(SCORE_100);
        assertThat(buzzyBeetle.isUpsideDown()).isTrue();
        assertThat(buzzyBeetle.getVelocity().y()).isEqualTo(-48);
        assertThat(abs(buzzyBeetle.getVelocity().x())).isEqualTo(8);
    }

    @Test
    @DisplayName("A block bumped beside the one it hangs from does nothing to it")
    void aBumpElsewhereLeavesIt() {
        // Prepare
        final BuzzyBeetle buzzyBeetle = placedAt(8, HANG_ROW);
        bumpedBlockCells.add(of(10, CEILING_ROW));

        // Execute
        tick(buzzyBeetle, 1);

        // Verify
        assertThat(buzzyBeetle.getState()).isEqualTo(NORMAL);
        assertThat(buzzyBeetle.isCeilingWalking()).isTrue();
    }

    @Test
    @DisplayName("Stomped on a ceiling it goes into its shell, still upside down, and falls")
    void stompOnTheCeilingShellsIt() {
        // Prepare
        final BuzzyBeetle buzzyBeetle = placedAt(8, HANG_ROW);

        // Execute
        buzzyBeetle.onCollisionFromAbove(player(8 * TILE_SPRITE_SIZE));
        tick(buzzyBeetle, 10);

        // Verify
        assertThat(buzzyBeetle.getState()).isEqualTo(SHELLED);
        assertThat(buzzyBeetle.isCeilingWalking()).isFalse();
        assertThat(buzzyBeetle.isUpsideDown()).isTrue();
        assertThat(buzzyBeetle.getPosition().y()).as("Falling away from the ceiling").isGreaterThan(HANGING_PIXEL_Y);
    }

    @Test
    @DisplayName("The tail kills it on a ceiling for 100 points, and shells it on the ground")
    void theTailKillsItOnlyOnTheCeiling() {
        // Prepare
        final BuzzyBeetle hanging = placedAt(8, HANG_ROW);
        final BuzzyBeetle walking = placedAt(8, WALK_ROW);

        // Execute
        hanging.onTailAttack(player(6 * TILE_SPRITE_SIZE));
        walking.onTailAttack(player(6 * TILE_SPRITE_SIZE));

        // Verify
        assertThat(hanging.getState()).isEqualTo(KILLED);
        assertThat(hanging.getPendingScoreReward()).isEqualTo(SCORE_100);
        assertThat(walking.getState()).isEqualTo(SHELLED);
    }

    @Test
    @DisplayName("A kicked shell kills it on a ceiling")
    void aKickedShellKillsItOnTheCeiling() {
        // Prepare
        final BuzzyBeetle buzzyBeetle = placedAt(8, HANG_ROW);

        // Execute
        buzzyBeetle.onStruckByKickedObject(16);
        tick(buzzyBeetle, 1);

        // Verify
        assertThat(buzzyBeetle.getState()).isEqualTo(KILLED);
        assertThat(buzzyBeetle.isCeilingWalking()).isFalse();
    }

    // -------------------------------------------------------------------------
    // Drawing
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("Its sprite is a single tile")
    void spriteIsOneTile() {
        // Prepare & Execute
        final BuzzyBeetle buzzyBeetle = placedAt(6, WALK_ROW);

        // Verify
        assertThat(buzzyBeetle.getSpriteDimensions().width()).isEqualTo(1.0f);
        assertThat(buzzyBeetle.getSpriteDimensions().height()).isEqualTo(1.0f);
    }

    @Test
    @DisplayName("On a ceiling the walker is lifted a tile, as the vertical flip turns it about its bottom edge")
    void ceilingWalkerIsLiftedATile() {
        // Prepare
        final BuzzyBeetle hanging = placedAt(8, HANG_ROW);
        final BuzzyBeetle walking = placedAt(8, WALK_ROW);
        final WorldOffset feetAnchor = WorldOffset.of(5f, 2f, Z_DEPTH_ENEMY);

        // Execute & Verify
        assertThat(hanging.spriteDrawOffset(feetAnchor).y()).isEqualTo(feetAnchor.y() + TILE_SIZE_GAME_UNITS);
        assertThat(walking.spriteDrawOffset(feetAnchor).y()).as("No bob, unlike the Koopa").isEqualTo(feetAnchor.y());
        tick(walking, 8);
        assertThat(walking.getWalkFrameIndex()).isEqualTo(1);
        assertThat(walking.spriteDrawOffset(feetAnchor).y()).isEqualTo(feetAnchor.y());
    }

    @Test
    @DisplayName("Its shell is drawn a pixel lower the right way up, and not when upside down")
    void uprightShellIsDrawnAPixelLower() {
        // Prepare
        final BuzzyBeetle buzzyBeetle = placedAt(8, WALK_ROW);
        buzzyBeetle.enterShell();
        final WorldOffset feetAnchor = WorldOffset.of(5f, 2f, Z_DEPTH_ENEMY);

        // Execute
        final float uprightY = buzzyBeetle.shellDrawOffset(feetAnchor).y();
        buzzyBeetle.setUpsideDown(true);
        final float upsideDownY = buzzyBeetle.shellDrawOffset(feetAnchor).y();

        // Verify
        assertThat(uprightY).isEqualTo(feetAnchor.y() - PIXELS_TO_GAME_UNITS);
        assertThat(upsideDownY).isEqualTo(feetAnchor.y() + TILE_SIZE_GAME_UNITS);
    }

    // -------------------------------------------------------------------------
    // Fixtures
    // -------------------------------------------------------------------------

    private boolean dropsWithPlayerAt(final int pixelsRightOfIt) {
        // Placed with no player around, it faces left and steps half a pixel before it looks for the player.
        when(collisionGrid.findClosestPlayerTo(anyDouble(), anyDouble())).thenReturn(Optional.empty());
        final BuzzyBeetle buzzyBeetle = placedAt(8, HANG_ROW);
        final double xAfterTheStep = buzzyBeetle.getPosition().x() - 0.5;
        // The player stands on the floor, far below it: the height does not matter.
        givenClosestPlayer(player(xAfterTheStep + pixelsRightOfIt));
        tick(buzzyBeetle, 1);
        return buzzyBeetle.getState() == KICKED;
    }

    private BuzzyBeetle placedAt(final int column, final int row) {
        final BuzzyBeetle buzzyBeetle = new BuzzyBeetle(gameEngine, of(column, row));
        buzzyBeetle.init();
        buzzyBeetle.takeUpPlacement();
        return buzzyBeetle;
    }

    private void tick(final BuzzyBeetle buzzyBeetle, final int frames) {
        for (int frame = 0; frame < frames; frame++) {
            buzzyBeetle.motionUpdate();
        }
    }

    private LevelScenePlayer player(final double pixelX) {
        final PlayerPosition position = new PlayerPosition();
        position.setX(pixelX);
        position.setY(WALK_ROW_PIXEL_Y);
        final LevelScenePlayer player = mock(LevelScenePlayer.class);
        when(player.getPosition()).thenReturn(position);
        when(player.nextKillChainReward()).thenReturn(SCORE_200);
        return player;
    }

    private void givenClosestPlayer(final LevelScenePlayer player) {
        when(collisionGrid.findClosestPlayerTo(anyDouble(), anyDouble())).thenReturn(Optional.of(player));
    }

    private boolean isSolid(final Coordinates cell) {
        if (cell.y() < 0) {
            return false;
        }
        if (cell.y() >= ROWS || cell.x() < 0 || cell.x() >= COLUMNS) {
            return true;
        }
        return solids[cell.y()][cell.x()];
    }
}
