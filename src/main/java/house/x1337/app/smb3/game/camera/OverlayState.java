package house.x1337.app.smb3.game.camera;

import com.jme3.app.Application;
import com.jme3.material.Material;
import com.jme3.material.RenderState;
import com.jme3.math.ColorRGBA;
import com.jme3.math.Vector3f;
import com.jme3.renderer.Camera;
import com.jme3.renderer.ViewPort;
import com.jme3.scene.Node;

import static com.jme3.math.Vector3f.UNIT_Y;

public interface OverlayState {
    String MATERIAL = "Common/MatDefs/Misc/Unshaded.j3md";

    /**
     * A unit square seen through a parallel projection over the window's full width, from {@code viewportBottom} (a
     * fraction of the window's height) to its top, the way the HUD's camera sees its quad.
     */
    default ViewPort setupViewPort(
        final Application application,
        final Node node,
        final String viewportName,
        final float viewportBottom
    ) {
        final Camera camera = application.getCamera().clone();
        camera.setViewPort(0f, 1f, viewportBottom, 1f);
        camera.setParallelProjection(true);
        camera.setFrustum(-1f, 1f, -0.5f, 0.5f, 0.5f, -0.5f);
        camera.setLocation(new Vector3f(0.5f, 0.5f, 0f));
        // Looking down -Z with +Y up, whatever the cloned camera was doing, so +X runs left to right on screen
        camera.lookAtDirection(new Vector3f(0f, 0f, -1f), UNIT_Y);

        final ViewPort viewPort = application.getRenderManager().createPostView(viewportName, camera);
        viewPort.setClearFlags(false, false, false);
        viewPort.attachScene(node);
        return viewPort;
    }

    default Material setupMaterial(
        final Application app,
        final ColorRGBA colour
    ) {
        final Material material = new Material(app.getAssetManager(), MATERIAL);
        if (colour != null) {
            material.setColor("Color", colour);
        }
        material.getAdditionalRenderState().setBlendMode(RenderState.BlendMode.Alpha);
        material.getAdditionalRenderState().setFaceCullMode(RenderState.FaceCullMode.Off);
        material.getAdditionalRenderState().setDepthTest(false);
        material.getAdditionalRenderState().setDepthWrite(false);
        return material;
    }
}
