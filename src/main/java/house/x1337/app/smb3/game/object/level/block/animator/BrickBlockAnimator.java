package house.x1337.app.smb3.game.object.level.block.animator;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.game.object.level.ColorVariantObjectAnimator;
import house.x1337.app.smb3.game.object.level.LevelObjectType;
import house.x1337.app.smb3.game.object.level.block.Block;
import house.x1337.app.smb3.game.time.PowerSwitchTimeWindow;
import lombok.Getter;

import java.util.List;

import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static house.x1337.app.smb3.enumeration.LevelObjectTypeSingleTiled.BRICK_BLOCK_NO_REWARD;
import static house.x1337.app.smb3.enumeration.LevelObjectTypeSingleTiled.BRICK_BLOCK_WITH_REWARD;
import static house.x1337.app.smb3.enumeration.LevelObjectTypeSingleTiled.BRICK_SWITCH_BLOCK_SPAWNER;

@Getter
@Singleton
public final class BrickBlockAnimator extends ColorVariantObjectAnimator<Block> {
    private static final String COIN = "classpath:/sprites/object/coin/flipping/{variant}/frame_0.png";

    private final PowerSwitchTimeWindow powerSwitchTimeWindow = getBean(PowerSwitchTimeWindow.class);
    private final List<LevelObjectType> supportedTypes = List.of(
        BRICK_BLOCK_NO_REWARD,
        BRICK_BLOCK_WITH_REWARD,
        BRICK_SWITCH_BLOCK_SPAWNER
    );
    private final int ticksPerFrame = 8;
    private final String animationFramesPath = "classpath:/sprites/object/brick/plain/{variant}/frame_{0,3}.png";

    private boolean substituting;

    @Override
    public void update() {
        repaintOnWindowChange();
        super.update();
    }

    /** The frames stand still while gameplay is halted, but the window can still open or close. */
    @Override
    public void updateWhileHalted() {
        repaintOnWindowChange();
    }

    @Override
    protected int[] getFramePixels(
        final Block block,
        final int frameIndex
    ) {
        return powerSwitchTimeWindow.isActive()
            ? pictureOf(COIN, block).getRgbData()
            : super.getFramePixels(block, frameIndex);
    }

    private void repaintOnWindowChange() {
        // Repaint the moment the window opens or closes rather than waiting up to 8 ticks for the next
        // frame flip, so the brick-to-coin substitution is instantaneous.
        if (substituting != powerSwitchTimeWindow.isActive()) {
            substituting = powerSwitchTimeWindow.isActive();
            repaintCurrentFrame();
        }
    }
}
