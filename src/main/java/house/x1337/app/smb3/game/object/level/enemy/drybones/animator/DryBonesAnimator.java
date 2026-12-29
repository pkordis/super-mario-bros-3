package house.x1337.app.smb3.game.object.level.enemy.drybones.animator;

import com.jme3.texture.Texture;
import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.game.object.level.enemy.animator.EnemyAnimator;
import house.x1337.app.smb3.game.object.level.enemy.animator.EnemyLook;
import house.x1337.app.smb3.game.object.level.enemy.drybones.DryBones;
import house.x1337.app.smb3.model.game.enemy.asset.DryBonesAnimatorAssets;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.HashMap;
import java.util.Map;

@Getter
@Singleton
@RequiredArgsConstructor
public final class DryBonesAnimator implements EnemyAnimator<DryBonesAnimatorAssets, DryBones> {
    private final String framesPath = "drybones";
    private final Class<DryBonesAnimatorAssets> assetsType = DryBonesAnimatorAssets.class;
    private final Map<EnemyLook, DryBonesAnimatorAssets> assetsByLook = new HashMap<>();

    @Override
    public Texture frameTexture(final DryBones dryBones) {
        final DryBonesAnimatorAssets assets = assetsFor(dryBones);
        if (dryBones.isDefeated()) {
            return assets.killed();
        }
        if (dryBones.isCrumbling()) {
            return assets.crumbling();
        }
        if (dryBones.isLyingInAHeap()) {
            return assets.collapsed()[dryBones.headRaisePixels()];
        }
        return assets.walk()[dryBones.walkFrameIndex()];
    }
}
