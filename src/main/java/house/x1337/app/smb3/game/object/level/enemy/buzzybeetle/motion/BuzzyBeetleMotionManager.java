package house.x1337.app.smb3.game.object.level.enemy.buzzybeetle.motion;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.game.object.level.enemy.buzzybeetle.BuzzyBeetle;
import house.x1337.app.smb3.game.object.level.enemy.motion.EnemyMotionManager;
import house.x1337.app.smb3.game.object.level.reward.animation.ScorePopupAnimation;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Getter
@Singleton
@RequiredArgsConstructor
public final class BuzzyBeetleMotionManager implements EnemyMotionManager<BuzzyBeetle> {
    private final Class<BuzzyBeetle> type = BuzzyBeetle.class;
    private final List<BuzzyBeetle> activeInstances = new ArrayList<>();
    private final List<ScorePopupAnimation> activeScorePopups = new ArrayList<>();
}
