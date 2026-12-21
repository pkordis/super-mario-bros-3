package house.x1337.app.smb3.game.engine;

import com.jme3.asset.AssetManager;
import house.x1337.app.smb3.enumeration.GameContext;
import house.x1337.app.smb3.game.camera.ScreenPixelGrid;
import house.x1337.app.smb3.game.collision.ActiveObjectGrid;
import house.x1337.app.smb3.game.level.scene.LevelScene;
import house.x1337.app.smb3.game.collision.StaticEnvironmentCollisionGrid;
import house.x1337.app.smb3.game.object.level.ActiveLevelObject;
import house.x1337.app.smb3.game.object.level.MotionManager;
import house.x1337.app.smb3.game.sound.SoundPlayer;
import house.x1337.app.smb3.game.sound.SoundPlayerAware;
import house.x1337.app.smb3.model.game.MovingArea;

import java.util.List;

public interface GameEngineAware extends SoundPlayerAware {
    GameEngine getGameEngine();

    default AssetManager getAssetManager() {
        return getGameEngine().getAssetManager();
    }

    default LevelScene getLevelScene() {
        return getGameEngine().getLevelScene();
    }

    default MovingArea getMovingArea() {
        return getGameEngine()
            .getLevelScene()
            .getMovingArea();
    }

    default GameContext getGameContext() {
        return getGameEngine().getGameContext();
    }

    default StaticEnvironmentCollisionGrid getCollisionGrid() {
        return getGameEngine().getCollisionGrid();
    }

    default ActiveObjectGrid<ActiveLevelObject> getActiveObjectGrid() {
        return getGameEngine().getActiveObjectGrid();
    }

    default List<? extends MotionManager> getMotionManagers() {
        return getGameEngine().getMotionManagers();
    }

    default <M extends MotionManager> List<? extends M> getMotionManagers(final Class<M> type) {
        return getMotionManagers()
            .stream()
            .filter(type::isInstance)
            .map(type::cast)
            .toList();
    }

    default ScreenPixelGrid getScreenPixelGrid() {
        return getGameEngine().getScreenPixelGrid();
    }

    @Override
    default SoundPlayer getSoundPlayer() {
        return getGameEngine().getSoundPlayer();
    }
}
