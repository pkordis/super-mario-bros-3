package house.x1337.app.smb3.game.object.level.block;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.game.object.level.MotionManager;
import lombok.extern.slf4j.Slf4j;

/**
 * The run of the multi-coin brick being emptied, of which there is one at a time. Its first hit starts the run, and
 * the brick keeps giving coins only while its run lasts. Starting a run on another brick ends the previous one. See
 * kb/coin-brick.md.
 */
@Slf4j
@Singleton
public final class MultiCoinRun implements MotionManager {
    public static final int DURATION_TICKS = 200;

    private Block block;
    private int ticksLeft;

    public void start(final Block block) {
        this.block = block;
        ticksLeft = DURATION_TICKS;
        log.debug("Multi-coin run started at {}x{}", block.getOffset().x(), block.getOffset().y());
    }

    public boolean isRunningFor(final Block block) {
        return this.block == block && ticksLeft > 0;
    }

    public void end(final Block block) {
        if (this.block == block) {
            reset();
        }
    }

    @Override
    public void update() {
        countDown();
    }

    /** The run keeps counting while a player halts gameplay. */
    @Override
    public void updateWhileHalted() {
        countDown();
    }

    @Override
    public void reset() {
        block = null;
        ticksLeft = 0;
    }

    private void countDown() {
        if (ticksLeft > 0) {
            ticksLeft--;
        }
    }
}
