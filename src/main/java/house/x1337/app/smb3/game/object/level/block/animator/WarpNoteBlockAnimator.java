package house.x1337.app.smb3.game.object.level.block.animator;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.game.object.level.LevelObjectType;
import house.x1337.app.smb3.model.AnimationImageResource;
import lombok.Getter;
import org.springframework.beans.factory.annotation.Value;

import java.util.List;

import static house.x1337.app.smb3.enumeration.LevelObjectTypeSingleTiled.NOTE_BLOCK_WARP;

@Getter
@Singleton
public final class WarpNoteBlockAnimator extends BaseNoteBlockAnimator {
    private final List<LevelObjectType> supportedTypes = List.of(NOTE_BLOCK_WARP);

    @Value("classpath:/sprites/object/block/note/warp/frame_{0,3}.png")
    private AnimationImageResource animationFrames;
}
