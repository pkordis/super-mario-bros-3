package house.x1337.app.smb3.game.object.level.enemy.boomboom.animator;

import com.jme3.texture.Texture;
import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.game.object.level.enemy.animator.EnemyAnimator;
import house.x1337.app.smb3.game.object.level.enemy.animator.EnemyLook;
import house.x1337.app.smb3.game.object.level.enemy.boomboom.BoomBoom;
import house.x1337.app.smb3.game.object.level.enemy.boomboom.BoomBoomPhase;
import house.x1337.app.smb3.model.game.enemy.asset.BoomBoomAnimatorAssets;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.HashMap;
import java.util.Map;

@Getter
@Singleton
@RequiredArgsConstructor
public final class BoomBoomAnimator implements EnemyAnimator<BoomBoomAnimatorAssets, BoomBoom> {
    private final String framesPath = "boomboom";
    private final Class<BoomBoomAnimatorAssets> assetsType = BoomBoomAnimatorAssets.class;
    private final Map<EnemyLook, BoomBoomAnimatorAssets> assetsByLook = new HashMap<>();

    @Override
    public Texture frameTexture(final BoomBoom boomBoom) {
        final BoomBoomAnimatorAssets assets = assetsFor(boomBoom);
        if (boomBoom.getPhase() == BoomBoomPhase.DYING) {
            return assets.flash()[boomBoom.flashColour()];
        }
        return assets.frames()[boomBoom.getFrame()];
    }
}