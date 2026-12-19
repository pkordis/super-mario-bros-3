package house.x1337.app.smb3.event;

import house.x1337.app.smb3.game.engine.GameEngineAware;
import house.x1337.app.smb3.model.event.GameEngineStoppedEvent;
import house.x1337.app.smb3.model.event.LevelCompletedEvent;
import house.x1337.app.smb3.model.event.LevelSceneResetRequestedEvent;
import house.x1337.app.smb3.model.event.PlayerDiedEvent;
import house.x1337.app.smb3.model.event.PortalTransitRequestedEvent;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;

public interface TestSessionEventListener extends GameEventBusAware, GameEngineAware {
    @PostConstruct
    default void subscribeListeners() {
        final GameEventBus gameEventBus = getGameEventBus();
        gameEventBus.subscribe(GameEngineStoppedEvent.class, event -> onGameEngineStopped());
        gameEventBus.subscribe(PlayerDiedEvent.class, event -> onPlayerDied());
        gameEventBus.subscribe(LevelSceneResetRequestedEvent.class, event -> requestLevelSceneRestart());
        gameEventBus.subscribe(LevelCompletedEvent.class, this::onLevelCompleted);
        gameEventBus.subscribe(PortalTransitRequestedEvent.class, this::onPortalTransitRequested);
    }

    @PreDestroy
    default void unsubscribeListeners() {
        getGameEventBus().unsubscribe(GameEngineStoppedEvent.class);
    }

    void onGameEngineStopped();
    void onLevelSceneRestart();
    void requestLevelSceneRestart();
    void onPortalTransitRequested(PortalTransitRequestedEvent event);

    default void onPlayerDied() {
        requestLevelSceneRestart();
    }

    default void onLevelCompleted() {
        requestLevelSceneRestart();
    }

    default void onLevelCompleted(final LevelCompletedEvent event) {
        onLevelCompleted();
    }
}
