package house.x1337.app.smb3.game.object.level.enemy.boomboom;

import com.jme3.asset.DesktopAssetManager;
import com.jme3.math.Vector2f;
import com.jme3.math.Vector3f;
import com.jme3.renderer.Camera;
import com.jme3.renderer.ViewPort;
import com.jme3.scene.Geometry;
import com.jme3.scene.shape.Quad;
import com.jme3.texture.Image.Format;
import com.jme3.texture.Texture;
import com.jme3.texture.Texture2D;
import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.game.object.level.enemy.FortressEnemyTestWorld;
import house.x1337.app.smb3.game.object.level.enemy.boomboom.animator.BoomBoomAnimator;
import house.x1337.app.smb3.game.player.PlayerData;
import house.x1337.app.smb3.game.player.PlayerTimer;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.game.sound.LevelMusic;
import house.x1337.app.smb3.game.time.PowerSwitchTimeWindow;
import house.x1337.app.smb3.jme3.core.CameraState;
import house.x1337.app.smb3.jme3.core.Clipping;
import house.x1337.app.smb3.model.event.BossBattleStartedEvent;
import house.x1337.app.smb3.model.event.BossVictoryEvent;
import house.x1337.app.smb3.model.game.collision.AxisAlignedBoundingBox;
import house.x1337.app.smb3.model.game.enemy.asset.BoomBoomAnimatorAssets;
import house.x1337.app.smb3.model.service.LevelObjectData;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static com.jme3.scene.Spatial.CullHint.Always;
import static house.x1337.app.smb3.enumeration.Reward.SCORE_1000;
import static house.x1337.app.smb3.enumeration.Reward.SCORE_2000;
import static house.x1337.app.smb3.enumeration.Reward.SCORE_4000;
import static house.x1337.app.smb3.enumeration.SoundEffect.CANNONBALL;
import static house.x1337.app.smb3.enumeration.SoundEffect.ENEMY_STOMP;
import static house.x1337.app.smb3.enumeration.enemy.EnemyMode.MODE_ATTRIBUTE;
import static house.x1337.app.smb3.game.object.level.enemy.FortressEnemyTestWorld.FLOOR_ROW;
import static house.x1337.app.smb3.game.object.level.enemy.boomboom.BoomBoomPhase.BALL;
import static house.x1337.app.smb3.game.object.level.enemy.boomboom.BoomBoomPhase.DYING;
import static house.x1337.app.smb3.game.object.level.enemy.boomboom.BoomBoomPhase.FINAL_ATTACK;
import static house.x1337.app.smb3.game.object.level.enemy.boomboom.BoomBoomPhase.HOLDING;
import static house.x1337.app.smb3.game.object.level.enemy.boomboom.BoomBoomPhase.PRIMARY_ATTACK;
import static house.x1337.app.smb3.game.object.level.enemy.boomboom.BoomBoomPhase.SECONDARY_ATTACK;
import static house.x1337.app.smb3.game.object.level.enemy.boomboom.BoomBoomPhase.WAITING;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyFloat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Boom Boom waits for the camera from either side, holds the player at the barrier until they land, then fights in
 * three attacks, one per stomp; the spikes hurt, five fireballs or the third stomp make him flash and explode, and the
 * ball he leaves ends the level when the player takes it.
 */
class BoomBoomTest {
    private static final int COLUMN = 20;
    private static final int BODY_ROW = FLOOR_ROW - 1;
    private static final double BODY_X = COLUMN * 16.0 + 8;
    private static final double VIEW_HALF_WIDTH = 8;

    private final FortressEnemyTestWorld world = new FortressEnemyTestWorld();
    private final BoomBoomAnimator animator = mock(BoomBoomAnimator.class);
    private final CameraState cameraState = mock(CameraState.class);
    private final Vector3f cameraPosition = new Vector3f();
    private final Clipping clipping = new Clipping();
    private final PlayerData playerData = mock(PlayerData.class);
    private final PlayerTimer playerTimer = mock(PlayerTimer.class);
    private final LevelMusic levelMusic = mock(LevelMusic.class);
    private final List<Object> published = new ArrayList<>();
    private LevelScenePlayer player;

