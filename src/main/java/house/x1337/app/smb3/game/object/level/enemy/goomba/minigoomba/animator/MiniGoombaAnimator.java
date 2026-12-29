package house.x1337.app.smb3.game.object.level.enemy.goomba.minigoomba.animator;

import com.jme3.asset.AssetNotFoundException;
import com.jme3.scene.Geometry;
import com.jme3.texture.Texture;
import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.game.object.Animator;
import house.x1337.app.smb3.game.object.level.enemy.goomba.minigoomba.MiniGoomba;
import house.x1337.app.smb3.game.sprite.MissingColorVariantSpritesException;
import house.x1337.app.smb3.model.game.ColorVariant;
import house.x1337.app.smb3.util.GameRenderer;

import java.util.HashMap;
import java.util.Map;

import static com.jme3.material.RenderState.FaceCullMode.Off;
import static com.jme3.texture.Texture.MagFilter.Nearest;
import static com.jme3.texture.Texture.MinFilter.NearestNoMipMaps;
import static com.jme3.texture.Texture.WrapMode.EdgeClamp;
import static house.x1337.app.smb3.game.object.level.enemy.goomba.minigoomba.MiniGoomba.FLIP_PERIOD_MASK;

/**
 * The mini-goomba's one sprite, in each color variant, which is drawn mirrored for 8 ticks out of every 16.
 */
@Singleton
public final class MiniGoombaAnimator implements Animator, GameRenderer {
    public static final String SPRITE_PATH = "sprites/enemy/minigoomba/{variant}/minigoomba.png";
    private static final String OBJECT_TYPE = "Mini-Goomba";

    private final Map<ColorVariant, Texture> textures = new HashMap<>();

    public Geometry buildSprite(final MiniGoomba miniGoomba) {
        final Texture texture = textures.computeIfAbsent(miniGoomba.getColorVariant(), variant -> {
            final Texture loaded;
            try {
                loaded = miniGoomba.getAssetManager().loadTexture(variant.pathOf(SPRITE_PATH));
            } catch (final AssetNotFoundException missing) {
                throw new MissingColorVariantSpritesException(OBJECT_TYPE, variant, missing);
            }
            loaded.setMagFilter(Nearest);
            loaded.setMinFilter(NearestNoMipMaps);
            loaded.setWrap(EdgeClamp);
            return loaded;
        });
        final Geometry geometry = fromTexture(miniGoomba.getAssetManager(), texture, miniGoomba.getSpriteDimensions());
        geometry.getMaterial().getAdditionalRenderState().setFaceCullMode(Off);
        return geometry;
    }

    public boolean isFlippedHorizontally(final int ticks) {
        return (ticks & FLIP_PERIOD_MASK) != 0;
    }

    @Override
    public void reset() {
        textures.clear();
    }
}
