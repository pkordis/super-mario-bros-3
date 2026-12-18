package house.x1337.app.smb3.game.level.toadhouse;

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
import house.x1337.app.smb3.enumeration.ItemType;
import house.x1337.app.smb3.game.camera.OverlayState;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.model.game.DimensionsPixels;
import house.x1337.app.smb3.service.InventoryItemService;
import house.x1337.app.smb3.util.GameRenderer;
import lombok.RequiredArgsConstructor;

import java.util.Optional;

import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.GameConstants.VIEWPORT_TILES_X;
import static house.x1337.app.smb3.GameConstants.VIEWPORT_TILES_Y;
import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static java.lang.Math.floor;

/**
 * Draws a Toad House award in flight over the whole window, since it flies from the level down into the status bar.
 * A post view, like the fade, created before the fade so a fade darkens it; its node is settled after every change.
 */
@Prototype
@RequiredArgsConstructor
public class InventoryItemFlightOverlayState extends BaseAppState implements OverlayState, GameRenderer {
    public static final float SCREEN_WIDTH = VIEWPORT_TILES_X * TILE_SPRITE_SIZE;
    public static final float SCREEN_HEIGHT = VIEWPORT_TILES_Y * TILE_SPRITE_SIZE;
    static final String VIEW_NAME = "InventoryItemFlight";

    private final GameEngine gameEngine;
    private final InventoryItemService inventoryItemService = getBean(InventoryItemService.class);

    private Node node;
    private Geometry quad;
    private Material material;
    private ViewPort viewPort;
    private RenderManager renderManager;
    private ItemType shownItem;

    @Override
    protected void initialize(final Application app) {
        renderManager = app.getRenderManager();
        material = setupMaterial(app, null);
        quad = new Geometry("InventoryItemFlightQuad", new Quad(TILE_SPRITE_SIZE / SCREEN_WIDTH,
            TILE_SPRITE_SIZE / SCREEN_HEIGHT));
        quad.setMaterial(material);
        quad.setQueueBucket(Bucket.Transparent);
        quad.setCullHint(CullHint.Always);
        node = new Node(VIEW_NAME);
        node.attachChild(quad);
        viewPort = setupViewPort(app, node, VIEW_NAME, 0f);
        settle();
    }

    @Override
    public void update(final float timePerFrame) {
        final Optional<ToadHouse> toadHouse =
                gameEngine.getLevelSceneContext() instanceof final ToadHouseLevelScene scene
                    ? scene.findToadHouse()
                    : Optional.empty();
        final Optional<InventoryItemFlight> flight = toadHouse.flatMap(ToadHouse::findFlight);
        if (flight.isEmpty()) {
            quad.setCullHint(CullHint.Always);
            settle();
            return;
        }
        final ItemType item = toadHouse.get().getAward();
        if (item != shownItem) {
            shownItem = item;
            inventoryItemService.findPicture(item).ifPresent(pixels -> material.setTexture(
                "ColorMap",
                loadTexture(pixels, new DimensionsPixels(TILE_SPRITE_SIZE, TILE_SPRITE_SIZE))
            ));
        }
        quad.setLocalTranslation(
            (float) (floor(flight.get().getX()) / SCREEN_WIDTH),
            (float) ((SCREEN_HEIGHT - floor(flight.get().getY()) - TILE_SPRITE_SIZE) / SCREEN_HEIGHT),
            0f
        );
        quad.setCullHint(CullHint.Inherit);
        settle();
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
        // Always on: no flight draws nothing
    }

    @Override
    protected void onDisable() {
        // Always on: no flight draws nothing
    }

    private void settle() {
        node.updateLogicalState(0f);
        node.updateGeometricState();
    }
}
