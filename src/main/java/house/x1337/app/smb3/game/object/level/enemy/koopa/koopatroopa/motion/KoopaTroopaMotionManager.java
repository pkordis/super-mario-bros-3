package house.x1337.app.smb3.game.object.level.enemy.koopa.koopatroopa.motion;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.game.object.level.enemy.koopa.koopatroopa.KoopaTroopa;
import house.x1337.app.smb3.game.object.level.enemy.motion.EnemyMotionManager;
import house.x1337.app.smb3.game.object.level.reward.animation.ScorePopupAnimation;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Getter
@Singleton
@RequiredArgsConstructor
public final class KoopaTroopaMotionManager implements EnemyMotionManager<KoopaTroopa> {
    private final Class<KoopaTroopa> type = KoopaTroopa.class;
    private final List<KoopaTroopa> activeInstances = new ArrayList<>();
    private final List<ScorePopupAnimation> activeScorePopups = new ArrayList<>();
}
