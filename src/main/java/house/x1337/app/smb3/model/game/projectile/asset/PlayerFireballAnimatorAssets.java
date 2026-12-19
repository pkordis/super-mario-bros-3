package house.x1337.app.smb3.model.game.projectile.asset;

import com.jme3.texture.Texture;
import house.x1337.app.smb3.model.game.asset.AnimatorAssets;

public record PlayerFireballAnimatorAssets(
    Texture[] frames,
    Texture[] poof
) implements AnimatorAssets {}
