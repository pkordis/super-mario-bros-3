package house.x1337.app.smb3.game.object.level.enemy.podoboo.animator;

import com.jme3.texture.Texture;
import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.game.object.level.enemy.animator.EnemyAnimator;
import house.x1337.app.smb3.game.object.level.enemy.animator.EnemyLook;
import house.x1337.app.smb3.game.object.level.enemy.podoboo.Podoboo;
import house.x1337.app.smb3.model.game.enemy.asset.PodobooAnimatorAssets;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.HashMap;
import java.util.Map;

@Getter
@Singleton
@RequiredArgsConstructor
public final class PodobooAnimator implements EnemyAnimator<PodobooAnimatorAssets, Podoboo> {
    private final String framesPath = "podoboo";
    private final Class<PodobooAnimatorAssets> assetsType = PodobooAnimatorAssets.class;
    private final Map<EnemyLook, PodobooAnimatorAssets> assetsByLook = new HashMap<>();

    @Override
    public Texture frameTexture(final Podoboo podoboo) {
        final PodobooAnimatorAssets assets = assetsFor(podoboo);
        if (podoboo.isDefeated()) {
            return assets.falling()[assets.falling().length - 1];
        }
        final Texture[] frames = podoboo.isShownFalling() ? assets.falling() : assets.rising();
        return frames[podoboo.getFrameIndex()];
    }
}
