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
 * The splashes a Podoboo makes as it drops into the lava and as it leaps out of it. A splash sits on the 16 px row
 * band of the point {@value #RAISE_PIXELS} px above where it is made, {@value #BAND_OFFSET_PIXELS} px into that band.
 */
@Getter
@Singleton
@RequiredArgsConstructor
public final class LavaSplashMotionManager implements AnimationOnlyMotionManager<LavaSplashAnimation> {
    static final int BAND_PIXELS = 16;
    static final int BAND_OFFSET_PIXELS = 19;
    static final int RAISE_PIXELS = 4;

    private final List<LavaSplashAnimation> activeAnimations = new ArrayList<>();
    private final Class<LavaSplashAnimation> animationType = LavaSplashAnimation.class;

    @Value("classpath:/sprites/effect/splash/"
        + "<splash_1,splash_2,splash_3,droplet,droplet_sparkle_0,droplet_sparkle_1,droplet_sparkle_2>_<left,right>.png")
    private AnimationImageResource animationFrames;

    /**
     * Starts a splash for an object at level pixels {@code x}, {@code y}: at its left edge, on the surface band.
     *
     * @return where the splash's top-left corner is, in level pixels
     */
    public Coordinates splashAt(final GameEngine gameEngine, final double x, final double y) {
        final int band = floorDiv((int) floor(y) - RAISE_PIXELS, BAND_PIXELS) * BAND_PIXELS;
        final Coordinates topLeft = Coordinates.of((int) floor(x), band + BAND_OFFSET_PIXELS);
        spawn(gameEngine, topLeft);
        return topLeft;
    }
}
