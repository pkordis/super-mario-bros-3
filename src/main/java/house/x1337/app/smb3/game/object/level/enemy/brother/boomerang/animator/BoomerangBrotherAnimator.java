package house.x1337.app.smb3.game.object.level.enemy.brother.boomerang.animator;

import com.jme3.texture.Texture;
import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.game.object.level.enemy.animator.EnemyAnimator;
import house.x1337.app.smb3.game.object.level.enemy.animator.EnemyLook;
import house.x1337.app.smb3.game.object.level.enemy.brother.boomerang.BoomerangBrother;
import house.x1337.app.smb3.model.game.enemy.asset.ThrowingBrotherAnimatorAssets;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.HashMap;
import java.util.Map;

@Getter
@Singleton
@RequiredArgsConstructor
public final class BoomerangBrotherAnimator implements EnemyAnimator<ThrowingBrotherAnimatorAssets, BoomerangBrother> {
    private final String framesPath = "brother/boomerang";
    private final Class<ThrowingBrotherAnimatorAssets> assetsType = ThrowingBrotherAnimatorAssets.class;
    private final Map<EnemyLook, ThrowingBrotherAnimatorAssets> assetsByLook = new HashMap<>();

    @Override
    public Texture frameTexture(final BoomerangBrother brother) {
        final ThrowingBrotherAnimatorAssets assets = assetsFor(brother);
        if (brother.isDefeated()) {
            return assets.raisedArm()[0];
        }
        final Texture[] frames = brother.isArmRaised() ? assets.raisedArm() : assets.walk();
        return frames[brother.walkFrameIndex()];
    }
}
