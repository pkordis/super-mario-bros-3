package house.x1337.app.smb3.game.object.map;

import com.jme3.material.MatParamTexture;
import com.jme3.material.Material;
import com.jme3.scene.Geometry;
import com.jme3.shader.VarType;
import com.jme3.texture.Image;
import com.jme3.texture.Texture2D;
import com.jme3.util.BufferUtils;
import house.x1337.app.smb3.enumeration.WorldMapLayerType;
import house.x1337.app.smb3.enumeration.WorldMapObjectTypeSingleTiled;
import house.x1337.app.smb3.model.AnimationImageResource;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.WorldMapDimensions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static com.jme3.texture.Image.Format.RGBA8;
import static com.jme3.texture.image.ColorSpace.sRGB;
import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.ACTIVE_MAP_OBJECTS;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.DECORATIONS;
import static house.x1337.app.smb3.enumeration.WorldMapObjectTypeSingleTiled.DANCING_BUSH;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * A map object animator paints its frames into the cell of the layer each object sits on, one frame every
 * {@value #TICKS_PER_FRAME} ticks, and stops for a paused cell, a freeze or a reset.
 */
class WorldMapObjectAnimatorTest {
    private static final int TICKS_PER_FRAME = 18;
    private static final int FIRST_FRAME_RED = 10;
    private static final int COLUMNS = 3;
    private static final int ROWS = 2;

    private final DancingBushAnimator animator = new DancingBushAnimator();
    private final ByteBuffer decorations = layerBuffer();
    private final ByteBuffer activeMapObjects = layerBuffer();
    private final Map<WorldMapLayerType, Geometry> layers = Map.of(
        DECORATIONS, geometryOver(decorations),
        ACTIVE_MAP_OBJECTS, geometryOver(activeMapObjects)
    );

    @BeforeEach
    void prepare() {
        ReflectionTestUtils.setField(animator, "animationFrames", animationFrames());
    }

    @Test
    @DisplayName("The Dancing Bush plays its own four frames at 18 ticks a frame")
    void theDancingBushDefinesItsAnimation() {
        // Prepare
        final DancingBushAnimator fresh = new DancingBushAnimator();

        // Verify
        assertThat(fresh.getTicksPerFrame()).isEqualTo(TICKS_PER_FRAME);
        assertThat(fresh.getSupportedTypes()).containsExactly(DANCING_BUSH);
        for (int frame = 0; frame < 4; frame++) {
            assertThat(getClass().getResource("/sprites/map/bush/dancing/frame_" + frame + ".png"))
                .as("Frame %d is on the class path", frame)
                .isNotNull();
        }
    }

    @Test
    @DisplayName("Registering paints the first frame into the object's cell, on its own layer only")
    void registeringPaintsTheFirstFrame() {
        // Prepare
        animator.add(bushAt(of(2, 0), DECORATIONS));

        // Execute
        animator.registerMap(layers, new WorldMapDimensions(COLUMNS, ROWS));

        // Verify
        assertThat(redAt(decorations, of(2, 0))).isEqualTo(FIRST_FRAME_RED);
        assertThat(redAt(decorations, of(0, 0))).as("Another cell is untouched").isZero();
        assertThat(redAt(decorations, of(2, 1))).as("The row below is untouched").isZero();
        assertThat(redAt(activeMapObjects, of(2, 0))).as("Another layer is untouched").isZero();
    }

    @Test
    @DisplayName("The frame advances every 18 ticks and loops after the fourth")
    void theFramesCycle() {
        // Prepare
        animator.add(bushAt(of(1, 1), ACTIVE_MAP_OBJECTS));
        animator.registerMap(layers, new WorldMapDimensions(COLUMNS, ROWS));

        // Execute & Verify
        tick(TICKS_PER_FRAME - 1);
        assertThat(redAt(activeMapObjects, of(1, 1))).as("Still frame 0 a tick early").isEqualTo(FIRST_FRAME_RED);
        tick(1);
        assertThat(redAt(activeMapObjects, of(1, 1))).isEqualTo(FIRST_FRAME_RED + 1);
        tick(TICKS_PER_FRAME * 3);
        assertThat(redAt(activeMapObjects, of(1, 1))).as("Back to frame 0").isEqualTo(FIRST_FRAME_RED);
    }

    @Test
    @DisplayName("A paused cell keeps its pixels while the others animate")
    void aPausedCellIsLeftAlone() {
        // Prepare
        animator.add(bushAt(of(0, 0), DECORATIONS));
        animator.add(bushAt(of(1, 0), DECORATIONS));
        animator.registerMap(layers, new WorldMapDimensions(COLUMNS, ROWS));
        animator.pauseAt(of(0, 0));

        // Execute
        tick(TICKS_PER_FRAME);

        // Verify
        assertThat(animator.isPausedAt(of(0, 0))).isTrue();
        assertThat(redAt(decorations, of(0, 0))).isEqualTo(FIRST_FRAME_RED);
        assertThat(redAt(decorations, of(1, 0))).isEqualTo(FIRST_FRAME_RED + 1);
    }

    @Test
    @DisplayName("A frozen animator stops on the frame it shows")
    void aFreezeStopsTheFrames() {
        // Prepare
        animator.add(bushAt(of(0, 0), DECORATIONS));
        animator.registerMap(layers, new WorldMapDimensions(COLUMNS, ROWS));

        // Execute
        animator.freeze();
        tick(TICKS_PER_FRAME * 2);

        // Verify
        assertThat(animator.isFrozen()).isTrue();
        assertThat(redAt(decorations, of(0, 0))).isEqualTo(FIRST_FRAME_RED);
    }

    @Test
    @DisplayName("A reset drops the objects and the layers, so nothing is painted until the next map")
    void aResetDropsEverything() {
        // Prepare
        animator.add(bushAt(of(0, 0), DECORATIONS));
        animator.registerMap(layers, new WorldMapDimensions(COLUMNS, ROWS));

        // Execute
        animator.reset();
        tick(TICKS_PER_FRAME);

        // Verify
        assertThat(redAt(decorations, of(0, 0))).isEqualTo(FIRST_FRAME_RED);
    }

    @Test
    @DisplayName("An object of a type the animator does not play is not added")
    void anotherTypeIsNotAdded() {
        // Prepare
        final WorldMapObjectAnimator other = new NoTypeAnimator(animationFrames());

        // Execute
        other.add(bushAt(of(0, 0), DECORATIONS));
        other.registerMap(layers, new WorldMapDimensions(COLUMNS, ROWS));

        // Verify
        assertThat(redAt(decorations, of(0, 0))).isZero();
    }

    private static final class NoTypeAnimator extends WorldMapObjectAnimator {
        private final AnimationImageResource animationFrames;

        private NoTypeAnimator(final AnimationImageResource animationFrames) {
            this.animationFrames = animationFrames;
        }

        @Override
        public List<WorldMapObjectTypeSingleTiled> getSupportedTypes() {
            return List.of();
        }

        @Override
        public AnimationImageResource getAnimationFrames() {
            return animationFrames;
        }

        @Override
        protected int getTicksPerFrame() {
            return 1;
        }
    }

    private void tick(final int ticks) {
        for (int tick = 0; tick < ticks; tick++) {
            animator.update();
        }
    }

    private WorldMapObject bushAt(final Coordinates cell, final WorldMapLayerType layer) {
        return new WorldMapObject(cell, DANCING_BUSH, layer);
    }

    /** Four frames, each one solid colour whose red channel is its index above {@value #FIRST_FRAME_RED}. */
    private AnimationImageResource animationFrames() {
        final AnimationImageResource frames = mock(AnimationImageResource.class);
        when(frames.number()).thenReturn(4);
        when(frames.getFrameRgbData(anyInt())).thenAnswer(invocation -> {
            final int[] pixels = new int[TILE_SPRITE_SIZE * TILE_SPRITE_SIZE];
            Arrays.fill(pixels, 0xFF000000 | (FIRST_FRAME_RED + (int) invocation.getArgument(0)) << 16);
            return pixels;
        });
        return frames;
    }

    /** The red channel at the top left pixel of {@code cell}; the buffer's row 0 is the bottom of the layer. */
    private int redAt(final ByteBuffer buffer, final Coordinates cell) {
        final int imageRow = (ROWS - 1 - cell.y()) * TILE_SPRITE_SIZE + TILE_SPRITE_SIZE - 1;
        final int imageColumn = cell.x() * TILE_SPRITE_SIZE;
        return buffer.get((imageRow * COLUMNS * TILE_SPRITE_SIZE + imageColumn) * 4) & 0xFF;
    }

    private ByteBuffer layerBuffer() {
        return BufferUtils.createByteBuffer(COLUMNS * ROWS * TILE_SPRITE_SIZE * TILE_SPRITE_SIZE * 4);
    }

    private Geometry geometryOver(final ByteBuffer buffer) {
        final Image image = new Image(RGBA8, COLUMNS * TILE_SPRITE_SIZE, ROWS * TILE_SPRITE_SIZE, buffer, sRGB);
        final MatParamTexture textureParam = new MatParamTexture(VarType.Texture2D, "ColorMap", new Texture2D(image),
            sRGB);
        final Material material = mock(Material.class);
        when(material.getTextureParam(anyString())).thenReturn(textureParam);
        final Geometry geometry = mock(Geometry.class);
        when(geometry.getMaterial()).thenReturn(material);
        return geometry;
    }
}
