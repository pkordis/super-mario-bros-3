package house.x1337.app.smb3.game.object.level.enemy.boomboom;

import com.jme3.material.Material;
import com.jme3.math.ColorRGBA;
import com.jme3.renderer.ViewPort;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.AIR;
import static house.x1337.app.smb3.game.level.area.MovingAreaMeshes.MOVING_GEOMETRY_SUFFIX;

/**
 * Cycles the level's backdrop through orange, green, purple and pink, one colour a tick, for a number of ticks, then
 * puts the backdrop it found back. The whole air layer, its moving part included, is filled with the colour, and so
 * is the viewport behind it.
 */
@RequiredArgsConstructor
public final class BackgroundColourRotation {
    private static final String COLOUR_MAP = "ColorMap";
    private static final String COLOUR = "Color";

    private final ViewPort viewPort;
    private final Node rootNode;
    private final ColorRGBA[] colours = {
        colour(254, 129, 112),
        colour(92, 228, 48),
        colour(146, 144, 255),
        colour(254, 204, 197)
    };
    private final Map<Geometry, Material> airMaterials = new IdentityHashMap<>();
    private final List<Material> fills = new ArrayList<>();

    private ColorRGBA backdrop;
    @Getter
    private int ticks;

    /** Starts the cycle over for {@code ticks} ticks; a cycle under way keeps the backdrop it found. */
    public void start(final int ticks) {
        if (this.ticks == 0) {
            backdrop = viewPort.getBackgroundColor().clone();
            fillTheAirLayer();
        }
        this.ticks = ticks;
    }

    public void tick() {
        if (ticks == 0) {
            return;
        }
        final ColorRGBA colour = colours[ticks % colours.length];
        ticks--;
        if (ticks == 0) {
            restore();
            return;
        }
        viewPort.setBackgroundColor(colour);
        fills.forEach(fill -> fill.setColor(COLOUR, colour));
    }

    /** Ends a cycle under way at once, the backdrop put back. */
    public void stop() {
        if (ticks > 0) {
            ticks = 0;
            restore();
        }
    }

    private void fillTheAirLayer() {
        for (final String name : List.of(AIR.getLayerName(), AIR.getLayerName() + MOVING_GEOMETRY_SUFFIX)) {
            final Spatial spatial = rootNode.getChild(name);
            if (spatial instanceof final Geometry geometry && geometry.getMaterial() != null) {
                final Material original = geometry.getMaterial();
                final Material fill = original.clone();
                fill.clearParam(COLOUR_MAP);
                fill.setColor(COLOUR, backdrop);
                airMaterials.put(geometry, original);
                fills.add(fill);
                geometry.setMaterial(fill);
            }
        }
    }

    private void restore() {
        viewPort.setBackgroundColor(backdrop);
        airMaterials.forEach(Geometry::setMaterial);
        airMaterials.clear();
        fills.clear();
    }

    private ColorRGBA colour(final int red, final int green, final int blue) {
        return new ColorRGBA(red / 255f, green / 255f, blue / 255f, 1f);
    }
}
