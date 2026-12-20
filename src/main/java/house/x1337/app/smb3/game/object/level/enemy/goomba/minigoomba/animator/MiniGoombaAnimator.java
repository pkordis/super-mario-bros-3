package house.x1337.app.smb3.game.object.level.enemy.goomba.minigoomba.animator;

import com.jme3.scene.Geometry;
import com.jme3.texture.Texture;
import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.game.object.Animator;
import house.x1337.app.smb3.game.object.level.enemy.goomba.minigoomba.MiniGoomba;
import house.x1337.app.smb3.game.sprite.SpriteSetAware;
import house.x1337.app.smb3.util.GameRenderer;

import static com.jme3.material.RenderState.FaceCullMode.Off;
import static com.jme3.texture.Texture.MagFilter.Nearest;
import static com.jme3.texture.Texture.MinFilter.NearestNoMipMaps;
import static com.jme3.texture.Texture.WrapMode.EdgeClamp;
import static house.x1337.app.smb3.game.object.level.enemy.goomba.minigoomba.MiniGoomba.FLIP_PERIOD_MASK;

/**
 * The mini-goomba's one sprite, which is drawn mirrored for 8 ticks out of every 16.
 */
@Singleton
public final class MiniGoombaAnimator implements Animator, GameRenderer, SpriteSetAware {
    public static final String SPRITE_PATH = "sprites/enemy/minigoomba/minigoomba.png";

    private Texture texture;

    public Geometry buildSprite(final MiniGoomba miniGoomba) {
        if (texture == null) {
            texture = miniGoomba.getAssetManager().loadTexture(resolveSpritePath(SPRITE_PATH));
            texture.setMagFilter(Nearest);
            texture.setMinFilter(NearestNoMipMaps);
            texture.setWrap(EdgeClamp);
        }
        final Geometry geometry = fromTexture(miniGoomba.getAssetManager(), texture, miniGoomba.getSpriteDimensions());
        geometry.getMaterial().getAdditionalRenderState().setFaceCullMode(Off);
        return geometry;
    }

    public boolean isFlippedHorizontally(final int ticks) {
        return (ticks & FLIP_PERIOD_MASK) != 0;
    }

    @Override
    public void reset() {
        texture = null;
    }
}
