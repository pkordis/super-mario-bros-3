package house.x1337.app.smb3.game.object.level.placement;

import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.level.scene.LevelScene;
import house.x1337.app.smb3.game.object.level.platform.CableBoundWoodenPlatformMotionManager;
import house.x1337.app.smb3.game.object.level.platform.WoodenPlatformMotionManager;
import house.x1337.app.smb3.model.settings.GameSettings;
import house.x1337.app.smb3.repository.GameSettingsRepository;
import house.x1337.app.smb3.service.GameSettingsService;
import house.x1337.app.smb3.service.ObjectStampService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.List;

import static house.x1337.app.smb3.enumeration.TimerPace.REAL_TIME;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

/** Reading a level's placements gives the platforms' managers the off-screen setting in effect. */
class ObjectSpawnerSettingsTest {
    private final GameEngine gameEngine = mock(GameEngine.class);
    private final GameSettingsService gameSettingsService = new GameSettingsService(mock(GameSettingsRepository.class));
    private final WoodenPlatformMotionManager woodenPlatforms = new WoodenPlatformMotionManager();
    private final CableBoundWoodenPlatformMotionManager cableBoundPlatforms =
        new CableBoundWoodenPlatformMotionManager();
    private MockedStatic<StaticBeanFactory> staticBeanFactory;
    private ObjectSpawner spawner;

    @BeforeEach
    void prepare() {
        final LevelScene levelScene = mock(LevelScene.class);
        when(gameEngine.getLevelScene()).thenReturn(levelScene);
        when(gameEngine.getGameSettingsService()).thenReturn(gameSettingsService);
        doReturn(List.of(woodenPlatforms, cableBoundPlatforms)).when(gameEngine).getMotionManagers();
        staticBeanFactory = mockStatic(StaticBeanFactory.class);
        staticBeanFactory
            .when(() -> StaticBeanFactory.getBean(ObjectStampService.class))
            .thenReturn(mock(ObjectStampService.class));
        spawner = new ObjectSpawner(gameEngine);
    }

    @AfterEach
    void tearDown() {
        staticBeanFactory.close();
    }

    @Test
    @DisplayName("By default the platforms' managers remove a platform as soon as it is off the screen")
    void theSettingIsOffByDefault() {
        // Execute
        spawner.spawn();

        // Verify
        assertThat(woodenPlatforms.isKeepingPlatformsNearTheirPlacement()).isFalse();
        assertThat(cableBoundPlatforms.isKeepingPlatformsNearTheirPlacement()).isFalse();
    }

    @Test
    @DisplayName("With the setting on, every platforms' manager keeps platforms near their placement")
    void theSettingReachesEveryPlatformsManager() {
        // Prepare
        gameSettingsService.save(new GameSettings(REAL_TIME, true));

        // Execute
        spawner.spawn();

        // Verify
        assertThat(woodenPlatforms.isKeepingPlatformsNearTheirPlacement()).isTrue();
        assertThat(cableBoundPlatforms.isKeepingPlatformsNearTheirPlacement()).isTrue();
    }
}
