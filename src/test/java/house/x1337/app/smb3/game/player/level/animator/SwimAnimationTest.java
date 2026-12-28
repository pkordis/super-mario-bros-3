package house.x1337.app.smb3.game.player.level.animator;

import com.jme3.texture.Texture;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.model.game.player.PlayerIdentity;
import house.x1337.app.smb3.model.game.player.level.asset.ShrunkAnimatorAssets;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static house.x1337.app.smb3.game.player.level.animator.BaseLevelScenePlayerAnimator.SWIM_IDLE_FRAME_KEY_BASE;
import static house.x1337.app.smb3.game.player.level.animator.BaseLevelScenePlayerAnimator.SWIM_STROKE_FRAME_KEY_BASE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

/** Which swim frame a swimmer shows, tick by tick. */
class SwimAnimationTest {
    private final ShrunkAnimator animator = new ShrunkAnimator(mock(GameEngine.class), mock(PlayerIdentity.class));

    @BeforeEach
    void prepare() {
        final Texture[] three = {mock(Texture.class), mock(Texture.class), mock(Texture.class)};
        final Texture[] four = {mock(Texture.class), mock(Texture.class), mock(Texture.class), mock(Texture.class)};
        animator.setAssets(new ShrunkAnimatorAssets(
            null, null, null, null, four, null, null, null, three, three, three, four
        ));
    }

    @Test
    @DisplayName("Still, the idle paddle changes every 16 ticks of the level")
    void idleWhenStill() {
        // Execute
        final List<Integer> frames = new ArrayList<>();
        for (int ticks = 0; ticks < 64; ticks += 16) {
            frames.add(animator.nextSwimFrameKey(0, false, ticks) - SWIM_IDLE_FRAME_KEY_BASE);
        }

        // Verify
        assertThat(frames).containsExactly(0, 1, 2, 3);
    }

    @Test
    @DisplayName("A stroke shows its three frames twice, seven ticks each at rest, then the last frame, then idles")
    void oneStroke() {
        // Execute
        final List<Integer> frames = new ArrayList<>();
        frames.add(animator.nextSwimFrameKey(0, true, 0));
        for (int tick = 1; tick < 44; tick++) {
            frames.add(animator.nextSwimFrameKey(0, false, tick));
        }

        // Verify
        assertThat(frames.subList(0, 7)).containsOnly(SWIM_STROKE_FRAME_KEY_BASE);
        assertThat(frames.get(7)).isEqualTo(SWIM_STROKE_FRAME_KEY_BASE + 1);
        assertThat(frames.get(14)).isEqualTo(SWIM_STROKE_FRAME_KEY_BASE + 2);
        assertThat(frames.get(21)).as("The cycle again").isEqualTo(SWIM_STROKE_FRAME_KEY_BASE);
        assertThat(frames.get(42)).as("Its last frame, once more").isEqualTo(SWIM_STROKE_FRAME_KEY_BASE + 2);
        assertThat(frames.get(43)).isGreaterThanOrEqualTo(SWIM_IDLE_FRAME_KEY_BASE);
    }

    @Test
    @DisplayName("A press during a stroke queues one more, which starts over from the first frame")
    void aQueuedStroke() {
        // Prepare
        animator.nextSwimFrameKey(0, true, 0);
        for (int tick = 1; tick < 10; tick++) {
            animator.nextSwimFrameKey(0, tick == 5, tick);
        }

        // Execute
        int frame = 0;
        for (int tick = 10; tick < 43; tick++) {
            frame = animator.nextSwimFrameKey(0, false, tick);
        }

        // Verify
        assertThat(frame).as("The second stroke has just begun").isEqualTo(SWIM_STROKE_FRAME_KEY_BASE);
    }
}
