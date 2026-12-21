package house.x1337.app.smb3.game.level.area;

import com.jme3.scene.Mesh;
import house.x1337.app.smb3.enumeration.LevelSceneLayerType;
import house.x1337.app.smb3.model.game.LevelSceneDimensions;
import house.x1337.app.smb3.model.game.MovingArea;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.Set;

import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.DECORATIONS_AIR;
import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.DECORATIONS_LAND;
import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.INTERACTIVE_OBJECTS;
import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.STATIC_ENVIRONMENT;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;

/** Which layers a moving area moves, and the two meshes a moving layer is split into. */
class MovingAreaMeshesTest {
    private static final LevelSceneDimensions DIMENSIONS = new LevelSceneDimensions(16, 12);

    private final MovingAreaMeshes meshes = new MovingAreaMeshes();

    @ParameterizedTest
    @EnumSource(LevelSceneLayerType.class)
    @DisplayName("The land decorations, the static environment and the interactive objects move; the rest stays")
    void onlyThreeLayersMove(final LevelSceneLayerType layer) {
        // Execute & Verify
        assertThat(meshes.moves(layer))
            .isEqualTo(Set.of(DECORATIONS_LAND, INTERACTIVE_OBJECTS, STATIC_ENVIRONMENT).contains(layer));
    }

    @Test
    @DisplayName("A layer is split into the level around the area, in up to four pieces, and the area alone")
    void aLayerIsSplitAroundTheArea() {
        // Prepare
        final MovingArea inTheMiddle = MovingArea.builder().upperLeft(of(2, 1)).lowerRight(of(5, 3)).build();
        final MovingArea alongTheTop = MovingArea.builder().upperLeft(of(0, 0)).lowerRight(of(15, 3)).build();

        // Execute
        final Mesh around = meshes.aroundTheArea(DIMENSIONS, inTheMiddle);
        final Mesh aroundTheTop = meshes.aroundTheArea(DIMENSIONS, alongTheTop);
        final Mesh area = meshes.ofTheArea(DIMENSIONS, inTheMiddle);

        // Verify
        assertThat(around.getTriangleCount()).isEqualTo(8);
        assertThat(aroundTheTop.getTriangleCount()).as("Only the part below is left").isEqualTo(2);
        assertThat(area.getTriangleCount()).isEqualTo(2);
    }

    @Test
    @DisplayName("The moving parts are drawn behind the static part of every layer, in their own order, over the air")
    void theMovingPartsSlideUnderneathTheStaticPart() {
        // Execute
        final float landDecorations = meshes.depthOf(DECORATIONS_LAND);
        final float staticEnvironment = meshes.depthOf(STATIC_ENVIRONMENT);
        final float interactiveObjects = meshes.depthOf(INTERACTIVE_OBJECTS);

        // Verify
        assertThat(landDecorations).isGreaterThan(DECORATIONS_AIR.getZ());
        assertThat(staticEnvironment).isGreaterThan(landDecorations);
        assertThat(interactiveObjects).isGreaterThan(staticEnvironment).isLessThan(DECORATIONS_LAND.getZ());
    }
}
