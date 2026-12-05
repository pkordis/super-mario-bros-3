package house.x1337.app.smb3.ui.editor.map.tab;

import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.enemy.EnemyPlacement;
import house.x1337.app.smb3.model.game.enemy.EnemyStamp;
import house.x1337.app.smb3.service.EnemyStampService;
import house.x1337.app.smb3.ui.editor.component.EnemyPlacementCapabilities;
import house.x1337.app.smb3.ui.editor.component.EnemyPlacementGrid;
import house.x1337.app.smb3.ui.editor.level.service.PaletteSelectionService;

import java.util.List;

import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.ACTIVE_MAP_OBJECTS;

/** The NPCs of a world map, placed on the cell on the Active Map Objects layer, and only while it shows. */
public interface WorldMapNpcCapabilities extends WorldMapLayerCapabilities, EnemyPlacementCapabilities {
    PaletteSelectionService getPaletteSelectionService();

    /** Places the armed NPC on {@code cell}. {@code false} when no NPC is armed. */
    default boolean placeArmedEnemyAt(final Coordinates cell) {
        final EnemyStamp armed = getPaletteSelectionService().getSelectedEnemy();
        if (armed == null) {
            return false;
        }
        if (!isOutsideTheMap(cell)) {
            stampEnemy(armed, cell);
        }
        return true;
    }

    default boolean canPlaceSelectedEnemy() {
        final EnemyStamp armed = getPaletteSelectionService().getSelectedEnemy();
        return armed != null && armed.isWellFormed() && isNpcLayerActive();
    }

    @Override
    default EnemyStampService getEnemyStampService() {
        return getBean(EnemyStampService.class);
    }

    @Override
    default EnemyPlacementGrid getEnemyPlacementGrid() {
        return getGrid();
    }

    @Override
    default boolean isNpcLayerActive() {
        return getActiveLayerType() == ACTIVE_MAP_OBJECTS && getActiveLayer().isVisible();
    }

    @Override
    default List<EnemyPlacement> findEnemyPlacements() {
        return getLayer(ACTIVE_MAP_OBJECTS).getEnemyPlacements();
    }

    @Override
    default boolean isOffTheGrid(final EnemyPlacement placement) {
        return isOutsideTheMap(placement.rendererCell());
    }

    @Override
    default String enemyPlacementNote(final Coordinates enemyPixel) {
        return "  |  click places it on the cell";
    }

    @Override
    default String selectedEnemyNote() {
        final EnemyPlacement selected = getSelectedEnemyPlacement();
        if (selected == null) {
            return "";
        }
        final Coordinates cell = selected.rendererCell();
        return "  |  selected NPC at col=" + cell.x() + " row=" + cell.y() + " (arrows: one cell)";
    }
}
