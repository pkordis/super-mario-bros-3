package house.x1337.app.smb3.game.engine.fade;

import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.material.Material;
import com.jme3.material.RenderState.BlendMode;
import com.jme3.material.RenderState.FaceCullMode;
import com.jme3.math.ColorRGBA;
import com.jme3.math.Vector3f;
import com.jme3.renderer.Camera;
import com.jme3.renderer.RenderManager;
import com.jme3.renderer.ViewPort;
import com.jme3.renderer.queue.RenderQueue.Bucket;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial.CullHint;
import com.jme3.scene.shape.Quad;
import house.x1337.app.smb3.annotation.Prototype;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.Optional;

import static house.x1337.app.smb3.GameConstants.HUD_VIEWPORT_BOTTOM;
import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.GameConstants.VIEWPORT_TILES_X;
import static house.x1337.app.smb3.GameConstants.VIEWPORT_TILES_Y;

/**
 * Draws {@link FadingEngine}'s darkness as a black quad over the whole window, game and HUD alike, as a fade takes
 * all 32 palette entries down, the status bar's included. A closing border is drawn as four black bands over the game
 * area only, the status bar left showing.
 *
 * <p>It is a post view, which jME renders after every main view (the game and the HUD), with its own camera covering
 * the full window. Post views render in the order they were created, so the engine creates this one after the
 * foremost-sprite overlay (which it must cover) and before frame capture (which must record it).
 *
 * <p>The node sits outside {@code rootNode}, so it is settled after every change, as {@code ForemostSpriteOverlay}
 * does, or jME refuses to render it. The darkness is read once per render frame and not interpolated: a fade moves in
 * whole steps.
 */
@Slf4j
@Getter
@Prototype
@RequiredArgsConstructor
public class FadeOverlayState extends BaseAppState {
    static final String VIEW_NAME = "FadeOverlay";
    private static final String MATERIAL = "Common/MatDefs/Misc/Unshaded.j3md";
    private static final float WINDOW_WIDTH_PIXELS = VIEWPORT_TILES_X * TILE_SPRITE_SIZE;
    private static final float WINDOW_HEIGHT_PIXELS = VIEWPORT_TILES_Y * TILE_SPRITE_SIZE;

    private final FadingEngine fadingEngine;
    private final ColorRGBA colour = new ColorRGBA(0f, 0f, 0f, 0f);

    private Node node;
    private Geometry quad;
    private ViewPort viewPort;
    private RenderManager renderManager;
    private Material material;
    private Geometry topBand;
    private Geometry bottomBand;
    private Geometry leftBand;
    private Geometry rightBand;
    private float shownDarkness = -1f;
    private boolean bandsShown;

    @Override
    protected void initialize(final Application app) {
        renderManager = app.getRenderManager();

        // A unit square seen through a parallel projection over the whole window, the way the HUD's camera sees its
        // quad (HeadsUpDisplay#init), only with the full window as its viewport.
        final Camera camera = app.getCamera().clone();
        camera.setViewPort(0f, 1f, 0f, 1f);
        camera.setParallelProjection(true);
        camera.setFrustum(-1f, 1f, -0.5f, 0.5f, 0.5f, -0.5f);
        camera.setLocation(new Vector3f(0.5f, 0.5f, 0f));
        // Looking down -Z with +Y up, whatever the cloned camera was doing, so +X runs left to right on screen
        camera.lookAtDirection(new Vector3f(0f, 0f, -1f), Vector3f.UNIT_Y);

        material = new Material(app.getAssetManager(), MATERIAL);
        material.setColor("Color", colour);
        material.getAdditionalRenderState().setBlendMode(BlendMode.Alpha);
        material.getAdditionalRenderState().setFaceCullMode(FaceCullMode.Off);
        material.getAdditionalRenderState().setDepthTest(false);
        material.getAdditionalRenderState().setDepthWrite(false);

        quad = newQuad("FadeOverlayQuad", material);
        node = new Node(VIEW_NAME);
        node.attachChild(quad);

        final Material bandMaterial = material.clone();
        bandMaterial.setColor("Color", ColorRGBA.Black);
        topBand = newQuad("ClosingBorderTop", bandMaterial);
        bottomBand = newQuad("ClosingBorderBottom", bandMaterial);
        leftBand = newQuad("ClosingBorderLeft", bandMaterial);
        rightBand = newQuad("ClosingBorderRight", bandMaterial);
        for (final Geometry band : new Geometry[] {topBand, bottomBand, leftBand, rightBand}) {
            band.setCullHint(CullHint.Always);
            node.attachChild(band);
        }

        viewPort = renderManager.createPostView(VIEW_NAME, camera);
        viewPort.setClearFlags(false, false, false);
        viewPort.attachScene(node);

        show(fadingEngine.getDarkness());
        log.info("Fade overlay initialised as a post view over the whole window");
    }

    @Override
    public void update(final float timePerFrame) {
        show(fadingEngine.getDarkness());
        showBands(fadingEngine.getClosingBorder());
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
        // Always on: a fade that is not running draws nothing
    }

    @Override
    protected void onDisable() {
        // Always on: a fade that is not running draws nothing
    }

    private Geometry newQuad(
        final String name,
        final Material quadMaterial
    ) {
        final Geometry geometry = new Geometry(name, new Quad(1f, 1f));
        geometry.setMaterial(quadMaterial);
        geometry.setQueueBucket(Bucket.Transparent);
        return geometry;
    }

    private void show(final float darkness) {
        if (darkness == shownDarkness) {
            return;
        }
        shownDarkness = darkness;
        colour.a = darkness;
        material.setColor("Color", colour);
        quad.setCullHint(darkness <= 0f ? CullHint.Always : CullHint.Inherit);
        settle();
    }

    /** The bands cover the game area, which runs from the HUD's top edge to the top of the window. */
    private void showBands(final Optional<ClosingBorder> closingBorder) {
        if (closingBorder.isEmpty()) {
            if (bandsShown) {
                bandsShown = false;
                for (final Geometry band : new Geometry[] {topBand, bottomBand, leftBand, rightBand}) {
                    band.setCullHint(CullHint.Always);
                }
                settle();
            }
            return;
        }
        bandsShown = true;
        final ClosingBorder border = closingBorder.get();
        final float gameHeight = 1f - HUD_VIEWPORT_BOTTOM;
        final float top = border.getTopPixels() / WINDOW_HEIGHT_PIXELS;
        final float bottom = border.getBottomPixels() / WINDOW_HEIGHT_PIXELS;
        final float left = border.getLeftPixels() / WINDOW_WIDTH_PIXELS;
        final float right = border.getRightPixels() / WINDOW_WIDTH_PIXELS;
        place(topBand, 0f, 1f - top, 1f, top);
        place(bottomBand, 0f, HUD_VIEWPORT_BOTTOM, 1f, bottom);
        place(leftBand, 0f, HUD_VIEWPORT_BOTTOM, left, gameHeight);
        place(rightBand, 1f - right, HUD_VIEWPORT_BOTTOM, right, gameHeight);
        settle();
    }

    private void place(
        final Geometry band,
        final float x,
        final float y,
        final float width,
        final float height
    ) {
        if (width <= 0f || height <= 0f) {
            band.setCullHint(CullHint.Always);
            return;
        }
        band.setCullHint(CullHint.Inherit);
        band.setLocalTranslation(x, y, 0f);
        band.setLocalScale(width, height, 1f);
    }

    private void settle() {
        node.updateLogicalState(0f);
        node.updateGeometricState();
    }
}