    @BeforeEach
    void prepare() {
        final Texture texture = new Texture2D(1, 1, Format.RGBA8);
        final BoomBoomAnimatorAssets assets = new BoomBoomAnimatorAssets(
            new Texture[22], new Texture[4], texture, new Texture[] {texture, texture, texture, texture});
        when(animator.buildSprite(any())).thenAnswer(invocation -> new Geometry("BoomBoom", new Quad(2f, 2f)));
        when(animator.fromTexture(any(), any(), any())).thenAnswer(invocation -> new Geometry("Ball", new Quad(1, 1)));
        when(animator.assetsFor(any())).thenReturn(assets);
        world.getStaticBeanFactory().when(() -> StaticBeanFactory.getBean(BoomBoomAnimator.class)).thenReturn(animator);
        world.getStaticBeanFactory().when(() -> StaticBeanFactory.getBean(LevelMusic.class)).thenReturn(levelMusic);
        when(world.getGameEngine().getAssetManager()).thenReturn(new DesktopAssetManager(true));
        when(world.getGameEngine().getCameraState()).thenReturn(cameraState);
        when(world.getGameEngine().getViewPort()).thenReturn(new ViewPort("Main", new Camera(16, 16)));
        when(world.getGameEngine().getPlayerData()).thenReturn(playerData);
        when(playerData.getWorld()).thenReturn(2);
        when(playerData.getPlayerTimer()).thenReturn(playerTimer);
        when(world.getCollisionGrid().getPowerSwitchTimeWindow()).thenReturn(mock(PowerSwitchTimeWindow.class));
        when(cameraState.getPosition()).thenReturn(cameraPosition);
        when(cameraState.getClipping()).thenReturn(clipping);
        when(cameraState.getViewWidthPixels()).thenReturn(256);
        when(cameraState.getActiveObjectRegion(anyInt())).thenAnswer(invocation -> new AxisAlignedBoundingBox(
            (cameraPosition.x - VIEW_HALF_WIDTH) * 16, 0, (cameraPosition.x + VIEW_HALF_WIDTH) * 16, 480));
        doAnswer(invocation -> published.add(invocation.getArgument(0)))
            .when(world.getGameEngine()).publish(any());
        player = world.playerAt(BODY_X + 110, BODY_ROW * 16.0);
    }

    @AfterEach
    void tearDown() {
        world.close();
    }

    @Test
    @DisplayName("He crouches until the camera reaches him, coming from the left or from the right, then locks it")
    void theCameraWakesHimFromEitherSide() {
        // Prepare
        final BoomBoom fromTheLeft = boomBoom(null);
        final BoomBoom fromTheRight = boomBoom(null);

        // Execute & Verify
        cameraAt(BODY_X + 8 - 40);
        tick(fromTheLeft, 1);
        assertThat(fromTheLeft.getPhase()).isEqualTo(WAITING);
        assertThat(fromTheLeft.getFrame()).as("Crouching").isEqualTo(BoomBoom.CROUCH_FRAME);
        cameraAt(BODY_X + 8 - 6);
        tick(fromTheLeft, 1);
        assertThat(fromTheLeft.getPhase()).isEqualTo(HOLDING);

        cameraAt(BODY_X + 8 + 50);
        tick(fromTheRight, 1);
        cameraAt(BODY_X + 8 - 3);
        tick(fromTheRight, 1);
        assertThat(fromTheRight.getPhase()).as("Crossed on the way back").isEqualTo(HOLDING);
        verify(cameraState, atLeastOnce()).lockAt(anyFloat(), anyFloat());
    }

