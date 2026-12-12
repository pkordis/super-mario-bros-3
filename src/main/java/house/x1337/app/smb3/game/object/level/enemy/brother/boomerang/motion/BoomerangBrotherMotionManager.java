package house.x1337.app.smb3.game.object.level.enemy.brother.boomerang.motion;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.game.object.level.enemy.brother.boomerang.BoomerangBrother;
import house.x1337.app.smb3.game.object.level.enemy.motion.EnemyMotionManager;
import house.x1337.app.smb3.game.object.level.reward.animation.ScorePopupAnimation;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Getter
@Singleton
@RequiredArgsConstructor
public final class BoomerangBrotherMotionManager implements EnemyMotionManager<BoomerangBrother> {
    private final Class<BoomerangBrother> type = BoomerangBrother.class;
    private final List<BoomerangBrother> activeInstances = new ArrayList<>();
    private final List<ScorePopupAnimation> activeScorePopups = new ArrayList<>();
}
