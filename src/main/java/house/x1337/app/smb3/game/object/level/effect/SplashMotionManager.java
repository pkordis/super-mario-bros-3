package house.x1337.app.smb3.game.object.level.effect;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.object.level.AnimationOnlyMotionManager;
import house.x1337.app.smb3.model.AnimationImageResource;
import house.x1337.app.smb3.model.game.Coordinates;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;

import java.util.ArrayList;
import java.util.List;

import static java.lang.Math.floor;
import static java.lang.Math.floorDiv;

/**
 * The splashes made at a surface: a Podoboo dropping into the lava and leaping out of it, and anything going into or
 * out of water. A splash sits on the 16 px row band of a point near where it is made, a few pixels into that band:
 * {@value #LAVA_BAND_OFFSET_PIXELS} for the Podoboo, {@value #WATER_BAND_OFFSET_PIXELS} in water.
 */
@Getter
@Singleton
@RequiredArgsConstructor
public final class SplashMotionManager implements AnimationOnlyMotionManager<SplashAnimation> {
    static final int BAND_PIXELS = 16;
    static final int LAVA_BAND_OFFSET_PIXELS = 19;
    static final int OBJECT_RAISE_PIXELS = 4;
    static final int WATER_BAND_OFFSET_PIXELS = 2;

    private final List<SplashAnimation> activeAnimations = new ArrayList<>();
    private final Class<SplashAnimation> animationType = SplashAnimation.class;

    @Value("classpath:/sprites/effect/splash/"
        + "<splash_1,splash_2,splash_3,droplet,droplet_sparkle_0,droplet_sparkle_1,droplet_sparkle_2>_<left,right>.png")
    private AnimationImageResource animationFrames;

    /**
     * Starts the Podoboo's splash at level pixels {@code x}, {@code y}: at its left edge, on the lava's surface band.
     *
     * @return where the splash's top-left corner is, in level pixels
     */
    public Coordinates splashAt(final GameEngine gameEngine, final double x, final double y) {
        return splashOnBand(gameEngine, x, y - OBJECT_RAISE_PIXELS, LAVA_BAND_OFFSET_PIXELS);
    }

    /**
     * Starts the splash of an object going into or out of water, for its top-left corner at {@code x}, {@code y}.
     *
     * @return where the splash's top-left corner is, in level pixels
     */
    public Coordinates splashObjectInWater(final GameEngine gameEngine, final double x, final double y) {
        return splashOnBand(gameEngine, x, y - OBJECT_RAISE_PIXELS, WATER_BAND_OFFSET_PIXELS);
    }

    /**
     * Starts the splash of the player going into or out of water, on the band of {@code bandY}.
     *
     * @return where the splash's top-left corner is, in level pixels
     */
    public Coordinates splashPlayerInWater(final GameEngine gameEngine, final double x, final double bandY) {
        return splashOnBand(gameEngine, x, bandY, WATER_BAND_OFFSET_PIXELS);
    }

    /** Splashes keep playing while gameplay is halted. */
    @Override
    public void updateWhileHalted() {
        update();
    }

    private Coordinates splashOnBand(
        final GameEngine gameEngine,
        final double x,
        final double bandY,
        final int offset
    ) {
        final int band = floorDiv((int) floor(bandY), BAND_PIXELS) * BAND_PIXELS;
        final Coordinates topLeft = Coordinates.of((int) floor(x), band + offset);
        spawn(gameEngine, topLeft);
        return topLeft;
    }
}
