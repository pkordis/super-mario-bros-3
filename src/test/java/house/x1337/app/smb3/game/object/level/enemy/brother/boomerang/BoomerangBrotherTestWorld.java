package house.x1337.app.smb3.game.object.level.enemy.brother.boomerang;

import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.shape.Quad;
import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.enumeration.enemy.ThrowingBrotherMode;
import house.x1337.app.smb3.game.camera.ScreenPixelGrid;
import house.x1337.app.smb3.game.collision.StaticEnvironmentCollisionGrid;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.engine.LevelFrameCounter;
import house.x1337.app.smb3.game.level.scene.LevelScene;
import house.x1337.app.smb3.game.object.level.effect.PoofMotionManager;
import house.x1337.app.smb3.game.object.level.effect.TailAttackFlashMotionManager;
import house.x1337.app.smb3.game.object.level.enemy.brother.boomerang.animator.BoomerangBrotherAnimator;
import house.x1337.app.smb3.game.object.level.projectile.Boomerang;
import house.x1337.app.smb3.game.object.level.projectile.BoomerangAnimator;
import house.x1337.app.smb3.game.object.level.projectile.BrotherThrownProjectileMotionManager;
import house.x1337.app.smb3.game.player.Player;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.game.sound.SoundPlayer;
import house.x1337.app.smb3.jme3.core.CameraState;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.LevelSceneDimensions;
import house.x1337.app.smb3.model.game.collision.AxisAlignedBoundingBox;
import house.x1337.app.smb3.model.game.player.PlayerPosition;
import house.x1337.app.smb3.model.game.player.PlayerRuntimeState;
import house.x1337.app.smb3.model.service.LevelObjectData;
import lombok.Getter;
import org.mockito.MockedStatic;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;

import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.enumeration.PlayerVisibility.FOREGROUND;
import static house.x1337.app.smb3.enumeration.enemy.EnemyMode.MODE_ATTRIBUTE;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doCallRealMethod;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

/**
 * A flat level for Boomerang Brother tests: a floor along {@link #FLOOR_ROW}, a 256 x 240 view at the origin, a
 * level frame counter the world ticks, animators that hand out bare quads, and a real projectile manager, so a throw
 * is a real boomerang in a real slot.
 */
@Getter
final class BoomerangBrotherTestWorld implements AutoCloseable {
    static final int COLUMNS = 64;
    static final int ROWS = 15;
    static final int FLOOR_ROW = 12;
    static final int BODY_ROW = FLOOR_ROW - 1;
    static final int BROTHER_COLUMN = 8;
    static final double BODY_Y = BODY_ROW * (double) TILE_SPRITE_SIZE;
    static final double BROTHER_X = BROTHER_COLUMN * (double) TILE_SPRITE_SIZE;
    static final double SCREEN_WIDTH = 256;
    static final double SCREEN_HEIGHT = 240;

    private final StaticEnvironmentCollisionGrid collisionGrid = mock(StaticEnvironmentCollisionGrid.class);
    private final GameEngine gameEngine = mock(GameEngine.class);
    private final CameraState cameraState = mock(CameraState.class);
    private final LevelFrameCounter levelFrameCounter = new LevelFrameCounter();
    private final Node rootNode = new Node("root");
    private final List<Player> players = new ArrayList<>();
    private final Set<Coordinates> walls = new HashSet<>();
    private final BoomerangBrotherAnimator animator = mock(BoomerangBrotherAnimator.class);
    private final BoomerangAnimator boomerangAnimator = mock(BoomerangAnimator.class);
    private final BrotherThrownProjectileMotionManager projectiles = new BrotherThrownProjectileMotionManager();
    private final PoofMotionManager poofMotionManager = mock(PoofMotionManager.class);
    private final TailAttackFlashMotionManager tailAttackFlashMotionManager = mock(TailAttackFlashMotionManager.class);
    private final SoundPlayer soundPlayer = mock(SoundPlayer.class);
    private final MockedStatic<StaticBeanFactory> staticBeanFactory;

