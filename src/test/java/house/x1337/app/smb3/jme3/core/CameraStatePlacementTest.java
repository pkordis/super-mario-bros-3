package house.x1337.app.smb3.jme3.core;

import com.jme3.renderer.Camera;
import com.jme3.scene.Node;
import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.game.camera.ScreenPixelGrid;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;

/**
 * The camera is placed when the game asks for it, after the frame's sprites are placed, so it shows the target where
 * this frame put it rather than where the previous frame left it.
 */
class CameraStatePlacementTest {
    private static final float TOLERANCE = 1e-5f;

    private MockedStatic<StaticBeanFactory> staticBeanFactory;

    @BeforeEach
    void prepare() {
        staticBeanFactory = mockStatic(
            StaticBeanFactory.class,
            invocation -> mock(invocation.<Class<?>>getArgument(0))
        );
    }

    @AfterEach
    void tearDown() {
        staticBeanFactory.close();
    }

    @Test
    @DisplayName("Placing the camera puts it on the target as it stands at that moment")
    void theCameraIsPlacedOnTheTargetAsItStands() {
        // Prepare
        final CameraState cameraState = new CameraState();
        final Camera camera = new Camera(1024, 768);
        cameraState.setCamera3D(camera);
        cameraState.setScreenPixelGrid(new ScreenPixelGrid());
        final Node player = new Node("PlayerNode");
        player.setLocalTranslation(5, 3, 0);
        cameraState.setTarget(player);
        cameraState.placeOnTarget();

        // Execute - the frame moves the target on, then places the camera
        player.setLocalTranslation(6, 4, 0);
        cameraState.placeOnTarget();

        // Verify
        assertThat(camera.getLocation().x).isCloseTo(6, within(TOLERANCE));
        assertThat(camera.getLocation().y).isCloseTo(4, within(TOLERANCE));
    }

    @Test
    @DisplayName("A scroll provider is read when the camera is placed, not before")
    void theScrollProviderIsReadWhenPlaced() {
        // Prepare
        final CameraState cameraState = new CameraState();
        final Camera camera = new Camera(1024, 768);
        cameraState.setCamera3D(camera);
        cameraState.setScreenPixelGrid(new ScreenPixelGrid());
        cameraState.setTarget(new Node("PlayerNode"));
        final float[] scrollX = {10};
        cameraState.setHorizontalScrollProvider(() -> scrollX[0]);

        // Execute
        scrollX[0] = 10.25f;
        cameraState.placeOnTarget();

        // Verify
        assertThat(camera.getLocation().x).isCloseTo(10.25f, within(TOLERANCE));
    }

    @Test
    @DisplayName("A locked camera stays where it was locked, wherever the target goes")
    void aLockHoldsUntilAnotherProvider() {
        // Prepare
        final CameraState cameraState = new CameraState();
        final Camera camera = new Camera(1024, 768);
        cameraState.setCamera3D(camera);
        cameraState.setScreenPixelGrid(new ScreenPixelGrid());
        final Node player = new Node("PlayerNode");
        cameraState.setTarget(player);

        // Execute
        cameraState.lockAt(12, 7);
        player.setLocalTranslation(20, 3, 0);
        cameraState.placeOnTarget();

        // Verify
        assertThat(camera.getLocation().x).isCloseTo(12, within(TOLERANCE));
        assertThat(camera.getLocation().y).isCloseTo(7, within(TOLERANCE));
    }
}
