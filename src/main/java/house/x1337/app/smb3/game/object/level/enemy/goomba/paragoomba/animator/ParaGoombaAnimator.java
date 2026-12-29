package house.x1337.app.smb3.game.object.level.enemy.goomba.paragoomba.animator;

import com.jme3.scene.Geometry;
import com.jme3.texture.Texture;
import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.game.object.level.enemy.animator.EnemyAnimator;
import house.x1337.app.smb3.game.object.level.enemy.animator.EnemyLook;
import house.x1337.app.smb3.game.object.level.enemy.goomba.paragoomba.base.ParaGoombaFamilyEnemy;
import house.x1337.app.smb3.model.game.enemy.asset.ParaGoombaAnimatorAssets;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.HashMap;
import java.util.Map;

@Getter
@Singleton
@RequiredArgsConstructor
public final class ParaGoombaAnimator implements EnemyAnimator<ParaGoombaAnimatorAssets, ParaGoombaFamilyEnemy> {
    private final String framesPath = "paragoomba";
    private final Class<ParaGoombaAnimatorAssets> assetsType = ParaGoombaAnimatorAssets.class;
    private final Map<EnemyLook, ParaGoombaAnimatorAssets> assetsByLook = new HashMap<>();

    @Override
    public Texture frameTexture(final ParaGoombaFamilyEnemy paraGoomba) {
        return assetsFor(paraGoomba).walk()[paraGoomba.getWalkFrameIndex()];
    }

    public int walkFrameCount(final ParaGoombaFamilyEnemy paraGoomba) {
        return assetsFor(paraGoomba).walk().length;
    }

    public Geometry buildWingSprite(
        final ParaGoombaFamilyEnemy paraGoomba,
        final boolean leftWing
    ) {
        return buildWingQuad(paraGoomba, wingTexture(paraGoomba, leftWing));
    }

    public void applyCurrentWingFrames(final ParaGoombaFamilyEnemy paraGoomba) {
        applyWingTexture(paraGoomba.getLeftWingGeometry(), wingTexture(paraGoomba, true));
        applyWingTexture(paraGoomba.getRightWingGeometry(), wingTexture(paraGoomba, false));
    }

    private Texture wingTexture(
        final ParaGoombaFamilyEnemy paraGoomba,
        final boolean leftWing
    ) {
        final ParaGoombaAnimatorAssets assets = assetsFor(paraGoomba);
        final Texture[] pair = paraGoomba.isWingUp() ? assets.wingUp() : assets.wingDown();
        return pair[leftWing ? 0 : 1];
    }
}
