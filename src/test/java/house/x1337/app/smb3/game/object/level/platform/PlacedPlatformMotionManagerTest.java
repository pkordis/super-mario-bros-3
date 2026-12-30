package house.x1337.app.smb3.game.object.level.platform;

import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.level.scene.LevelScene;
import house.x1337.app.smb3.jme3.core.CameraState;
import house.x1337.app.smb3.model.game.LevelSceneDimensions;
import house.x1337.app.smb3.model.game.collision.AxisAlignedBoundingBox;
import house.x1337.app.smb3.model.game.motion.PixelPosition;
import house.x1337.app.smb3.model.ui.tile.Tile;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.concurrent.atomic.AtomicInteger;

import static house.x1337.app.smb3.enumeration.WoodenPlatformBehaviour.OSCILLATE_HORIZONTALLY_LONG;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * When the placed platforms' manager removes a platform off the screen. The platform is placed on cell (10, 8), at
 * X 160, and has been moved to X 64. The screen's left edge is at X 120, so the platform is past the left deletion
 * edge (48 px out) while its placement is in the view.
 */
class PlacedPlatformMotionManagerTest {
    private static final double SCREEN_LEFT = 120;

    private final GameEngine gameEngine = mock(GameEngine.class);
    private final CameraState cameraState = mock(CameraState.class);
    private final WoodenPlatformMotionManager manager = new WoodenPlatformMotionManager();
    private final AtomicInteger removals = new AtomicInteger();
    private WoodenPlatform platform;
    private double screenLeft = SCREEN_LEFT;

    @BeforeEach
    void prepare() {
        final LevelScene levelScene = mock(LevelScene.class);
        when(levelScene.getDimensions()).thenReturn(new LevelSceneDimensions(100, 15));
        when(gameEngine.getLevelScene()).thenReturn(levelScene);
        when(gameEngine.getCameraState()).thenReturn(cameraState);
        when(cameraState.getActiveObjectRegion(0))
            .thenAnswer(invocation -> new AxisAlignedBoundingBox(screenLeft, 0, screenLeft + 256, 240));
        doReturn(new ArrayList<>()).when(gameEngine).getAllPlayers();
        platform = new WoodenPlatform(gameEngine, of(10, 8));
        platform.init();
        platform.dress(new Tile[1][3], OSCILLATE_HORIZONTALLY_LONG);
        platform.setSpawnedIntoScene(true);
        platform.setPosition(new PixelPosition(64, 128));
        platform.setOnRemoval(removals::incrementAndGet);
        manager.spawn(platform);
    }

    @Test
    @DisplayName("With the setting off, a platform past the deletion edge is removed though its placement is in view")
    void withTheSettingOffThePlatformIsRemoved() {
        // Execute
        manager.update();

        // Verify
        assertThat(manager.getActiveInstances()).isEmpty();
        assertThat(removals.get()).as("Its placement is given back").isEqualTo(1);
    }

    @Test
    @DisplayName("With the setting on, a platform past the deletion edge keeps moving while its placement is in view")
    void withTheSettingOnThePlatformKeepsMoving() {
        // Prepare
        manager.setKeepingPlatformsNearTheirPlacement(true);

        // Execute
        manager.update();

        // Verify
        assertThat(manager.getActiveInstances()).containsExactly(platform);
        assertThat(platform.getPosition().x()).as("It moved this tick").isNotEqualTo(64.0);
        assertThat(removals.get()).isZero();
    }

    @Test
    @DisplayName("With the setting on, the platform is removed once its placement is past the deletion edge too")
    void withTheSettingOnThePlatformIsRemovedOnceItsPlacementIsOut() {
        // Prepare
        manager.setKeepingPlatformsNearTheirPlacement(true);
        // The placement at X 160 is past the left deletion edge once the screen's left edge is at X 208 or more
        screenLeft = 208;

        // Execute
        manager.update();

        // Verify
        assertThat(manager.getActiveInstances()).isEmpty();
        assertThat(removals.get()).isEqualTo(1);
    }

    @Test
    @DisplayName("With the setting on, a platform whose placement is past the edge but which is itself in view stays")
    void withTheSettingOnAPlatformInViewStays() {
        // Prepare
        manager.setKeepingPlatformsNearTheirPlacement(true);
        platform.setPosition(new PixelPosition(300, 128));
        screenLeft = 208;

        // Execute
        manager.update();

        // Verify
        assertThat(manager.getActiveInstances()).containsExactly(platform);
    }
}
