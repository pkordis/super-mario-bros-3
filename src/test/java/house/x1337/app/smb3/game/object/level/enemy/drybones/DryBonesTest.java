package house.x1337.app.smb3.game.object.level.enemy.drybones;

import house.x1337.app.smb3.game.object.level.enemy.FortressEnemyTestWorld;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.model.service.LevelObjectData;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static house.x1337.app.smb3.GameConstants.PLAYER_STOMP_BOUNCE_Y_VELOCITY;
import static house.x1337.app.smb3.enumeration.Reward.SCORE_100;
import static house.x1337.app.smb3.enumeration.SoundEffect.BREAKING_BLOCK;
import static house.x1337.app.smb3.game.object.level.enemy.FortressEnemyTestWorld.FLOOR_ROW;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

class DryBonesTest {
    private static final int COLUMN = 10;
    private static final int BODY_ROW = FLOOR_ROW - 1;
    private static final int COLLAPSE_TICKS = 315;

    private final FortressEnemyTestWorld world = new FortressEnemyTestWorld();

    @AfterEach
    void tearDown() {
        world.close();
    }

    @Test
    @DisplayName("It walks towards the player at half a pixel a tick, and turns round at a wall")
    void itWalksAndTurnsAtWalls() {
        // Prepare
        world.playerAt(COLUMN * 16.0 + 100, BODY_ROW * 16.0);
        world.wallAt(COLUMN + 2, BODY_ROW);
        final DryBones dryBones = dryBones();
        final double startX = dryBones.getPosition().x();

        // Execute
        tick(dryBones, 8);
        final double afterEightTicks = dryBones.getPosition().x();
        tick(dryBones, 80);

        // Verify
        assertThat(afterEightTicks - startX).isCloseTo(4.0, within(1e-9));
        assertThat(dryBones.isFacingRight()).as("Turned at the wall").isFalse();
    }

    @Test
    @DisplayName("A stomp makes it fall apart for 315 ticks, harmless, and a second stomp does nothing")
    void aStompMakesItFallApart() {
        // Prepare
        final DryBones dryBones = dryBones();
        final LevelScenePlayer player = world.playerAt(COLUMN * 16.0, BODY_ROW * 16.0 - 20);

        // Execute
        dryBones.onCollisionFromAbove(player);
        final double bounce = player.getPosition().getDY();
        tick(dryBones, 20);
        final boolean lyingInAHeap = dryBones.isLyingInAHeap();
        dryBones.onCollisionFromAbove(player);
        dryBones.onPlayerOverlap(player);

        // Verify
        assertThat(bounce).isEqualTo(PLAYER_STOMP_BOUNCE_Y_VELOCITY);
        assertThat(dryBones.getPendingScoreReward()).isEqualTo(SCORE_100);
        verify(world.getSoundPlayer(), times(1)).play(BREAKING_BLOCK);
        assertThat(lyingInAHeap).isTrue();
        assertThat(dryBones.canHurtPlayer()).isFalse();
        verify(player, never()).getHurtBy(dryBones);
    }

    @Test
    @DisplayName("It lifts its skull before it gets up, and walks off towards the player 315 ticks after the stomp")
    void itGetsBackUp() {
        // Prepare
        final DryBones dryBones = dryBones();
        final LevelScenePlayer player = world.playerAt(COLUMN * 16.0 - 100, BODY_ROW * 16.0 - 20);
        dryBones.onCollisionFromAbove(player);

        // Execute
        final List<Integer> headRaises = new ArrayList<>();
        int ticks = 0;
        while (dryBones.isCollapsed()) {
            tick(dryBones, 1);
            headRaises.add(dryBones.headRaisePixels());
            ticks++;
        }
        final double gotUpAt = dryBones.getPosition().x();
        tick(dryBones, 2);

        // Verify
        assertThat(ticks).isEqualTo(COLLAPSE_TICKS);
        assertThat(headRaises).containsSubsequence(1, 2, 1);
        assertThat(dryBones.isFacingRight()).as("Faces the player, on its left").isFalse();
        assertThat(dryBones.getPosition().x()).isLessThan(gotUpAt);
        assertThat(dryBones.canHurtPlayer()).isTrue();
    }

    @Test
    @DisplayName("Fire, the tail and a slide do not harm it; a shell or a star-invincible player knocks it out")
    void whatHarmsIt() {
        // Prepare
        final DryBones struck = dryBones();
        final DryBones kicked = dryBones();
        final LevelScenePlayer player = world.playerAt(0, BODY_ROW * 16.0);

        // Execute
        struck.onTailAttack(player);
        struck.onSlidInto(player);
        kicked.onStruckByKickedObject(16);

        // Verify
        assertThat(struck.isFireImmune()).isTrue();
        assertThat(struck.isDefeated()).isFalse();
        assertThat(struck.isCollapsed()).as("A slide is not a stomp").isFalse();
        verify(player).getHurtBy(struck);
        assertThat(struck.isKilledByRammedObject()).isTrue();
        assertThat(kicked.isDefeated()).isTrue();
    }

    private DryBones dryBones() {
        final DryBones dryBones = new DryBones(world.getGameEngine(), of(COLUMN, BODY_ROW));
        dryBones.init();
        dryBones.configure(new LevelObjectData(Map.of()));
        dryBones.spawnIntoScene();
        return dryBones;
    }

    private void tick(final DryBones dryBones, final int ticks) {
        for (int tick = 0; tick < ticks; tick++) {
            world.getLevelFrameCounter().tick();
            dryBones.motionUpdate();
        }
    }
}
