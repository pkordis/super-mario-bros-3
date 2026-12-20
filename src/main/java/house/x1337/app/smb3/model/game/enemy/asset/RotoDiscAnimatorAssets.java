package house.x1337.app.smb3.model.game.enemy.asset;

import com.jme3.texture.Texture;
import house.x1337.app.smb3.model.game.enemy.EnemyAnimatorAssets;

/** The disc's two frames in each of its colours: the player's suit, the fire suit, red, cyan and orange. */
public record RotoDiscAnimatorAssets(
    Texture[] suit,
    Texture[] fireSuit,
    Texture[] red,
    Texture[] cyan,
    Texture[] orange
) implements EnemyAnimatorAssets {}
