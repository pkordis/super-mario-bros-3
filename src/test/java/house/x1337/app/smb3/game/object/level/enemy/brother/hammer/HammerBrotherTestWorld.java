package house.x1337.app.smb3.game.object.level.enemy.brother.hammer;

import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.shape.Quad;
import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.enumeration.LevelType;
import house.x1337.app.smb3.game.camera.ScreenPixelGrid;
import house.x1337.app.smb3.game.collision.StaticEnvironmentCollisionGrid;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.engine.LevelFrameCounter;
import house.x1337.app.smb3.game.level.scene.LevelScene;
import house.x1337.app.smb3.game.object.level.effect.PoofMotionManager;
import house.x1337.app.smb3.game.object.level.effect.TailAttackFlashMotionManager;
import house.x1337.app.smb3.game.object.level.enemy.brother.hammer.animator.HammerBrotherAnimator;
import house.x1337.app.smb3.game.object.level.projectile.BrotherThrownProjectileMotionManager;
import house.x1337.app.smb3.game.object.level.projectile.Hammer;
import house.x1337.app.smb3.game.object.level.projectile.HammerAnimator;
import house.x1337.app.smb3.game.player.Player;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.game.sound.SoundPlayer;
import house.x1337.app.smb3.jme3.core.CameraState;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.LevelSceneDimensions;
import house.x1337.app.smb3.model.game.collision.AxisAlignedBoundingBox;
import house.x1337.app.smb3.model.game.player.PlayerPosition;
import house.x1337.app.smb3.model.game.player.PlayerRuntimeState;
import lombok.Getter;
import org.mockito.MockedStatic;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.Set;

import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.enumeration.LevelType.DEFAULT;
import static house.x1337.app.smb3.enumeration.PlayerVisibility.FOREGROUND;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doCallRealMethod;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

/**
 * A level for Hammer Brother tests: whole rows of floor ({@link #FLOOR_ROW} unless told otherwise), a 256 x 240 view
 * at the origin, a level frame counter the world ticks, animators that hand out bare quads, and a real projectile
 * manager, so a throw is a real hammer in a real slot.
 */
@Getter
final class HammerBrotherTestWorld implements AutoCloseable {
    static final int COLUMNS = 64;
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
    private final LevelScene levelScene = mock(LevelScene.class);
    private final LevelFrameCounter levelFrameCounter = new LevelFrameCounter();
    private final Node rootNode = new Node("root");
    private final List<Player> players = new ArrayList<>();
    private final Set<Integer> floorRows = new HashSet<>(Set.of(FLOOR_ROW));
    private final HammerBrotherAnimator animator = mock(HammerBrotherAnimator.class);
    private final HammerAnimator hammerAnimator = mock(HammerAnimator.class);
    private final BrotherThrownProjectileMotionManager projectiles = new BrotherThrownProjectileMotionManager();
    private final SoundPlayer soundPlayer = mock(SoundPlayer.class);
    private final MockedStatic<StaticBeanFactory> staticBeanFactory;

    HammerBrotherTestWorld(final int rows) {
        when(collisionGrid.findClosestPlayerTo(anyDouble(), anyDouble())).thenReturn(Optional.empty());
        when(collisionGrid.isGroundSolidTile(any()))
            .thenAnswer(invocation -> floorRows.contains(invocation.<Coordinates>getArgument(0).y()));
        when(collisionGrid.isWallOrCeilingSolidTile(any())).thenReturn(false);

        when(levelScene.getDimensions()).thenReturn(new LevelSceneDimensions(COLUMNS, rows));
        when(levelScene.getType()).thenReturn(DEFAULT);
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
        when(hammerAnimator.buildSprite(any())).thenAnswer(invocation -> new Geometry("Hammer", new Quad(1f, 1f)));

        staticBeanFactory = mockStatic(StaticBeanFactory.class);
        staticBeanFactory.when(() -> StaticBeanFactory.getBean(SoundPlayer.class)).thenReturn(soundPlayer);
        staticBeanFactory.when(() -> StaticBeanFactory.getBean(HammerBrotherAnimator.class)).thenReturn(animator);
        staticBeanFactory.when(() -> StaticBeanFactory.getBean(HammerAnimator.class)).thenReturn(hammerAnimator);
        staticBeanFactory
            .when(() -> StaticBeanFactory.getBean(BrotherThrownProjectileMotionManager.class))
            .thenReturn(projectiles);
        staticBeanFactory
            .when(() -> StaticBeanFactory.getBean(eq(Hammer.class), any()))
            .thenAnswer(invocation -> new Hammer(invocation.getArgument(1)));
        staticBeanFactory
            .when(() -> StaticBeanFactory.getBean(PoofMotionManager.class))
            .thenReturn(mock(PoofMotionManager.class));
        staticBeanFactory
            .when(() -> StaticBeanFactory.getBean(TailAttackFlashMotionManager.class))
            .thenReturn(mock(TailAttackFlashMotionManager.class));
    }

    HammerBrotherTestWorld() {
        this(15);
    }

    @Override
    public void close() {
        staticBeanFactory.close();
    }

    void viewAt(final double left, final double top) {
        when(cameraState.getActiveObjectRegion(0))
            .thenReturn(new AxisAlignedBoundingBox(left, top, left + SCREEN_WIDTH, top + SCREEN_HEIGHT));
    }

    void floorAt(final int row) {
        floorRows.add(row);
    }

    void noFloorAt(final int row) {
        floorRows.remove(row);
    }

    void sceneOfType(final LevelType type) {
        when(levelScene.getType()).thenReturn(type);
    }

    /** A brother on the floor at {@link #BROTHER_COLUMN} of {@code bodyRow}, spawned, with a seeded random source. */
    HammerBrother brother(final int bodyRow) {
        final HammerBrother brother = new HammerBrother(gameEngine, of(BROTHER_COLUMN, bodyRow));
        brother.setRandom(new Random(1));
        brother.init();
        brother.spawnIntoScene();
        return brother;
    }

    HammerBrother brother() {
        return brother(BODY_ROW);
    }

    /** A brother who never jumps during a test. */
    HammerBrother groundedBrother() {
        final HammerBrother brother = brother();
        brother.setJumpWaitTicks(Integer.MAX_VALUE);
        return brother;
    }

    /** One game tick: the level counter, the brother, then the projectiles, as the engine orders them. */
    void tick(final HammerBrother brother) {
        levelFrameCounter.tick();
        brother.motionUpdate();
        projectiles.postCollision();
    }

    void tick(final HammerBrother brother, final int ticks) {
        for (int tick = 0; tick < ticks; tick++) {
            tick(brother);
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
        when(collisionGrid.findClosestPlayerTo(anyDouble(), anyDouble())).thenReturn(Optional.of(player));
        players.add(player);
        return player;
    }

    Optional<Hammer> hammer() {
        return projectiles.getActiveProjectiles().stream()
            .filter(Hammer.class::isInstance)
            .map(Hammer.class::cast)
            .findFirst();
    }
}
