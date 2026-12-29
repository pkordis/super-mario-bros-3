package house.x1337.app.smb3.game.object;

import com.jme3.scene.Geometry;
import com.jme3.texture.Image;
import house.x1337.app.smb3.model.AnimationImageResource;
import house.x1337.app.smb3.model.game.Coordinates;
import lombok.Getter;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static java.util.Collections.newSetFromMap;
import static lombok.AccessLevel.PROTECTED;

/**
 * Plays one looping animation on a population of single-tiled objects by painting each frame into the cell of the
 * baked layer texture that holds the object. Subclasses say which layer geometry an object is painted into, and
 * define the frames of an object and the ticks each frame shows for.
 */
public abstract class SingleTiledObjectAnimator<A extends AnimatableSingleTiledObject> implements Animator {
    @Getter(PROTECTED)
    private final List<A> animatableObjects = new ArrayList<>();
    private final Set<Coordinates> pausedOffsets = new HashSet<>();
    private int rows;
    private int columns;
    private int currentFrame;
    private int tick;
    @Getter
    private boolean frozen;

    protected abstract Geometry findLayerGeometry(A object);
    protected abstract boolean isPaintable();
    protected abstract boolean supports(A object);
    protected abstract int getTicksPerFrame();
    public abstract AnimationImageResource framesOf(A object);

    public void add(final A object) {
        if (supports(object)) {
            animatableObjects.add(object);
        }
    }

    public void update() {
        if (frozen || !isPaintable() || animatableObjects.isEmpty()) {
            return;
        }
        tick++;
        if (tick % getTicksPerFrame() != 0) {
            return;
        }
        final int nextFrame = (currentFrame + 1) % framesOf(animatableObjects.getFirst()).number();
        paintFrame(nextFrame);
        currentFrame = nextFrame;
    }

    @Override
    public void reset() {
        animatableObjects.clear();
        frozen = false;
    }

    public void freeze() {
        frozen = true;
    }

    public void unregisterAt(final Coordinates offset) {
        animatableObjects.removeIf(object -> object.getOffset().equals(offset));
    }

    public void pauseAt(final Coordinates offset) {
        pausedOffsets.add(offset);
    }

    public void resumeAt(final Coordinates offset) {
        pausedOffsets.remove(offset);
    }

    public boolean isPausedAt(final Coordinates offset) {
        return pausedOffsets.contains(offset);
    }

    /** Starts the animation over from its first frame on a layer of {@code columns} by {@code rows} cells. */
    protected void start(final int columns, final int rows) {
        this.columns = columns;
        this.rows = rows;
        this.tick = 0;
        this.currentFrame = 0;
        this.frozen = false;
        if (isPaintable()) {
            paintFrame(0);
        }
    }

    protected int[] getFramePixels(
        final A object,
        final int frameIndex
    ) {
        return framesOf(object).getFrameRgbData(frameIndex);
    }

    public int[] getCurrentFramePixels(final A object) {
        return getFramePixels(object, currentFrame);
    }

    protected void repaintCurrentFrame() {
        if (!isPaintable() || animatableObjects.isEmpty()) {
            return;
        }
        paintFrame(currentFrame);
    }

    /**
     * Writes one 16 x 16 tile of ARGB pixels into the cell {@code offset} of a baked layer buffer, whose row 0 is the
     * bottom of the layer.
     */
    protected void writeTile(
        final ByteBuffer byteBuffer,
        final int layerRows,
        final int imageWidth,
        final int[] pixels,
        final Coordinates offset
    ) {
        for (int spriteRow = 0; spriteRow < TILE_SPRITE_SIZE; spriteRow++) {
            final int imageRow = (layerRows - 1 - offset.y()) * TILE_SPRITE_SIZE + (TILE_SPRITE_SIZE - 1 - spriteRow);
            for (int spriteColumn = 0; spriteColumn < TILE_SPRITE_SIZE; spriteColumn++) {
                final int imageColumn = offset.x() * TILE_SPRITE_SIZE + spriteColumn;
                final int argb = pixels[spriteRow * TILE_SPRITE_SIZE + spriteColumn];
                final int indexOffset = (imageRow * imageWidth + imageColumn) * 4;
                byteBuffer.put(indexOffset, (byte) ((argb >> 16) & 0xFF)); // R
                byteBuffer.put(indexOffset + 1, (byte) ((argb >> 8) & 0xFF)); // G
                byteBuffer.put(indexOffset + 2, (byte) (argb & 0xFF)); // B
                byteBuffer.put(indexOffset + 3, (byte) ((argb >> 24) & 0xFF)); // A
            }
        }
    }

    private void paintFrame(final int frameIndex) {
        final int imageWidth = columns * TILE_SPRITE_SIZE;
        final Set<Image> paintedImages = newSetFromMap(new IdentityHashMap<>());
        for (final A object : animatableObjects) {
            // A paused object is drawn by someone else for now, e.g. a block during its bounce
            final Geometry geometry = findLayerGeometry(object);
            if (geometry == null || pausedOffsets.contains(object.getOffset())) {
                continue;
            }
            final Image image = (geometry.getMaterial().getTextureParam("ColorMap").getTextureValue()).getImage();
            writeTile(image.getData(0), rows, imageWidth, getFramePixels(object, frameIndex), object.getOffset());
            paintedImages.add(image);
        }
        paintedImages.forEach(Image::setUpdateNeeded);
    }
}
