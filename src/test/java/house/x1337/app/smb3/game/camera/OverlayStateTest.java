package house.x1337.app.smb3.game.camera;

import com.jme3.app.Application;
import com.jme3.renderer.Camera;
import com.jme3.renderer.RenderManager;
import com.jme3.renderer.ViewPort;
import com.jme3.scene.Node;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static house.x1337.app.smb3.GameConstants.HUD_VIEWPORT_BOTTOM;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * An overlay's view port spans the window's width and runs from the bottom it is given to the window's top, so a
 * picture the size of the game area covers the game area and is not stretched over the status bar too.
 */
class OverlayStateTest {
    private final OverlayState overlay = new OverlayState() {
    };

    private Application application;

    @BeforeEach
    void prepare() {
        final Camera gameCamera = new Camera(1024, 960);
        gameCamera.setViewPort(0f, 1f, HUD_VIEWPORT_BOTTOM, 1f);
        final RenderManager renderManager = mock(RenderManager.class);
        when(renderManager.createPostView(anyString(), any(Camera.class)))
            .thenAnswer(invocation -> new ViewPort(invocation.getArgument(0), invocation.getArgument(1)));
        application = mock(Application.class);
        when(application.getCamera()).thenReturn(gameCamera);
        when(application.getRenderManager()).thenReturn(renderManager);
    }

    @Test
    @DisplayName("An overlay over the game area stops at the top of the status bar")
    void aGameAreaOverlayStopsAboveTheStatusBar() {
        // Execute
        final ViewPort viewPort = overlay.setupViewPort(
            application,
            new Node("Overlay"),
            "Overlay",
            HUD_VIEWPORT_BOTTOM
        );

        // Verify
        assertThat(viewPort.getCamera().getViewPortBottom()).isEqualTo(HUD_VIEWPORT_BOTTOM);
        assertThat(viewPort.getCamera().getViewPortTop()).isEqualTo(1f);
        assertThat(viewPort.getCamera().getViewPortLeft()).isZero();
        assertThat(viewPort.getCamera().getViewPortRight()).isEqualTo(1f);
    }

    @Test
    @DisplayName("An overlay over the whole window covers the status bar too")
    void aWholeWindowOverlayCoversTheStatusBar() {
        // Execute
        final ViewPort viewPort = overlay.setupViewPort(application, new Node("Overlay"), "Overlay", 0f);

        // Verify
        assertThat(viewPort.getCamera().getViewPortBottom()).isZero();
        assertThat(viewPort.getCamera().getViewPortTop()).isEqualTo(1f);
    }
}