    BoomerangBrotherTestWorld() {
        when(collisionGrid.findClosestPlayerTo(anyDouble(), anyDouble())).thenReturn(Optional.empty());
        when(collisionGrid.isGroundSolidTile(any())).thenAnswer(invocation -> {
            final Coordinates cell = invocation.getArgument(0);
            return cell.y() == FLOOR_ROW;
        });
        when(collisionGrid.isWallOrCeilingSolidTile(any()))
            .thenAnswer(invocation -> walls.contains(invocation.<Coordinates>getArgument(0)));

        final LevelScene levelScene = mock(LevelScene.class);
        when(levelScene.getDimensions()).thenReturn(new LevelSceneDimensions(COLUMNS, ROWS));
        when(gameEngine.getScreenPixelGrid()).thenReturn(new ScreenPixelGrid());
        when(gameEngine.getSoundPlayer()).thenReturn(soundPlayer);
        when(gameEngine.getLevelScene()).thenReturn(levelScene);
        when(gameEngine.getCollisionGrid()).thenReturn(collisionGrid);
        when(gameEngine.getRootNode()).thenReturn(rootNode);
        when(gameEngine.getCameraState()).thenReturn(cameraState);
        when(gameEngine.getLevelFrameCounter()).thenReturn(levelFrameCounter);
        when(gameEngine.getAllPlayers()).thenReturn(players);
        viewAt(0, 0);

        when(animator.buildSprite(any())).thenAnswer(invocation -> new Geometry("Brother", new Quad(1f, 2f)));
        when(boomerangAnimator.buildSprite(any()))
            .thenAnswer(invocation -> new Geometry("Boomerang", new Quad(1f, 1f)));

        staticBeanFactory = mockStatic(StaticBeanFactory.class);
        staticBeanFactory.when(() -> StaticBeanFactory.getBean(SoundPlayer.class)).thenReturn(soundPlayer);
        staticBeanFactory.when(() -> StaticBeanFactory.getBean(BoomerangBrotherAnimator.class)).thenReturn(animator);
        staticBeanFactory.when(() -> StaticBeanFactory.getBean(BoomerangAnimator.class)).thenReturn(boomerangAnimator);
        staticBeanFactory
            .when(() -> StaticBeanFactory.getBean(BrotherThrownProjectileMotionManager.class))
            .thenReturn(projectiles);
        staticBeanFactory
            .when(() -> StaticBeanFactory.getBean(eq(Boomerang.class), any()))
            .thenAnswer(invocation -> new Boomerang(invocation.getArgument(1)));
        staticBeanFactory.when(() -> StaticBeanFactory.getBean(PoofMotionManager.class)).thenReturn(poofMotionManager);
        staticBeanFactory
            .when(() -> StaticBeanFactory.getBean(TailAttackFlashMotionManager.class))
            .thenReturn(tailAttackFlashMotionManager);
    }

    @Override
    public void close() {
        staticBeanFactory.close();
    }

    void viewAt(final double left, final double top) {
        when(cameraState.getActiveObjectRegion(0))
            .thenReturn(new AxisAlignedBoundingBox(left, top, left + SCREEN_WIDTH, top + SCREEN_HEIGHT));
    }

    void wallAt(final int column, final int row) {
        walls.add(of(column, row));
    }

    /**
     * A brother standing on the floor at {@link #BROTHER_COLUMN}, in the given patrol stage with its timer run out,
     * spawned into the scene, with a seeded random source.
     */
    BoomerangBrother brother(final ThrowingBrotherMode mode, final int patrolStage) {
        final BoomerangBrother brother = new BoomerangBrother(gameEngine, of(BROTHER_COLUMN, BODY_ROW));
        brother.setRandom(new Random(1));
        brother.init();
        brother.setPatrolStage(patrolStage);
        brother.configure(new LevelObjectData(Map.of(MODE_ATTRIBUTE, mode.name())));
        brother.spawnIntoScene();
        return brother;
    }

    BoomerangBrother brother(final int patrolStage) {
        return brother(ThrowingBrotherMode.GREEN, patrolStage);
    }

    /** One game tick: the level counter, the brother, then the projectiles, as the engine orders them. */
    void tick(final BoomerangBrother brother) {
        levelFrameCounter.tick();
        brother.motionUpdate();
        projectiles.postCollision();
    }

    void tick(final BoomerangBrother brother, final int ticks) {
        for (int tick = 0; tick < ticks; tick++) {
            tick(brother);
        }
    }

    /** Advances the level counter alone, to put the next tick on a chosen phase. */
    void skipLevelTicks(final int ticks) {
        for (int tick = 0; tick < ticks; tick++) {
            levelFrameCounter.tick();
        }
    }

    /** A large, standing, foreground player at sprite pixels, the closest one to every enemy. */
    LevelScenePlayer playerAt(final double x, final double y) {
        final PlayerPosition position = new PlayerPosition();
        position.setX(x);
        position.setY(y);
        final LevelScenePlayer player = mock(LevelScenePlayer.class);
        when(player.getPosition()).thenReturn(position);
        when(player.getRuntimeState()).thenReturn(new PlayerRuntimeState());
        when(player.getVisibility()).thenReturn(FOREGROUND);
        doCallRealMethod().when(player).isCompact();
        doCallRealMethod().when(player).nextKillChainReward();
        doCallRealMethod().when(player).nextHighKillChainReward();
        doCallRealMethod().when(player).currentKillChain();
        when(collisionGrid.findClosestPlayerTo(anyDouble(), anyDouble())).thenReturn(Optional.of(player));
        players.add(player);
        return player;
    }

    Optional<Boomerang> boomerang() {
        return projectiles.getActiveProjectiles().stream()
            .filter(Boomerang.class::isInstance)
            .map(Boomerang.class::cast)
            .findFirst();
    }

    int projectileCount() {
        return projectiles.getActiveProjectiles().size();
    }
}
