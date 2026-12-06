package house.x1337.app.smb3.game.object.level;

import com.jme3.scene.Geometry;
import house.x1337.app.smb3.game.object.SingleTiledObjectAnimator;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.LevelSceneDimensions;

import java.nio.ByteBuffer;

public abstract class LevelSceneObjectAnimatorSingleTiled<A extends AnimatableLevelObject>
        extends SingleTiledObjectAnimator<A> implements LevelSceneObjectAnimator<A> {
    private Geometry interactiveObjectsLayerGeometry;

    public void writeTile(
        final LevelSceneDimensions dimensions,
        final ByteBuffer byteBuffer,
        final int[] pixels,
        final Coordinates offset,
        final int imageWidth
    ) {
        writeTile(byteBuffer, dimensions.rows(), imageWidth, pixels, offset);
    }

    @Override
    public void registerLevel(
        final Geometry interactiveObjectsLayerGeometry,
        final LevelSceneDimensions dimensions
    ) {
        this.interactiveObjectsLayerGeometry = interactiveObjectsLayerGeometry;
        start(dimensions.columns(), dimensions.rows());
    }

    @Override
    public void reset() {
        super.reset();
        interactiveObjectsLayerGeometry = null;
    }

    @Override
    protected boolean supports(final A object) {
        return getSupportedTypes().contains(object.getType());
    }

    @Override
    protected Geometry findLayerGeometry(final A object) {
        return interactiveObjectsLayerGeometry;
    }

    @Override
    protected boolean isPaintable() {
        return interactiveObjectsLayerGeometry != null;
    }
}
