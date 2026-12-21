package house.x1337.app.smb3.game.level.area;

import com.jme3.scene.Mesh;
import com.jme3.scene.VertexBuffer;
import com.jme3.util.BufferUtils;
import house.x1337.app.smb3.enumeration.LevelSceneLayerType;
import house.x1337.app.smb3.model.game.LevelSceneDimensions;
import house.x1337.app.smb3.model.game.MovingArea;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.DECORATIONS_AIR;
import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.DECORATIONS_LAND;
import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.INTERACTIVE_OBJECTS;
import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.STATIC_ENVIRONMENT;

/**
 * Splits a baked layer in two meshes over the same texture: the level with a hole where the moving area is, and the
 * moving area alone, which is moved down by its offset. Both read the one texture, so whatever is drawn into the
 * layer later (a block's animation) shows in whichever part it falls in. The land decorations, the static environment
 * and the interactive objects move; the air, the air decorations and the NPCs never do.
 *
 * <p>The moving parts are drawn behind every layer they come out of, still in their own order, so the area slides
 * underneath the static part of the level: whatever is drawn around the hole covers it.
 */
public final class MovingAreaMeshes {
    public static final String MOVING_GEOMETRY_SUFFIX = "-Moving";
    private static final float MOVING_DEPTH_DIVISOR = 4;
    private static final Set<LevelSceneLayerType> MOVING_LAYERS = Set.of(
        DECORATIONS_LAND,
        INTERACTIVE_OBJECTS,
        STATIC_ENVIRONMENT
    );

    public boolean moves(final LevelSceneLayerType layer) {
        return MOVING_LAYERS.contains(layer);
    }

    /** The depth of a layer's moving part: in front of the air decorations, behind the land decorations. */
    public float depthOf(final LevelSceneLayerType layer) {
        final float front = DECORATIONS_AIR.getZ();
        return front + (layer.getZ() - front) / MOVING_DEPTH_DIVISOR;
    }

    /** The whole level but the moving area, in world units (one per tile, Y up). */
    public Mesh aroundTheArea(final LevelSceneDimensions dimensions, final MovingArea area) {
        final float columns = dimensions.columns();
        final float rows = dimensions.rows();
        final float left = area.getUpperLeft().x();
        final float right = area.getLowerRight().x() + 1;
        final float bottom = rows - (area.getLowerRight().y() + 1);
        final float top = rows - area.getUpperLeft().y();
        final List<float[]> rectangles = new ArrayList<>();
        rectangles.add(new float[] {0, 0, left, rows});
        rectangles.add(new float[] {right, 0, columns, rows});
        rectangles.add(new float[] {left, 0, right, bottom});
        rectangles.add(new float[] {left, top, right, rows});
        return meshOf(rectangles, dimensions);
    }

    /** The moving area alone, where it is drawn before it moves. */
    public Mesh ofTheArea(final LevelSceneDimensions dimensions, final MovingArea area) {
        final float rows = dimensions.rows();
        return meshOf(List.<float[]>of(new float[] {
            area.getUpperLeft().x(),
            rows - (area.getLowerRight().y() + 1),
            area.getLowerRight().x() + 1,
            rows - area.getUpperLeft().y()
        }), dimensions);
    }

    private Mesh meshOf(final List<float[]> rectangles, final LevelSceneDimensions dimensions) {
        final List<float[]> kept = rectangles.stream().filter(r -> r[2] > r[0] && r[3] > r[1]).toList();
        final float[] positions = new float[kept.size() * 12];
        final float[] textureCoordinates = new float[kept.size() * 8];
        final short[] indices = new short[kept.size() * 6];
        for (int i = 0; i < kept.size(); i++) {
            final float[] r = kept.get(i);
            final float[] corners = {r[0], r[1], r[2], r[1], r[2], r[3], r[0], r[3]};
            for (int corner = 0; corner < 4; corner++) {
                final float x = corners[corner * 2];
                final float y = corners[corner * 2 + 1];
                positions[i * 12 + corner * 3] = x;
                positions[i * 12 + corner * 3 + 1] = y;
                positions[i * 12 + corner * 3 + 2] = 0;
                textureCoordinates[i * 8 + corner * 2] = x / dimensions.columns();
                textureCoordinates[i * 8 + corner * 2 + 1] = y / dimensions.rows();
            }
            final short base = (short) (i * 4);
            final short[] quad = {base, (short) (base + 1), (short) (base + 2), base, (short) (base + 2),
                (short) (base + 3)};
            System.arraycopy(quad, 0, indices, i * 6, 6);
        }
        final Mesh mesh = new Mesh();
        mesh.setBuffer(VertexBuffer.Type.Position, 3, BufferUtils.createFloatBuffer(positions));
        mesh.setBuffer(VertexBuffer.Type.TexCoord, 2, BufferUtils.createFloatBuffer(textureCoordinates));
        mesh.setBuffer(VertexBuffer.Type.Index, 3, BufferUtils.createShortBuffer(indices));
        mesh.updateBound();
        return mesh;
    }
}
