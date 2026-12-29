package house.x1337.app.smb3.game.object.level.lava;

import com.jme3.scene.Geometry;
import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.game.object.level.LevelObjectType;
import house.x1337.app.smb3.game.object.level.LevelSceneObjectAnimatorSingleTiled;
import house.x1337.app.smb3.game.time.PowerSwitchTimeWindow;
import house.x1337.app.smb3.model.AnimationImageResource;
import house.x1337.app.smb3.model.ImageResource;
import lombok.Getter;
import org.springframework.beans.factory.annotation.Value;

import java.util.List;

import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static house.x1337.app.smb3.enumeration.LevelObjectTypeSingleTiled.LAVA;
import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.STATIC_ENVIRONMENT;

/**
 * Bubbles the surface of the lava, in the static environment layer it is painted on, halted gameplay included (a
 * death, the time-up). While a P-Switch is active the surface stands still on a picture of its own.
 */
@Getter
@Singleton
public final class LavaAnimator extends LevelSceneObjectAnimatorSingleTiled<LavaLevelObject> {
    private final PowerSwitchTimeWindow powerSwitchTimeWindow = getBean(PowerSwitchTimeWindow.class);
    private final List<LevelObjectType> supportedTypes = List.of(LAVA);
    private final int ticksPerFrame = 8;
    private Geometry staticEnvironmentLayerGeometry;
    private boolean still;

    @Value("classpath:/sprites/object/lava/lava_surface_{1,4}.png")
    private AnimationImageResource animationFrames;

    @Value("classpath:/sprites/object/lava/lava_surface_pswitch.png")
    private ImageResource stillFrame;

    @Override
    public void update() {
        repaintOnWindowChange();
        super.update();
    }

    @Override
    public void updateWhileHalted() {
        update();
    }

    @Override
    public void reset() {
        super.reset();
        staticEnvironmentLayerGeometry = null;
    }

    @Override
    public AnimationImageResource framesOf(final LavaLevelObject lava) {
        return animationFrames;
    }

    @Override
    protected int[] getFramePixels(
        final LavaLevelObject lava,
        final int frameIndex
    ) {
        return isPowerSwitchActive() ? stillFrame.getRgbData() : super.getFramePixels(lava, frameIndex);
    }

    @Override
    protected boolean supports(final LavaLevelObject lava) {
        return super.supports(lava) && lava.isSurface();
    }

    @Override
    protected Geometry findLayerGeometry(final LavaLevelObject lava) {
        if (staticEnvironmentLayerGeometry == null) {
            staticEnvironmentLayerGeometry = lava.getGameEngine().getLayerGeometry(STATIC_ENVIRONMENT);
        }
        return staticEnvironmentLayerGeometry;
    }

    private void repaintOnWindowChange() {
        if (still != isPowerSwitchActive()) {
            still = isPowerSwitchActive();
            repaintCurrentFrame();
        }
    }

    private boolean isPowerSwitchActive() {
        return powerSwitchTimeWindow != null && powerSwitchTimeWindow.isActive();
    }
}
