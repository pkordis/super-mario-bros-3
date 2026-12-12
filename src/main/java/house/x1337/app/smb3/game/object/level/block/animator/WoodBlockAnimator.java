package house.x1337.app.smb3.game.object.level.block.animator;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.game.object.level.LevelObjectType;
import house.x1337.app.smb3.game.object.level.LevelSceneObjectAnimatorSingleTiled;
import house.x1337.app.smb3.game.object.level.block.Block;
import house.x1337.app.smb3.model.AnimationImageResource;
import lombok.Getter;
import org.springframework.beans.factory.annotation.Value;

import java.util.List;

import static house.x1337.app.smb3.enumeration.LevelObjectTypeSingleTiled.WOOD_BLOCK_NO_REWARD;
import static house.x1337.app.smb3.enumeration.LevelObjectTypeSingleTiled.WOOD_BLOCK_WITH_REWARD;

/**
 * Paints the wood blocks, which have a single still frame, with or without a reward inside.
 */
@Getter
@Singleton
public final class WoodBlockAnimator extends LevelSceneObjectAnimatorSingleTiled<Block> {
    private final List<LevelObjectType> supportedTypes = List.of(
        WOOD_BLOCK_NO_REWARD,
        WOOD_BLOCK_WITH_REWARD
    );
    private final int ticksPerFrame = 8;

    @Value("classpath:/sprites/object/block/wood/frame_1.png")
    private AnimationImageResource animationFrames;

    @Override
    public void update() {
        // One still frame: nothing to advance
    }
}
