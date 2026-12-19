package house.x1337.app.smb3.game.player.factory;

import house.x1337.app.smb3.game.player.PlayerData;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.player.Player;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.game.player.map.WorldMapPlayer;

import java.util.function.Consumer;

import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;

public interface PlayerFactory {
    static Player spawn(
        final PlayerData playerData,
        final Consumer<Player> onSpawn,
        final GameEngine gameEngine
    ) {
        final Player player = switch (gameEngine.getGameContext()) {
            case LEVEL_SCENE -> getBean(
                LevelScenePlayer.class,
                gameEngine,
                playerData
            );
            case WORLD_MAP -> getBean(WorldMapPlayer.class, gameEngine, gameEngine.getWorldMapRun());
            case BONUS_GAME -> throw new IllegalStateException("A bonus game has no player");
        };
        onSpawn.accept(player);
        return player;
    }
}
