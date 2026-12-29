package house.x1337.app.smb3.game.object.level.block.animator;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.game.object.level.ColorVariantObjectAnimator;
import house.x1337.app.smb3.game.object.level.LevelObjectType;
import house.x1337.app.smb3.game.object.level.block.SwitchBlock;
import lombok.Getter;

import java.util.List;

import static house.x1337.app.smb3.enumeration.LevelObjectTypeSingleTiled.SWITCH_BLOCK;

/**
 * Shimmers the P-Switch ({@link SwitchBlock}): three distinct images played A-B-C-B, so {@code frame_3.png} is a copy
 * of {@code frame_1.png}. See kb/sprites_extraction/08-animated-background-tiles-the-shimmer-cycle.md.
 */
@Getter
@Singleton
public final class SwitchBlockAnimator extends ColorVariantObjectAnimator<SwitchBlock> {
    private final List<LevelObjectType> supportedTypes = List.of(SWITCH_BLOCK);
    private final int ticksPerFrame = 8;
    private final String animationFramesPath = "classpath:/sprites/object/block/switch/{variant}/frame_{0,3}.png";
}
