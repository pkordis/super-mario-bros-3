package house.x1337.app.smb3.game.object.level.block.animator;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.game.object.level.LevelObjectType;
import lombok.Getter;

import java.util.List;

import static house.x1337.app.smb3.enumeration.LevelObjectTypeSingleTiled.NOTE_BLOCK_NO_REWARD;
import static house.x1337.app.smb3.enumeration.LevelObjectTypeSingleTiled.NOTE_BLOCK_WITH_REWARD;

@Getter
@Singleton
public final class NoteBlockAnimator extends BaseNoteBlockAnimator {
    private final List<LevelObjectType> supportedTypes = List.of(
        NOTE_BLOCK_NO_REWARD,
        NOTE_BLOCK_WITH_REWARD
    );
    private final String animationFramesPath = "classpath:/sprites/object/block/note/normal/{variant}/frame_{0,3}.png";
}
