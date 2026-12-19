package house.x1337.app.smb3.game.player.level.death;

import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.material.Material;
import com.jme3.renderer.RenderManager;
import com.jme3.renderer.ViewPort;
import com.jme3.renderer.queue.RenderQueue.Bucket;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial.CullHint;
import com.jme3.scene.shape.Quad;
import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.game.camera.OverlayState;
import house.x1337.app.smb3.util.GameRenderer;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import static house.x1337.app.smb3.GameConstants.HUD_VIEWPORT_BOTTOM;

/**
 * Draws {@link TimeUp}'s message over the level view, at its place in the game area: a post view with its own camera
 * and one quad. The engine creates it before the fade, which must darken it.
 */
@Prototype
@RequiredArgsConstructor
public class TimeUpOverlayState extends BaseAppState implements OverlayState, GameRenderer {
    static final String VIEW_NAME = "TimeUpMessage";
    static final String PICTURE_PATH = "sprites/effect/time_up/time_up.png";
    static final float SCREEN_WIDTH = 256f;
    static final float SCREEN_HEIGHT = 192f;
    static final float WIDTH = 56f;
    static final float HEIGHT = 16f;

    private final TimeUp timeUp;

    @Getter(AccessLevel.PACKAGE)
    private Geometry quad;
    @Getter(AccessLevel.PACKAGE)
    private Node node;
    private ViewPort viewPort;
    private RenderManager renderManager;

    @Override
    protected void initialize(final Application app) {
        renderManager = app.getRenderManager();
        final Material material = setupMaterial(app, null);
        material.setTexture("ColorMap", loadTexture(app.getAssetManager(), PICTURE_PATH));

        quad = new Geometry("TimeUpMessageQuad", new Quad(WIDTH / SCREEN_WIDTH, HEIGHT / SCREEN_HEIGHT));
        quad.setMaterial(material);
        quad.setQueueBucket(Bucket.Transparent);

        node = new Node(VIEW_NAME);
        node.attachChild(quad);
        viewPort = setupViewPort(app, node, VIEW_NAME, HUD_VIEWPORT_BOTTOM);
        update(0f);
    }

    @Override
    public void update(final float timePerFrame) {
        quad.setCullHint(timeUp.isShown() ? CullHint.Inherit : CullHint.Always);
        quad.setLocalTranslation(
            TimeUp.X / SCREEN_WIDTH,
            1f - (timeUp.getY() + HEIGHT) / SCREEN_HEIGHT,
            0f
        );
        node.updateLogicalState(timePerFrame);
        node.updateGeometricState();
    }

    @Override
    protected void cleanup(final Application app) {
        if (viewPort != null) {
            renderManager.removePostView(viewPort);
            viewPort = null;
        }
    }

    @Override
    protected void onEnable() {
        // Always on: the quad hides itself while there is no message
    }

    @Override
    protected void onDisable() {
        // Always on: the quad hides itself while there is no message
    }
}
