package house.x1337.app.smb3.game.object.level.enemy;

import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.shape.Quad;
import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.game.camera.ScreenPixelGrid;
import house.x1337.app.smb3.game.collision.StaticEnvironmentCollisionGrid;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.engine.LevelFrameCounter;
import house.x1337.app.smb3.game.level.scene.LevelScene;
import house.x1337.app.smb3.game.object.level.LevelObject;
import house.x1337.app.smb3.game.object.level.effect.LavaSplashMotionManager;
import house.x1337.app.smb3.game.object.level.enemy.drybones.animator.DryBonesAnimator;
import house.x1337.app.smb3.game.object.level.enemy.podoboo.animator.PodobooAnimator;
import house.x1337.app.smb3.game.object.level.enemy.rotodisc.animator.RotoDiscAnimator;
import house.x1337.app.smb3.game.object.level.lava.LavaLevelObject;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.game.sound.SoundPlayer;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.LevelSceneDimensions;
import house.x1337.app.smb3.model.game.player.PlayerPosition;
import house.x1337.app.smb3.model.game.player.PlayerRuntimeState;
import lombok.Getter;
import org.mockito.MockedStatic;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

import static house.x1337.app.smb3.GameConstants.EMPTY_LEVEL_OBJECT;
import static house.x1337.app.smb3.enumeration.PlayerVisibility.FOREGROUND;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.Mockito.doCallRealMethod;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

/**
 * A level for the fortress enemies: a floor along {@link #FLOOR_ROW}, lava along {@link #LAVA_ROW} with more below it,
 * walls where a test puts them, a level frame counter the world ticks, and animators that hand out bare quads.
 */
@Getter
public final class FortressEnemyTestWorld implements AutoCloseable {
    public static final int COLUMNS = 64;
    public static final int ROWS = 30;
    public static final int FLOOR_ROW = 12;
    public static final int LAVA_ROW = 24;

    private final StaticEnvironmentCollisionGrid collisionGrid = mock(StaticEnvironmentCollisionGrid.class);
    private final GameEngine gameEngine = mock(GameEngine.class);
    private final LevelFrameCounter levelFrameCounter = new LevelFrameCounter();
    private final Set<Coordinates> walls = new HashSet<>();
    private final SoundPlayer soundPlayer = mock(SoundPlayer.class);
    private final PodobooAnimator podobooAnimator = mock(PodobooAnimator.class);
    private final RotoDiscAnimator rotoDiscAnimator = mock(RotoDiscAnimator.class);
    private final DryBonesAnimator dryBonesAnimator = mock(DryBonesAnimator.class);
    private final LavaSplashMotionManager splashes = mock(LavaSplashMotionManager.class);
    private final MockedStatic<StaticBeanFactory> staticBeanFactory = mockStatic(StaticBeanFactory.class);

    public FortressEnemyTestWorld() {
        when(collisionGrid.findClosestPlayerTo(anyDouble(), anyDouble())).thenReturn(Optional.empty());
        when(collisionGrid.isGroundSolidTile(any()))
            .thenAnswer(invocation -> invocation.<Coordinates>getArgument(0).y() == FLOOR_ROW);
        when(collisionGrid.isWallOrCeilingSolidTile(any()))
            .thenAnswer(invocation -> walls.contains(invocation.<Coordinates>getArgument(0)));
        when(collisionGrid.getLevelObjectAt(any())).thenAnswer(invocation -> objectAt(invocation.getArgument(0)));

        final LevelScene levelScene = mock(LevelScene.class);
        when(levelScene.getDimensions()).thenReturn(new LevelSceneDimensions(COLUMNS, ROWS));
        when(gameEngine.getScreenPixelGrid()).thenReturn(new ScreenPixelGrid());
        when(gameEngine.getSoundPlayer()).thenReturn(soundPlayer);
        when(gameEngine.getLevelScene()).thenReturn(levelScene);
        when(gameEngine.getCollisionGrid()).thenReturn(collisionGrid);
        when(gameEngine.getRootNode()).thenReturn(new Node("root"));
        when(gameEngine.getLevelFrameCounter()).thenReturn(levelFrameCounter);

        when(podobooAnimator.buildSprite(any())).thenAnswer(invocation -> new Geometry("Podoboo", new Quad(1f, 1f)));
        when(rotoDiscAnimator.buildSprite(any())).thenAnswer(invocation -> new Geometry("Disc", new Quad(1f, 1f)));
        when(dryBonesAnimator.buildSprite(any())).thenAnswer(invocation -> new Geometry("Bones", new Quad(2f, 2f)));
        staticBeanFactory.when(() -> StaticBeanFactory.getBean(SoundPlayer.class)).thenReturn(soundPlayer);
        staticBeanFactory.when(() -> StaticBeanFactory.getBean(PodobooAnimator.class)).thenReturn(podobooAnimator);
        staticBeanFactory.when(() -> StaticBeanFactory.getBean(RotoDiscAnimator.class)).thenReturn(rotoDiscAnimator);
        staticBeanFactory.when(() -> StaticBeanFactory.getBean(DryBonesAnimator.class)).thenReturn(dryBonesAnimator);
        staticBeanFactory.when(() -> StaticBeanFactory.getBean(LavaSplashMotionManager.class)).thenReturn(splashes);
    }

    @Override
    public void close() {
        staticBeanFactory.close();
    }

    public void wallAt(final int column, final int row) {
        walls.add(of(column, row));
    }

    /** A small, standing, foreground player at level pixels, the closest one to every enemy. */
    public LevelScenePlayer playerAt(final double x, final double y) {
        final PlayerPosition position = new PlayerPosition();
        position.setX(x);
        position.setY(y);
        final LevelScenePlayer player = mock(LevelScenePlayer.class);
        when(player.getPosition()).thenReturn(position);
        when(player.getRuntimeState()).thenReturn(new PlayerRuntimeState());
        when(player.getVisibility()).thenReturn(FOREGROUND);
        doCallRealMethod().when(player).nextKillChainReward();
        when(collisionGrid.findClosestPlayerTo(anyDouble(), anyDouble())).thenReturn(Optional.of(player));
        return player;
    }

    private LevelObject objectAt(final Coordinates cell) {
        return cell.y() >= LAVA_ROW
            ? new LavaLevelObject(gameEngine, cell, cell.y() == LAVA_ROW)
            : EMPTY_LEVEL_OBJECT;
    }
}
