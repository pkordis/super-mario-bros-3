package house.x1337.app.smb3.game.object.level.enemy.animator;

import com.jme3.asset.AssetManager;
import com.jme3.asset.AssetNotFoundException;
import com.jme3.scene.Geometry;
import com.jme3.texture.Texture;
import house.x1337.app.smb3.game.object.Animator;
import house.x1337.app.smb3.game.object.level.enemy.base.EnemyLevelObject;
import house.x1337.app.smb3.game.sprite.MissingColorVariantSpritesException;
import house.x1337.app.smb3.model.game.Dimensions;
import house.x1337.app.smb3.model.game.asset.loader.AnimatorAssetsLoader;
import house.x1337.app.smb3.model.game.enemy.EnemyAnimatorAssets;
import house.x1337.app.smb3.util.GameRenderer;

import java.io.UncheckedIOException;
import java.util.Map;

import static com.jme3.material.RenderState.FaceCullMode.Off;
import static com.jme3.texture.Texture.MagFilter.Nearest;
import static com.jme3.texture.Texture.MinFilter.NearestNoMipMaps;
import static com.jme3.texture.Texture.WrapMode.EdgeClamp;
import static house.x1337.app.smb3.model.game.Dimensions.halfTileWidth;

public interface EnemyAnimator<A extends EnemyAnimatorAssets, E extends EnemyLevelObject>
    extends
        Animator,
        GameRenderer {
    String SPRITES_CONTEXT = "sprites/enemy/%s/%s/{variant}/";
    Dimensions WING_DIMENSIONS = halfTileWidth("EnemyWing");

    String getFramesPath();
    Class<A> getAssetsType();
    Map<EnemyLook, A> getAssetsByLook();
    Texture frameTexture(E enemy);

    default Geometry buildSprite(final E enemy) {
        final Geometry geometry = fromTexture(
            enemy.getAssetManager(),
            frameTexture(enemy),
            enemy.getSpriteDimensions()
        );
        // Enemies are mirrored by negative X scale when a mode needs it, which reverses the winding.
        geometry.getMaterial().getAdditionalRenderState().setFaceCullMode(Off);
        return geometry;
    }

    default Geometry buildWingQuad(final E enemy, final Texture texture) {
        final Geometry geometry = fromTexture(enemy.getAssetManager(), texture, WING_DIMENSIONS);
        geometry.getMaterial().getAdditionalRenderState().setFaceCullMode(Off);
        return geometry;
    }

    default void applyWingTexture(final Geometry wingGeometry, final Texture texture) {
        if (wingGeometry == null) {
            return;
        }
        wingGeometry.getMaterial().setTexture("ColorMap", texture);
    }

    default void applyCurrentFrame(final E enemy) {
        final Geometry spriteGeometry = enemy.getSpriteGeometry();
        if (spriteGeometry == null) {
            return;
        }
        spriteGeometry.getMaterial().setTexture("ColorMap", frameTexture(enemy));
    }

    /**
     * @return the sprites of the enemy's mode in its color variant, loaded on first use
     * @throws MissingColorVariantSpritesException when the variant lacks one of them
     */
    default A assetsFor(final E enemy) {
        return getAssetsByLook().computeIfAbsent(
            new EnemyLook(enemy.getMode(), enemy.getColorVariant()),
            look -> {
                try {
                    return loadAssets(look, enemy.getAssetManager());
                } catch (final AssetNotFoundException | UncheckedIOException missing) {
                    throw new MissingColorVariantSpritesException(objectTypeOf(enemy), look.colorVariant(), missing);
                }
            }
        );
    }

    private String objectTypeOf(final E enemy) {
        final String type = enemy.getType() == null ? enemy.getClass().getSimpleName() : enemy.getType().getLabel();
        return enemy.getMode() == null ? type : type + " (" + enemy.getMode().getFramesFolder() + ")";
    }

    @Override
    default void reset() {
        getAssetsByLook().clear();
    }

    private A loadAssets(final EnemyLook look, final AssetManager assetManager) {
        final String framesParentContext = look.colorVariant().pathOf(
            SPRITES_CONTEXT.formatted(getFramesPath(), look.mode().getFramesFolder())
        );
        return AnimatorAssetsLoader.load(
            getAssetsType(),
            framesParentContext,
            filename -> loadSprite(assetManager, framesParentContext + filename)
        );
    }

    private Texture loadSprite(final AssetManager assetManager, final String path) {
        final Texture texture = assetManager.loadTexture(path);
        texture.setMagFilter(Nearest);
        texture.setMinFilter(NearestNoMipMaps);
        texture.setWrap(EdgeClamp);
        return texture;
    }
}
