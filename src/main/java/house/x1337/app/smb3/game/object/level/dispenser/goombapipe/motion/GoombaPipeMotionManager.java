package house.x1337.app.smb3.game.object.level.dispenser.goombapipe.motion;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.game.object.level.dispenser.goombapipe.GoombaPipe;
import house.x1337.app.smb3.game.object.level.dispenser.motion.DispenserMotionManager;
import house.x1337.app.smb3.game.object.level.reward.animation.ScorePopupAnimation;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Getter
@Singleton
@RequiredArgsConstructor
public final class GoombaPipeMotionManager implements DispenserMotionManager<GoombaPipe> {
    private final Class<GoombaPipe> type = GoombaPipe.class;
    private final List<GoombaPipe> activeInstances = new ArrayList<>();
    private final List<ScorePopupAnimation> activeScorePopups = new ArrayList<>();
}
