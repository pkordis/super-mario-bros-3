package house.x1337.app.smb3.game.object.level.block.animator;

import house.x1337.app.smb3.game.object.level.ColorVariantObjectAnimator;
import house.x1337.app.smb3.game.object.level.block.Block;
import house.x1337.app.smb3.game.time.PowerSwitchTimeWindow;
import lombok.Getter;

import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;

/**
 * Animates a note block look. Every look has three distinct images played A-B-C-B, so {@code frame_3.png} is a copy
 * of {@code frame_1.png}. While a P-Switch is active the blocks stand still on the first frame.
 */
@Getter
public abstract class BaseNoteBlockAnimator extends ColorVariantObjectAnimator<Block> {
    private final PowerSwitchTimeWindow powerSwitchTimeWindow = getBean(PowerSwitchTimeWindow.class);
    private final int ticksPerFrame = 8;

    private boolean frozenOnFirstFrame;

    @Override
    public void update() {
        repaintOnWindowChange();
        super.update();
    }

    @Override
    public void updateWhileHalted() {
        repaintOnWindowChange();
    }

    @Override
    protected int[] getFramePixels(
        final Block block,
        final int frameIndex
    ) {
        return super.getFramePixels(block, powerSwitchTimeWindow.isActive() ? 0 : frameIndex);
    }

    private void repaintOnWindowChange() {
        if (frozenOnFirstFrame != powerSwitchTimeWindow.isActive()) {
            frozenOnFirstFrame = powerSwitchTimeWindow.isActive();
            repaintCurrentFrame();
        }
    }
}
