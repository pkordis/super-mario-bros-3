package house.x1337.app.smb3.ui.editor.level.tab;

import house.x1337.app.smb3.enumeration.enemy.RotoDiscDirection;
import house.x1337.app.smb3.model.game.enemy.EnemyPlacement;
import house.x1337.app.smb3.model.service.LevelObjectData;
import house.x1337.app.smb3.ui.editor.component.EnemyPlacementCapabilities;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.util.List;

import static house.x1337.app.smb3.enumeration.enemy.EnemyType.ROTO_DISC;
import static house.x1337.app.smb3.enumeration.enemy.RotoDiscDirection.CLOCK_WISE;
import static house.x1337.app.smb3.enumeration.enemy.RotoDiscDirection.DIRECTION_ATTRIBUTE;

/**
 * Placed enemies drawn over an editor grid, a level scene's or a world map's, and the selected one's border. A
 * Roto-Disc is drawn where it starts, with its pivot marked.
 */
public interface EnemyPlacementDrawing extends GridBoxDrawing, RotoDiscPlacementDrawing {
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
                if (stamp.getEnemyType() == ROTO_DISC) {
                    final RotoDiscDirection direction = new LevelObjectData(stamp.getData())
                        .getEnum(RotoDiscDirection.class, DIRECTION_ATTRIBUTE)
                        .orElse(CLOCK_WISE);
                    drawRotoDisc(graphics, enemyImages.of(stamp), box, direction);
                } else if (clip == null || clip.intersects(box)) {
                    drawImageIn(graphics, enemyImages.of(stamp), box, placing.isDrawnUpsideDown(stamp, placement));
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
