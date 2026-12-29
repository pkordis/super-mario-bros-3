package house.x1337.app.smb3.game.object.level.block.animator;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.game.object.level.ColorVariantObjectAnimator;
import house.x1337.app.smb3.game.object.level.LevelObjectType;
import house.x1337.app.smb3.game.object.level.block.Block;
import lombok.Getter;

import java.util.List;

import static house.x1337.app.smb3.enumeration.LevelObjectTypeSingleTiled.QUESTION_BLOCK;
import static house.x1337.app.smb3.enumeration.LevelObjectTypeSingleTiled.QUESTION_SWITCH_BLOCK_SPAWNER;

@Getter
@Singleton
public final class QuestionBlockAnimator extends ColorVariantObjectAnimator<Block> {
    private final List<LevelObjectType> supportedTypes = List.of(
        QUESTION_BLOCK,
        QUESTION_SWITCH_BLOCK_SPAWNER
    );
    private final int ticksPerFrame = 8;
    private final String animationFramesPath = "classpath:/sprites/object/block/question/{variant}/frame_{0,3}.png";
}
