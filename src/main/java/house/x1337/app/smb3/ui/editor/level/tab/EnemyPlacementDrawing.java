package house.x1337.app.smb3.ui.editor.level.tab;

import house.x1337.app.smb3.model.game.enemy.EnemyPlacement;
import house.x1337.app.smb3.ui.editor.component.EnemyPlacementCapabilities;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.util.List;

/** Placed enemies drawn over an editor grid, a level scene's or a world map's, and the selected one's border. */
public interface EnemyPlacementDrawing extends GridBoxDrawing {
    Color SELECTED_ENEMY = new Color(0, 200, 255);

    /** Draws each placed enemy, as one image, at its pixel position: enemies are not bound to the tile grid. */
    default void drawEnemies(
        final Graphics2D graphics,
        final List<EnemyPlacement> placements,
        final EnemyPlacementCapabilities placing,
        final EnemyImages enemyImages
    ) {
        final Rectangle clip = graphics.getClipBounds();
        for (final EnemyPlacement placement : placements) {
            placing.findStampOf(placement).ifPresent(stamp -> {
                final Rectangle box = pixelBox(stamp.boundsOf(placement));
                if (clip == null || clip.intersects(box)) {
                    graphics.drawImage(enemyImages.of(stamp), box.x, box.y, box.width, box.height, null);
                }
            });
        }
    }

    default void drawSelectedEnemy(final Graphics2D graphics, final EnemyPlacementCapabilities placing) {
        final EnemyPlacement selected = placing.getSelectedEnemyPlacement();
        if (selected != null) {
            placing.boundsOf(selected).ifPresent(bounds -> drawBorder(graphics, SELECTED_ENEMY, pixelBox(bounds)));
        }
    }
}
