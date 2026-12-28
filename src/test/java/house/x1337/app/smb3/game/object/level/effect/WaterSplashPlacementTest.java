package house.x1337.app.smb3.game.object.level.effect;

import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.model.game.Coordinates;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;

/** Where a splash in water sits: 2 px into the 16 px band, of the object's point 4 px up, or of the player's. */
class WaterSplashPlacementTest {
    @Test
    @DisplayName("An object's splash is on the band of its top 4 px up; the player's on the band given")
    void placement() {
        // Prepare
        final SplashMotionManager manager = new SplashMotionManager();
        try (MockedStatic<StaticBeanFactory> beans = mockStatic(StaticBeanFactory.class)) {
            beans.when(() -> StaticBeanFactory.getBean(eq(SplashAnimation.class), any(), any(), any()))
                .thenReturn(mock(SplashAnimation.class));
            final GameEngine gameEngine = mock(GameEngine.class);

            // Execute
            final Coordinates object = manager.splashObjectInWater(gameEngine, 40.5, 370.0);
            final Coordinates player = manager.splashPlayerInWater(gameEngine, 100.25, 383.0);

            // Verify
            assertThat(object).as("366 is in the band from 352").isEqualTo(of(40, 352 + 2));
            assertThat(player).isEqualTo(of(100, 368 + 2));
            assertThat(manager.getActiveAnimations()).hasSize(2);
        }
    }
}
