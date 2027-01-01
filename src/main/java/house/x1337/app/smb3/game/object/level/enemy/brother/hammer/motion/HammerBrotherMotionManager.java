package house.x1337.app.smb3.game.object.level.enemy.brother.hammer.motion;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.game.object.level.enemy.brother.hammer.HammerBrother;
import house.x1337.app.smb3.game.object.level.enemy.motion.EnemyMotionManager;
import house.x1337.app.smb3.game.object.level.reward.animation.ScorePopupAnimation;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Getter
@Singleton
@RequiredArgsConstructor
public final class HammerBrotherMotionManager implements EnemyMotionManager<HammerBrother> {
    private final Class<HammerBrother> type = HammerBrother.class;
    private final List<HammerBrother> activeInstances = new ArrayList<>();
    private final List<ScorePopupAnimation> activeScorePopups = new ArrayList<>();
}
