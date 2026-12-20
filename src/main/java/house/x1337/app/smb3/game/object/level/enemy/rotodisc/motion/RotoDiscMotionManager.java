package house.x1337.app.smb3.game.object.level.enemy.rotodisc.motion;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.game.object.level.ActiveLevelObject;
import house.x1337.app.smb3.game.object.level.enemy.motion.EnemyMotionManager;
import house.x1337.app.smb3.game.object.level.enemy.rotodisc.RotoDisc;
import house.x1337.app.smb3.game.object.level.reward.animation.ScorePopupAnimation;
import house.x1337.app.smb3.model.game.collision.AxisAlignedBoundingBox;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * Drives the Roto-Discs. A disc is deleted only once it is {@value #DELETE_PAST_EDGE_PIXELS} px past either edge of
 * the screen: it circles 50 px from its pivot, so with the usual margins a disc whose pivot has just come into the
 * look-ahead would be deleted as soon as it spawned, or as it swung away from the screen.
 */
@Getter
@Singleton
@RequiredArgsConstructor
public final class RotoDiscMotionManager implements EnemyMotionManager<RotoDisc> {
    static final int DELETE_PAST_EDGE_PIXELS = 128;

    private final Class<RotoDisc> type = RotoDisc.class;
    private final List<RotoDisc> activeInstances = new ArrayList<>();
    private final List<ScorePopupAnimation> activeScorePopups = new ArrayList<>();

    @Override
    public boolean isPastTheDeletionEdge(final ActiveLevelObject instance, final AxisAlignedBoundingBox screen) {
        final double x = instance.getPosition().x();
        return x <= screen.left() - DELETE_PAST_EDGE_PIXELS || x > screen.right() + DELETE_PAST_EDGE_PIXELS;
    }
}