    @Test
    @DisplayName("A camera stopped at the level's edge with him in view wakes him as well")
    void theLevelsEdgeWakesHim() {
        // Prepare
        clipping.setMinimum(new Vector2f(10, 0));
        clipping.setMaximum(new Vector2f(18, 0));
        final BoomBoom boomBoom = boomBoom(null);
        cameraPosition.x = 18;

        // Execute
        tick(boomBoom, 1);

        // Verify
        assertThat(boomBoom.getPhase()).as("The camera is 48 pixels short of him").isEqualTo(HOLDING);
    }

    @Test
    @DisplayName("The lock closes the level's sides in on the view for the players, a partly shown column included")
    void theLockKeepsThePlayersInTheView() {
        // Prepare
        final BoomBoom centred = boomBoom(null);
        final BoomBoom crossed = boomBoom(null);

        // Execute & Verify - locked on him: the view runs from pixel 208 to 464
        cameraAt(BODY_X + 8 - 6);
        tick(centred, 1);
        verify(world.getCollisionGrid()).keepPlayersBetween(13, 28);

        // Execute & Verify - locked where the camera crossed him: from pixel 198 to 454
        cameraAt(BODY_X + 8 + 50);
        tick(crossed, 1);
        cameraAt(BODY_X + 8 - 10);
        tick(crossed, 1);
        verify(world.getCollisionGrid()).keepPlayersBetween(12, 28);
    }
    @Test
    @DisplayName("The player is held at the barrier until they land; then the boss music starts and he gets up")
    void theFightStartsOnLanding() {
        // Prepare
        final BoomBoom boomBoom = boomBoom(null);
        cameraAt(BODY_X + 8);
        tick(boomBoom, 1);
        player.getPosition().setDX(2.5);

        // Execute & Verify
        tick(boomBoom, 5);
        assertThat(player.getPosition().getDX()).as("Held").isZero();
        assertThat(boomBoom.getPhase()).isEqualTo(HOLDING);
        when(player.isOnTheGround()).thenReturn(true);
        tick(boomBoom, 1);
        assertThat(boomBoom.getPhase()).isEqualTo(PRIMARY_ATTACK);
        assertThat(published).hasAtLeastOneElementOfType(BossBattleStartedEvent.class);
        assertThat(boomBoom.getGetUpTicks()).isEqualTo(BoomBoom.GET_UP_AFTER_A_STOMP);
    }

    @Test
    @DisplayName("Getting up shows the spikes for 32 ticks, which hurt even from above, then he runs at the player")
    void theSpikesAndTheRun() {
        // Prepare
        final BoomBoom boomBoom = fighting(null);
        final List<Integer> frames = new ArrayList<>();

        // Execute
        for (int tick = 0; tick < BoomBoom.GET_UP_AFTER_A_STOMP; tick++) {
            tick(boomBoom, 1);
            frames.add(boomBoom.getFrame());
        }
        tick(boomBoom, 1);
        tick(boomBoom, 64);

        // Verify
        assertThat(frames.subList(0, 32)).containsOnly(BoomBoom.SPIKES_FRAME);
        assertThat(frames.subList(32, 47)).doesNotContain(BoomBoom.SPIKES_FRAME);
        assertThat(boomBoom.getVelocity().x()).as("Towards the player, on his right").isEqualTo(16);
    }

    @Test
    @DisplayName("A stomp on the spikes hurts the player and leaves him as he is")
    void aStompOnTheSpikesHurts() {
        // Prepare
        final BoomBoom boomBoom = fighting(null);
        tick(boomBoom, 2);

        // Execute
        boomBoom.onCollisionFromAbove(player);

        // Verify
        verify(player).getHurtBy(boomBoom);
        assertThat(boomBoom.getPhase()).isEqualTo(PRIMARY_ATTACK);
    }

