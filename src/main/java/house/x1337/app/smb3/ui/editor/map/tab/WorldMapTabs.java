package house.x1337.app.smb3.ui.editor.map.tab;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.enumeration.MusicTrack;
import house.x1337.app.smb3.game.map.WorldMap;
import house.x1337.app.smb3.model.service.TileImportResult;
import house.x1337.app.smb3.service.LevelSceneService;
import house.x1337.app.smb3.service.LevelService;
import house.x1337.app.smb3.service.WorldMapService;
import house.x1337.app.smb3.ui.editor.EditorStartup;
import house.x1337.app.smb3.ui.editor.LastEdited;
import house.x1337.app.smb3.ui.editor.tab.EditorTabSystem;
import lombok.RequiredArgsConstructor;
import org.springframework.core.annotation.Order;

import javax.swing.JComponent;
import javax.swing.event.ChangeListener;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;

/**
 * The world map tabs among the editor's tabs. A tab is tracked by its map id once it holds a stored map, so opening
 * that map again focuses the tab instead of opening a second one. New maps stay untracked until they are saved.
 */
@Order(2)
@Singleton
@RequiredArgsConstructor
public class WorldMapTabs implements EditorStartup {
    private final EditorTabSystem editorTabSystem;
    private final WorldMapService worldMapService;
    private final LevelService levelService;
    private final LevelSceneService levelSceneService;
    private final Map<String, WorldMapEditorTab> trackedTabs = new HashMap<>();

    @Override
    public Optional<LastEdited> findLastEdited() {
        return worldMapService
            .findLastEdited()
            .map(worldMap -> new LastEdited(worldMap.getUpdatedAt(), () -> open(worldMap)));
    }

    /**
     * @return the active tab when it holds a world map, otherwise {@code null}
     */
    public WorldMapEditorTab getActiveTab() {
        return editorTabSystem.getActiveTab(WorldMapEditorTab.class).orElse(null);
    }

    public boolean hasActiveTab() {
        return getActiveTab() != null;
    }

    public List<WorldMapEditorTab> getWorldMapTabs() {
        return editorTabSystem.getTabs(WorldMapEditorTab.class);
    }

    public void addActiveTabListener(final ChangeListener listener) {
        editorTabSystem.addChangeListener(listener);
    }

    public void enableOnlyWhileActive(final JComponent component) {
        component.setEnabled(hasActiveTab());
        addActiveTabListener(event -> component.setEnabled(hasActiveTab()));
    }

    /**
     * Focuses the tab already holding {@code worldMap}, or opens one for it.
     *
     * @return the tab holding the map
     */
    public WorldMapEditorTab open(final WorldMap worldMap) {
        final WorldMapEditorTab tracked = trackedTabs.get(worldMap.getId());
        if (tracked != null) {
            if (editorTabSystem.select(tracked)) {
                return tracked;
            }
            forget(tracked);
        }
        final WorldMapEditorTab tab = getBean(WorldMapEditorTab.class);
        tab.load(worldMap);
        tab.setLevels(levelService.findByWorldMapId(worldMap.getId()));
        tab.setLevelSceneTitles(levelSceneService.findTitlesById());
        editorTabSystem.addTab(tab);
        track(tab);
        return tab;
    }

    /** Opens a tab holding a blank map of the given size. It is tracked once it is saved. */
    public void openNew(
        final int columns,
        final int rows
    ) {
        final WorldMapEditorTab tab = getBean(WorldMapEditorTab.class);
        tab.newMap(columns, rows);
        editorTabSystem.addTab(tab);
    }

    /** Opens a tab holding the map built from a PNG import. Like a new map, it is tracked once it is saved. */
    public void openImport(final TileImportResult result) {
        final WorldMapEditorTab tab = getBean(WorldMapEditorTab.class);
        tab.loadImport(result);
        editorTabSystem.addTab(tab);
    }

    /**
     * Stores the tab's map with the given properties, and its Levels where they now stand, and from then on tracks the
     * tab under the map's id. Its title shows on the tab.
     */
    public void save(
        final WorldMapEditorTab tab,
        final int number,
        final String title,
        final String description,
        final MusicTrack backgroundMusic
    ) {
        tab.setMapNumber(number);
        tab.setMapTitle(title);
        tab.setMapDescription(description);
        tab.setBackgroundMusic(backgroundMusic);
        final WorldMap worldMap = tab.toWorldMap();
        worldMapService.save(worldMap);
        levelService.replaceAll(worldMap.getId(), tab.getLevels());
        tab.setMapId(worldMap.getId());
        track(tab);
    }

    public void track(final WorldMapEditorTab tab) {
        trackedTabs.values().removeIf(tracked -> tracked == tab);
        trackedTabs.put(tab.getMapId(), tab);
        tab.updateTabTitle();
    }

    public void forget(final WorldMapEditorTab tab) {
        trackedTabs.values().removeIf(tracked -> tracked == tab);
    }

    public Optional<WorldMapEditorTab> getTrackedTab(final String mapId) {
        return Optional.ofNullable(trackedTabs.get(mapId));
    }
}
