package house.x1337.app.smb3.game.object.level.enemy.brother.boomerang;

import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.model.game.collision.AxisAlignedBoundingBox;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static house.x1337.app.smb3.GameConstants.PLAYER_STOMP_BOUNCE_Y_VELOCITY;
import static house.x1337.app.smb3.enumeration.Reward.SCORE_100;
import static house.x1337.app.smb3.enumeration.Reward.SCORE_1000;
import static house.x1337.app.smb3.enumeration.Reward.SCORE_2000;
import static house.x1337.app.smb3.enumeration.SoundEffect.KOOPA_SHELL;
import static house.x1337.app.smb3.game.object.level.enemy.brother.boomerang.BoomerangBrotherTestWorld.BODY_Y;
import static house.x1337.app.smb3.game.object.level.enemy.brother.boomerang.BoomerangBrotherTestWorld.BROTHER_X;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BoomerangBrotherDefeatTest {
    private static final double TOLERANCE = 1e-9;

    private BoomerangBrotherTestWorld world;
    private LevelScenePlayer player;
    private BoomerangBrother brother;

    @BeforeEach
    void prepare() {
        world = new BoomerangBrotherTestWorld();
        player = world.playerAt(BROTHER_X - 32, BODY_Y - 40);
        brother = world.brother(0);
    }

    @AfterEach
    void tearDown() {
        world.close();
    }

    @Test
    @DisplayName("His hit box is 12 x 24, 2 px into his 16 x 32 figure, and a stomp is measured from the figure's top")
    void theHitBoxAndStompReference() {
        // Execute
        final AxisAlignedBoundingBox bounds = brother.getBounds();

        // Verify
        assertThat(bounds.left()).isCloseTo(BROTHER_X + 2, within(TOLERANCE));
        assertThat(bounds.top()).isCloseTo(BODY_Y - 14, within(TOLERANCE));
        assertThat(bounds.right() - bounds.left()).isCloseTo(12, within(TOLERANCE));
        assertThat(bounds.bottom() - bounds.top()).isCloseTo(24, within(TOLERANCE));
        assertThat(brother.getStompReferenceTop()).isCloseTo(BODY_Y - 16, within(TOLERANCE));
    }

    @Test
    @DisplayName("A stomp knocks him down with the kick sound for 1000 points, and bounces the player")
    void aStompPaysTheHighScore() {
        // Execute
        brother.onCollisionFromAbove(player);

        // Verify
        assertThat(brother.isDefeated()).isTrue();
        assertThat(brother.isHittable()).isFalse();
        assertThat(brother.getPendingScoreReward()).isEqualTo(SCORE_1000);
        assertThat(player.getRuntimeState().getKillTally()).as("The chain still advances by one").isOne();
        assertThat(player.getPosition().getDY()).isEqualTo(PLAYER_STOMP_BOUNCE_Y_VELOCITY);
        verify(world.getSoundPlayer()).play(KOOPA_SHELL);
    }

    @Test
    @DisplayName("The stomp score climbs the chain four rungs above the usual one")
    void theStompScoreClimbsTheChain() {
        // Prepare
        player.getRuntimeState().setKillTally(1);

        // Execute
        brother.onCollisionFromAbove(player);

        // Verify
        assertThat(brother.getPendingScoreReward()).isEqualTo(SCORE_2000);
    }

    @Test
    @DisplayName("Stomped, he falls where he stood, upside down, and leaves the level")
    void aStompedBrotherFallsUpsideDown() {
        // Prepare
        brother.onCollisionFromAbove(player);

        // Execute
        world.tick(brother, 2);

        // Verify
        assertThat(brother.getKnockMotion().isUpsideDown()).isTrue();
        assertThat(brother.getPosition().x()).isCloseTo(BROTHER_X, within(TOLERANCE));

        // Execute & Verify
        world.tick(brother, 60);
        assertThat(brother.getPosition().y()).isGreaterThan(BODY_Y + 16);
        assertThat(brother.getPosition().x()).isCloseTo(BROTHER_X, within(TOLERANCE));
    }

    @Test
    @DisplayName("A beaten brother cannot be stomped again")
    void aBeatenBrotherIsNotStompedAgain() {
        // Prepare
        brother.onCollisionFromAbove(player);
        brother.setPendingScoreReward(null);

        // Execute
        brother.onCollisionFromAbove(player);

        // Verify
        assertThat(brother.getPendingScoreReward()).isNull();
        assertThat(player.getRuntimeState().getKillTally()).isOne();
    }

    @Test
    @DisplayName("Touching him from the side or from below hurts the player")
    void touchingHimHurts() {
        // Execute
        brother.onPlayerOverlap(player);
        brother.onCollisionFromBelow(player);

        // Verify
        verify(player, times(2)).getHurtBy(brother);
    }

    @Test
    @DisplayName("A beaten brother hurts nobody")
    void aBeatenBrotherIsHarmless() {
        // Prepare
        brother.onStruckByKickedObject(16);

        // Execute
        brother.onPlayerOverlap(player);

        // Verify
        verify(player, never()).getHurtBy(any());
    }

    @Test
    @DisplayName("A tail strike knocks him away from the player for the chain's score, with a flash")
    void aTailStrike() {
        // Execute
        brother.onTailAttack(player);
        world.tick(brother, 3);

        // Verify
        assertThat(brother.isDefeated()).isTrue();
        assertThat(brother.getPendingScoreReward()).isEqualTo(SCORE_100);
        assertThat(brother.getPosition().x()).as("Thrown right, away from the player").isGreaterThan(BROTHER_X);
        verify(world.getSoundPlayer()).play(KOOPA_SHELL);
        verify(world.getTailAttackFlashMotionManager()).spawn(eq(world.getGameEngine()), any());
    }

    @Test
    @DisplayName("A kicked shell knocks him off with its own speed")
    void aKickedShell() {
        // Execute
        brother.onStruckByKickedObject(-24);
        world.tick(brother, 2);

        // Verify
        assertThat(brother.getKnockMotion().getVelocity().x()).isEqualTo(-24);
        assertThat(brother.getPosition().x()).isLessThan(BROTHER_X);
    }

    @Test
    @DisplayName("A block bumped under his feet knocks him off for 100 points, away from the player")
    void aBumpedBlock() {
        // Prepare
        world.tick(brother, 2);
        when(world.getCollisionGrid().isBlockBumpActiveAt(any())).thenReturn(true);

        // Execute
        world.tick(brother, 1);

        // Verify
        assertThat(brother.isDefeated()).isTrue();
        assertThat(brother.getKnockMotion().isUpsideDown()).isTrue();
        assertThat(brother.getKnockMotion().getVelocity().x()).isEqualTo(8);
        assertThat(brother.getPendingScoreReward()).isEqualTo(SCORE_100);
    }
}
