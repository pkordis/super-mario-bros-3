package house.x1337.app.smb3.game.object.level.reward.animation;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.game.object.level.ColorVariantObjectAnimator;
import house.x1337.app.smb3.game.object.level.LevelObjectType;
import house.x1337.app.smb3.game.object.level.reward.Coin;
import house.x1337.app.smb3.game.time.PowerSwitchTimeWindow;
import lombok.Getter;

import java.util.List;

import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static house.x1337.app.smb3.enumeration.LevelObjectTypeSingleTiled.COIN_FLIPPING;

/**
 * Paints the flipping coins into the interactive-objects layer and feeds every live coin into the scene's
 * active-object broadphase each tick, so {@link Coin#onCollisionWith} can collect it. While a P-Switch window is open
 * it paints a still brick instead. See kb/p-switch/03-implementation-map.md.
 */
@Getter
@Singleton
public final class CoinAnimator extends ColorVariantObjectAnimator<Coin> {
    private static final String BRICK = "classpath:/sprites/object/brick/plain/{variant}/frame_0.png";

    private final PowerSwitchTimeWindow powerSwitchTimeWindow = getBean(PowerSwitchTimeWindow.class);
    private final List<LevelObjectType> supportedTypes = List.of(COIN_FLIPPING);
    private final int ticksPerFrame = 8;
    private final String animationFramesPath = "classpath:/sprites/object/coin/flipping/{variant}/frame_{0,3}.png";

    private boolean substituting;

    @Override
    public void update() {
        repaintOnWindowChange();
        super.update();

        // A substituted coin is a solid brick, hit through the terrain grid like any other; it is not a
        // collectable object, so it stays out of the overlap broadphase until the window closes.
        if (substituting) {
            return;
        }
        for (final Coin coin : getAnimatableObjects()) {
            coin.getGameEngine().getActiveObjectGrid().insert(coin);
        }
    }

    /** The frames stand still while gameplay is halted, but the window can still open or close. */
    @Override
    public void updateWhileHalted() {
        repaintOnWindowChange();
    }

    @Override
    protected int[] getFramePixels(
        final Coin coin,
        final int frameIndex
    ) {
        return powerSwitchTimeWindow.isActive()
            ? pictureOf(BRICK, coin).getRgbData()
            : super.getFramePixels(coin, frameIndex);
    }

    private void repaintOnWindowChange() {
        // Repaint the moment the window opens or closes rather than waiting up to 8 ticks for the next
        // frame flip; the substitution is meant to be instantaneous.
        if (substituting != powerSwitchTimeWindow.isActive()) {
            substituting = powerSwitchTimeWindow.isActive();
            repaintCurrentFrame();
        }
    }
}