    @Test
    @DisplayName("Each stomp scores 1000, 2000 and 4000 and moves the fight on; he lies squashed and harmless 48 ticks")
    void theStomps() {
        // Prepare
        final BoomBoom boomBoom = fighting(null);
        tick(boomBoom, 60);

        // Execute & Verify
        boomBoom.onCollisionFromAbove(player);
        assertThat(boomBoom.getPendingScoreReward()).isEqualTo(SCORE_1000);
        assertThat(boomBoom.getPhase()).isEqualTo(SECONDARY_ATTACK);
        assertThat(player.getPosition().getDY()).isEqualTo(BoomBoom.STOMP_BOUNCE_Y_VELOCITY);
        verify(world.getSoundPlayer()).play(ENEMY_STOMP);
        tick(boomBoom, 47);
        assertThat(boomBoom.isSquashed()).isTrue();
        assertThat(boomBoom.canHurtPlayer()).isFalse();
        boomBoom.onPlayerOverlap(player);
        verify(player, never()).getHurtBy(boomBoom);
        tick(boomBoom, 1);
        assertThat(boomBoom.isSquashed()).isFalse();
        tick(boomBoom, 60);
        boomBoom.setTenseTicks(0);
        boomBoom.onCollisionFromAbove(player);
        assertThat(boomBoom.getPendingScoreReward()).isEqualTo(SCORE_2000);
        assertThat(boomBoom.getPhase()).isEqualTo(FINAL_ATTACK);
        tick(boomBoom, 48 + 60);
        boomBoom.onCollisionFromAbove(player);
        assertThat(boomBoom.getPendingScoreReward()).isEqualTo(SCORE_4000);
        assertThat(boomBoom.getPhase()).isEqualTo(DYING);
    }

    @Test
    @DisplayName("Bouncing, he tenses 24 ticks (48 in World 1) and jumps at the player")
    void theBounce() {
        // Prepare
        final BoomBoom boomBoom = secondAttack(null);
        final BoomBoom firstWorld = secondAttack(null);
        boomBoom.setTenseTicks(1);

        // Execute
        tick(boomBoom, 1);
        when(playerData.getWorld()).thenReturn(1);
        int tensed = 0;
        for (int tick = 0; tick < 300 && tensed == 0; tick++) {
            tick(firstWorld, 1);
            tensed = firstWorld.getTenseTicks();
        }

        // Verify
        assertThat(boomBoom.getVelocity().y()).isEqualTo(BoomBoom.JUMP_Y_VELOCITY);
        assertThat(boomBoom.getVelocity().x()).isEqualTo(16);
        assertThat(tensed).isEqualTo(BoomBoom.FIRST_WORLD_TENSE_TICKS);
    }

    @Test
    @DisplayName("Flying, he rises to hover near the top of the room, then pauses 24 ticks and dives at the player")
    void theFlight() {
        // Prepare
        final BoomBoom boomBoom = secondAttack("FLYING");

        // Execute
        tick(boomBoom, 200);
        final int heightWhileHovering = boomBoom.heightInTheRoom();
        boomBoom.setHoverTicks(255);
        int ticksToTheDive = 0;
        while (!boomBoom.isDiving() && ticksToTheDive < 600) {
            tick(boomBoom, 1);
            ticksToTheDive++;
        }
        final double xAtThePause = boomBoom.getPosition().x();
        tick(boomBoom, BoomBoom.DIVE_PAUSE_TICKS);

        // Verify
        assertThat(heightWhileHovering).as("Around the hover line, 96 pixels above where he stood").isBetween(-16, 48);
        assertThat(boomBoom.isDiving()).isTrue();
        assertThat(boomBoom.getPosition().x()).as("Still through the pause").isEqualTo(xAtThePause);
        assertThat(boomBoom.getVelocity().y()).as("Downwards, at the player").isPositive();
    }

