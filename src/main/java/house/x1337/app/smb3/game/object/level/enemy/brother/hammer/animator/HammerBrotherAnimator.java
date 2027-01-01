package house.x1337.app.smb3.game.object.level.enemy.brother.hammer.animator;

import com.jme3.texture.Texture;
import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.game.object.level.enemy.animator.EnemyAnimator;
import house.x1337.app.smb3.game.object.level.enemy.animator.EnemyLook;
import house.x1337.app.smb3.game.object.level.enemy.brother.hammer.HammerBrother;
import house.x1337.app.smb3.model.game.enemy.asset.ThrowingBrotherAnimatorAssets;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.HashMap;
import java.util.Map;

@Getter
@Singleton
@RequiredArgsConstructor
public final class HammerBrotherAnimator implements EnemyAnimator<ThrowingBrotherAnimatorAssets, HammerBrother> {
    private final String framesPath = "brother/hammer";
    private final Class<ThrowingBrotherAnimatorAssets> assetsType = ThrowingBrotherAnimatorAssets.class;
    private final Map<EnemyLook, ThrowingBrotherAnimatorAssets> assetsByLook = new HashMap<>();

    @Override
    public Texture frameTexture(final HammerBrother brother) {
        final ThrowingBrotherAnimatorAssets assets = assetsFor(brother);
        if (brother.isDefeated()) {
            return assets.raisedArm()[0];
        }
        final Texture[] frames = brother.isArmRaised() ? assets.raisedArm() : assets.walk();
        return frames[brother.walkFrameIndex()];
    }
}
