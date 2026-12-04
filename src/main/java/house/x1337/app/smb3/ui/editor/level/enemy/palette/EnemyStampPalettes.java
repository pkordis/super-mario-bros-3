package house.x1337.app.smb3.ui.editor.level.enemy.palette;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.model.game.enemy.EnemyStamp;
import lombok.RequiredArgsConstructor;

import java.util.List;

/**
 * Every enemy stamp palette, the level scene Enemies one and the world map NPC one. A stamp shown through here lands in
 * the palette of its type's context only.
 */
@Singleton
@RequiredArgsConstructor
public class EnemyStampPalettes {
    private final List<EnemyStampPalettePanel> palettes;

    public void addEnemy(final EnemyStamp enemy) {
        palettes.forEach(palette -> palette.addEnemy(enemy));
    }
}