    @Test
    @DisplayName("After the third stomp he flashes 128 ticks, then explodes: ball, stars, sound, and the clock stops")
    void theExplosion() {
        // Prepare
        final BoomBoom boomBoom = fighting(null);
        boomBoom.setPhase(FINAL_ATTACK);
        boomBoom.setGetUpTicks(0);
        boomBoom.setFrame(0);
        boomBoom.onCollisionFromAbove(player);

        // Execute
        tick(boomBoom, 127);
        final boolean stillDying = boomBoom.getPhase() == DYING;
        tick(boomBoom, 1);

        // Verify
        assertThat(stillDying).isTrue();
        assertThat(boomBoom.getPhase()).isEqualTo(BALL);
        assertThat(boomBoom.getVelocity().y()).isEqualTo(BoomBoom.BALL_Y_VELOCITY);
        assertThat(boomBoom.getExplosion()).isNotNull();
        verify(world.getSoundPlayer()).play(CANNONBALL);
        verify(playerTimer).pause();
    }

    @Test
    @DisplayName("Five fireballs make him flash for 80 ticks, then explode")
    void fiveFireballs() {
        // Prepare
        final BoomBoom boomBoom = fighting(null);

        // Execute
        for (int fireball = 0; fireball < 4; fireball++) {
            boomBoom.onStruckByFireball(16);
        }
        final boolean afterFour = boomBoom.isDefeated();
        boomBoom.onStruckByFireball(16);
        tick(boomBoom, 80);

        // Verify
        assertThat(afterFour).isFalse();
        assertThat(boomBoom.getPhase()).isEqualTo(BALL);
    }

    @Test
    @DisplayName("The ball can be taken only on its way down; taking it hides it and starts the victory")
    void theBall() {
        // Prepare
        final BoomBoom boomBoom = fighting(null);
        boomBoom.setPhase(DYING);
        boomBoom.setDeathTicks(1);
        final boolean touchableDying = boomBoom.isTouchable();
        tick(boomBoom, 1);

        // Execute & Verify
        assertThat(touchableDying).as("Flashing, he cannot be touched").isFalse();
        assertThat(boomBoom.isTouchable()).as("The ball stays in the collision pass").isTrue();
        assertThat(boomBoom.isHittable()).isFalse();
        boomBoom.onPlayerOverlap(player);
        assertThat(boomBoom.getVictory()).as("Still rising").isNull();
        tick(boomBoom, 20);
        boomBoom.onPlayerOverlap(player);
        assertThat(boomBoom.getVictory()).isNotNull();
        assertThat(boomBoom.getBallGeometry().getCullHint()).as("Taken, the ball is gone").isEqualTo(Always);
        assertThat(boomBoom.getColourRotation().getTicks()).as("The backdrop flashes").isPositive();
        assertThat(published).hasAtLeastOneElementOfType(BossVictoryEvent.class);
        verify(player).standStill();
    }

    private BoomBoom fighting(final String mode) {
        final BoomBoom boomBoom = boomBoom(mode);
        cameraAt(BODY_X + 8);
        boomBoom.setPhase(PRIMARY_ATTACK);
        boomBoom.setGetUpTicks(BoomBoom.GET_UP_AFTER_A_STOMP);
        boomBoom.setGrounded(true);
        return boomBoom;
    }

    private BoomBoom secondAttack(final String mode) {
        final BoomBoom boomBoom = boomBoom(mode);
        cameraAt(BODY_X + 8);
        boomBoom.setPhase(SECONDARY_ATTACK);
        return boomBoom;
    }

    private BoomBoom boomBoom(final String mode) {
        final BoomBoom boomBoom = new BoomBoom(world.getGameEngine(), of(COLUMN, BODY_ROW));
        boomBoom.init();
        boomBoom.configure(new LevelObjectData(mode == null ? Map.of() : Map.of(MODE_ATTRIBUTE, mode)));
        boomBoom.spawnIntoScene();
        return boomBoom;
    }

    private void cameraAt(final double centrePixels) {
        cameraPosition.x = (float) (centrePixels / 16);
    }

    private void tick(final BoomBoom boomBoom, final int ticks) {
        for (int tick = 0; tick < ticks; tick++) {
            world.getLevelFrameCounter().tick();
            boomBoom.motionUpdate();
        }
    }
}
