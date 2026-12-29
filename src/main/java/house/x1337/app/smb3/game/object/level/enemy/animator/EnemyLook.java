package house.x1337.app.smb3.game.object.level.enemy.animator;

import house.x1337.app.smb3.enumeration.enemy.EnemyMode;
import house.x1337.app.smb3.model.game.ColorVariant;

/** What an enemy's sprites are loaded for: its mode and its color variant. */
public record EnemyLook(
    EnemyMode mode,
    ColorVariant colorVariant
) {}
