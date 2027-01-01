package house.x1337.app.smb3.ui.editor.map.level;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.game.map.Level;
import house.x1337.app.smb3.game.map.LevelSpot;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.service.InventoryItemService;
import house.x1337.app.smb3.service.LevelSceneService;
import house.x1337.app.smb3.service.LevelService;
import house.x1337.app.smb3.ui.editor.map.tab.WorldMapEditorTab;
import house.x1337.app.smb3.ui.editor.map.tab.WorldMapLevelCapabilities;
import lombok.RequiredArgsConstructor;

import java.util.List;
import java.util.Map;

import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static javax.swing.JOptionPane.OK_CANCEL_OPTION;
import static javax.swing.JOptionPane.OK_OPTION;
import static javax.swing.JOptionPane.WARNING_MESSAGE;
import static javax.swing.JOptionPane.getFrameForComponent;
import static javax.swing.JOptionPane.showConfirmDialog;
import static javax.swing.JOptionPane.showMessageDialog;

/** Stores and deletes a world map's Levels for the editor, asking first wherever a deletion is a side effect. */
@Singleton
@RequiredArgsConstructor
public class WorldMapLevelEditing {
    private final LevelService levelService;
    private final LevelSceneService levelSceneService;

    /** Opens the Level window for {@code spot}; a map that is not stored yet is refused, since a Level needs its id. */
    public void openWindow(final WorldMapEditorTab tab, final LevelSpot spot) {
        if (tab.getMapId() == null) {
            showMessageDialog(tab, "Save the map before adding Levels to it.", "Map Not Saved", WARNING_MESSAGE);
            return;
        }
        refreshSceneTitles(tab);
        final LevelWindow levelWindow = getBean(
            LevelWindow.class,
            getFrameForComponent(tab),
            tab,
            spot,
            this,
            getBean(InventoryItemService.class),
            getBean(LevelSceneService.class)
        );
        levelWindow.setVisible(true);
    }

    /** Opens the window choosing the fortress whose clear opens the lock on {@code lockCell}. */
    public void openLockWindow(final WorldMapEditorTab tab, final Coordinates lockCell) {
        refreshSceneTitles(tab);
        getBean(LockWindow.class, getFrameForComponent(tab), tab, lockCell, levelService).setVisible(true);
    }

    /**
     * Opens the window of the Hammer Bro variant on {@code cell}. One {@code justPlaced} goes again when the window is
     * cancelled, or at once on a map that is not stored yet.
     */
    public void openVariantWindow(
        final WorldMapEditorTab tab,
        final Coordinates cell,
        final boolean justPlaced
    ) {
        if (tab.getMapId() == null) {
            showMessageDialog(tab, "Save the map before adding Levels to it.", "Map Not Saved", WARNING_MESSAGE);
            if (justPlaced) {
                removeNpcAt(tab, cell);
            }
            return;
        }
        refreshSceneTitles(tab);
        final HammerBroVariantWindow window = getBean(
            HammerBroVariantWindow.class,
            getFrameForComponent(tab),
            tab,
            cell,
            this,
            levelSceneService
        );
        window.setVisible(true);
        if (justPlaced && !window.isSaved()) {
            removeNpcAt(tab, cell);
        }
    }

    public void refreshSceneTitles(final WorldMapEditorTab tab) {
        final Map<String, String> levelSceneTitles = tab.getLevelSceneTitles();
        levelSceneTitles.clear();
        levelSceneTitles.putAll(levelSceneService.findTitlesById());
    }

    public void save(final WorldMapEditorTab tab, final Level level) {
        levelService.save(level);
        tab.putLevel(level);
    }

    /**
     * Asks whether {@code levels} may be deleted from the database, and deletes them if so. The tab is left to the
     * caller.
     *
     * @return whether they were deleted
     */
    public boolean confirmAndDelete(final WorldMapLevelCapabilities map, final List<Level> levels) {
        final int answer = showConfirmDialog(
            map.getGrid(),
            deletionMessage(map, levels),
            levels.size() == 1 ? "Delete Level" : "Delete Levels",
            OK_CANCEL_OPTION,
            WARNING_MESSAGE
        );
        if (answer != OK_OPTION) {
            return false;
        }
        delete(levels);
        return true;
    }

    public void delete(final List<Level> levels) {
        levels.forEach(levelService::delete);
    }

    void removeNpcAt(final WorldMapEditorTab tab, final Coordinates cell) {
        tab.findEnemyPlacements().removeIf(placement -> placement.rendererCell().equals(cell));
        if (tab.getSelectedEnemyPlacement() != null && tab.getSelectedEnemyPlacement().rendererCell().equals(cell)) {
            tab.setSelectedEnemyPlacement(null);
        }
        tab.getGrid().repaint();
    }

    String deletionMessage(final WorldMapLevelCapabilities map, final List<Level> levels) {
        if (levels.size() == 1) {
            return "This will also delete " + map.describeLevel(levels.getFirst()) + " from the database.";
        }
        return "This will also delete the map's " + levels.size() + " Levels from the database.";
    }
}
