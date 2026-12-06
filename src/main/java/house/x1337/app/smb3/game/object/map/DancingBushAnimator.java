package house.x1337.app.smb3.game.object.map;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.enumeration.WorldMapObjectTypeSingleTiled;
import house.x1337.app.smb3.model.AnimationImageResource;
import lombok.Getter;
import org.springframework.beans.factory.annotation.Value;

import java.util.List;

import static house.x1337.app.smb3.enumeration.WorldMapObjectTypeSingleTiled.DANCING_BUSH;

@Getter
@Singleton
public final class DancingBushAnimator extends WorldMapObjectAnimator {
    private final List<WorldMapObjectTypeSingleTiled> supportedTypes = List.of(DANCING_BUSH);
    private final int ticksPerFrame = 18;

    @Value("classpath:/sprites/map/bush/dancing/frame_{0,3}.png")
    private AnimationImageResource animationFrames;
}
