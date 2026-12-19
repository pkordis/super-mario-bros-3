package house.x1337.app.smb3.game.object.level.projectile;

import com.jme3.asset.AssetManager;
import com.jme3.texture.Texture;
import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.game.object.Animator;
import house.x1337.app.smb3.model.game.asset.loader.AnimatorAssetsLoader;
import house.x1337.app.smb3.model.game.projectile.asset.PlayerFireballAnimatorAssets;
import lombok.RequiredArgsConstructor;

import static com.jme3.texture.Texture.MagFilter.Nearest;
import static com.jme3.texture.Texture.MinFilter.NearestNoMipMaps;
import static com.jme3.texture.Texture.WrapMode.EdgeClamp;

/** The player fireball's two patterns and its four poof frames, loaded once. */
@Singleton
@RequiredArgsConstructor
public final class PlayerFireballAnimator implements Animator {
    public static final String FRAMES_CONTEXT = "sprites/projectile/player_fireball/";

    private PlayerFireballAnimatorAssets assets;

    public Texture flightTexture(
        final AssetManager assetManager,
        final int pattern
    ) {
        return assetsFor(assetManager).frames()[pattern];
    }

    public Texture poofTexture(
        final AssetManager assetManager,
        final int frame
    ) {
        return assetsFor(assetManager).poof()[frame];
    }

    @Override
    public void reset() {
        assets = null;
    }

    private PlayerFireballAnimatorAssets assetsFor(final AssetManager assetManager) {
        if (assets == null) {
            assets = AnimatorAssetsLoader.load(
                PlayerFireballAnimatorAssets.class,
                FRAMES_CONTEXT,
                filename -> loadSprite(assetManager, FRAMES_CONTEXT + filename)
            );
        }
        return assets;
    }

    private Texture loadSprite(
        final AssetManager assetManager,
        final String path
    ) {
        final Texture texture = assetManager.loadTexture(path);
        texture.setMagFilter(Nearest);
        texture.setMinFilter(NearestNoMipMaps);
        texture.setWrap(EdgeClamp);
        return texture;
    }
}
