package house.x1337.app.smb3.model.game.enemy.asset;

import com.jme3.texture.Texture;
import house.x1337.app.smb3.model.game.enemy.EnemyAnimatorAssets;

public record BoomBoomAnimatorAssets(
    Texture[] frames,
    Texture[] flash,
    Texture ball,
    Texture[] stars
) implements EnemyAnimatorAssets {}