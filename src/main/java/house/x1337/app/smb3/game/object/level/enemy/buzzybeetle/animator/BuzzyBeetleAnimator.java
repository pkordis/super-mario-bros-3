package house.x1337.app.smb3.game.object.level.enemy.buzzybeetle.animator;

import com.jme3.scene.Geometry;
import com.jme3.texture.Texture;
import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.game.object.level.enemy.animator.EnemyAnimator;
import house.x1337.app.smb3.game.object.level.enemy.animator.EnemyLook;
import house.x1337.app.smb3.game.object.level.enemy.buzzybeetle.BuzzyBeetle;
import house.x1337.app.smb3.model.game.Dimensions;
import house.x1337.app.smb3.model.game.enemy.asset.BuzzyBeetleAnimatorAssets;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.HashMap;
import java.util.Map;

import static com.jme3.material.RenderState.FaceCullMode.Off;
import static house.x1337.app.smb3.model.game.Dimensions.fullTile;

@Getter
@Singleton
@RequiredArgsConstructor
public final class BuzzyBeetleAnimator implements EnemyAnimator<BuzzyBeetleAnimatorAssets, BuzzyBeetle> {
    public static final Dimensions SHELL_DIMENSIONS = fullTile("BuzzyBeetleShell");

    private final String framesPath = "buzzybeetle";
    private final Class<BuzzyBeetleAnimatorAssets> assetsType = BuzzyBeetleAnimatorAssets.class;
    private final Map<EnemyLook, BuzzyBeetleAnimatorAssets> assetsByLook = new HashMap<>();

    @Override
    public Texture frameTexture(final BuzzyBeetle buzzyBeetle) {
        return assetsFor(buzzyBeetle).walk()[buzzyBeetle.getWalkFrameIndex()];
    }

    public int walkFrameCount(final BuzzyBeetle buzzyBeetle) {
        return assetsFor(buzzyBeetle).walk().length;
    }

    public Geometry buildShellSprite(final BuzzyBeetle buzzyBeetle) {
        final Geometry geometry = fromTexture(
            buzzyBeetle.getAssetManager(),
            assetsFor(buzzyBeetle).shell(),
            SHELL_DIMENSIONS
        );
        geometry.getMaterial().getAdditionalRenderState().setFaceCullMode(Off);
        return geometry;
    }

    public void applyShellFrame(final BuzzyBeetle buzzyBeetle) {
        final Geometry shellGeometry = buzzyBeetle.getShellGeometry();
        if (shellGeometry == null) {
            return;
        }
        final BuzzyBeetleAnimatorAssets assets = assetsFor(buzzyBeetle);
        final Texture[] spin = assets.shellSpin();
        final Texture texture = buzzyBeetle.isRolling()
            ? spin[buzzyBeetle.getSpinBeat() % spin.length]
            : assets.shell();
        shellGeometry.getMaterial().setTexture("ColorMap", texture);
    }
}
