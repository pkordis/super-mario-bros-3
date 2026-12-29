package house.x1337.app.smb3.game.object.map;

import com.jme3.scene.Geometry;
import house.x1337.app.smb3.enumeration.WorldMapLayerType;
import house.x1337.app.smb3.enumeration.WorldMapObjectTypeSingleTiled;
import house.x1337.app.smb3.game.object.SingleTiledObjectAnimator;
import house.x1337.app.smb3.model.AnimationImageResource;
import house.x1337.app.smb3.model.game.WorldMapDimensions;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Animates the world map objects of its types, each in the cell of the layer it was placed on. */
public abstract class WorldMapObjectAnimator extends SingleTiledObjectAnimator<WorldMapObject> {
    private final Map<WorldMapLayerType, Geometry> layerGeometries = new EnumMap<>(WorldMapLayerType.class);

    public abstract List<WorldMapObjectTypeSingleTiled> getSupportedTypes();
    public abstract AnimationImageResource getAnimationFrames();

    @Override
    public AnimationImageResource framesOf(final WorldMapObject object) {
        return getAnimationFrames();
    }

    public void registerMap(
        final Map<WorldMapLayerType, Geometry> layerGeometries,
        final WorldMapDimensions dimensions
    ) {
        this.layerGeometries.clear();
        this.layerGeometries.putAll(layerGeometries);
        start(dimensions.columns(), dimensions.rows());
    }

    @Override
    public void reset() {
        super.reset();
        layerGeometries.clear();
    }

    @Override
    protected boolean supports(final WorldMapObject object) {
        return getSupportedTypes().contains(object.getType());
    }

    @Override
    protected Geometry findLayerGeometry(final WorldMapObject object) {
        return layerGeometries.get(object.getLayer());
    }

    @Override
    protected boolean isPaintable() {
        return !layerGeometries.isEmpty();
    }
}
