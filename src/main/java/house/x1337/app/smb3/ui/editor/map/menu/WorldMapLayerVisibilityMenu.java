package house.x1337.app.smb3.ui.editor.map.menu;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.enumeration.WorldMapLayerType;
import house.x1337.app.smb3.ui.editor.map.tab.WorldMapEditorTab;
import house.x1337.app.smb3.ui.editor.map.tab.WorldMapTabs;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;

import javax.swing.JCheckBoxMenuItem;
import javax.swing.JMenu;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.Map;

import static java.util.Comparator.comparingInt;

/** Shows or hides each layer of the active tab, one check box per layer, bottom to top. */
@Singleton
@RequiredArgsConstructor
public class WorldMapLayerVisibilityMenu extends JMenu {
    private final WorldMapTabs worldMapTabs;
    private final Map<WorldMapLayerType, JCheckBoxMenuItem> items = new EnumMap<>(WorldMapLayerType.class);

    @PostConstruct
    void init() {
        setText("Layer Visibility");
        Arrays.stream(WorldMapLayerType.values())
            .sorted(comparingInt(WorldMapLayerType::getOrder))
            .forEach(type -> {
                final JCheckBoxMenuItem item = new JCheckBoxMenuItem(type.getLabel(), true);
                item.addActionListener(e -> showLayer(type, item.isSelected()));
                items.put(type, item);
                add(item);
            });
        worldMapTabs.enableOnlyWhileActive(this);
        worldMapTabs.addActiveTabListener(e -> syncFromActiveTab());
        syncFromActiveTab();
    }

    public JCheckBoxMenuItem getItem(final WorldMapLayerType type) {
        return items.get(type);
    }

    private void showLayer(final WorldMapLayerType type, final boolean visible) {
        final WorldMapEditorTab tab = worldMapTabs.getActiveTab();
        if (tab != null) {
            tab.setLayerVisible(type, visible);
        }
    }

    private void syncFromActiveTab() {
        final WorldMapEditorTab tab = worldMapTabs.getActiveTab();
        items.forEach((type, item) -> item.setSelected(tab == null || tab.getLayer(type).isVisible()));
    }
}
