package house.x1337.app.smb3.game.object.level.projectile;

import com.jme3.asset.AssetManager;
import com.jme3.asset.AssetNotFoundException;
import com.jme3.scene.Geometry;
import com.jme3.texture.Texture;
import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.game.object.Animator;
import house.x1337.app.smb3.game.sprite.MissingColorVariantSpritesException;
import house.x1337.app.smb3.model.game.ColorVariant;
import house.x1337.app.smb3.model.game.asset.loader.AnimatorAssetsLoader;
import house.x1337.app.smb3.model.game.projectile.asset.BoomerangAnimatorAssets;
import house.x1337.app.smb3.util.GameRenderer;
import lombok.RequiredArgsConstructor;

import java.io.UncheckedIOException;
import java.util.HashMap;
import java.util.Map;

import static com.jme3.material.RenderState.FaceCullMode.Off;
import static com.jme3.texture.Texture.MagFilter.Nearest;
import static com.jme3.texture.Texture.MinFilter.NearestNoMipMaps;
import static com.jme3.texture.Texture.WrapMode.EdgeClamp;

@Singleton
@RequiredArgsConstructor
public final class BoomerangAnimator implements Animator, GameRenderer {
    public static final String FRAMES_CONTEXT = "sprites/projectile/boomerang/{variant}/";
    private static final String OBJECT_TYPE = "Boomerang";

    private final Map<ColorVariant, BoomerangAnimatorAssets> assetsByVariant = new HashMap<>();

    public Geometry buildSprite(final Boomerang boomerang) {
        final Geometry geometry = fromTexture(
            boomerang.getAssetManager(),
            frameTexture(boomerang),
            boomerang.getSpriteDimensions()
        );
        geometry.getMaterial().getAdditionalRenderState().setFaceCullMode(Off);
        return geometry;
    }

    public void applyCurrentFrame(final Boomerang boomerang) {
        final Geometry spriteGeometry = boomerang.getSpriteGeometry();
        if (spriteGeometry == null) {
            return;
        }
        spriteGeometry.getMaterial().setTexture("ColorMap", frameTexture(boomerang));
    }

    public Texture frameTexture(final Boomerang boomerang) {
        return assetsFor(boomerang).frames()[boomerang.patternIndex()];
    }

    @Override
    public void reset() {
        assetsByVariant.clear();
    }

    private BoomerangAnimatorAssets assetsFor(final Boomerang boomerang) {
        return assetsByVariant.computeIfAbsent(boomerang.getColorVariant(), variant -> {
            final AssetManager assetManager = boomerang.getAssetManager();
            final String context = variant.pathOf(FRAMES_CONTEXT);
            try {
                return AnimatorAssetsLoader.load(
                    BoomerangAnimatorAssets.class,
                    context,
                    filename -> loadSprite(assetManager, context + filename)
                );
            } catch (final AssetNotFoundException | UncheckedIOException missing) {
                throw new MissingColorVariantSpritesException(OBJECT_TYPE, variant, missing);
            }
        });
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
