package house.x1337.app.smb3.ui.editor.map.menu;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.enumeration.WorldMapLayerType;
import house.x1337.app.smb3.ui.editor.map.palette.WorldMapNpcPalettePanel;
import house.x1337.app.smb3.ui.editor.map.palette.WorldMapTilePalettePanel;
import house.x1337.app.smb3.ui.editor.map.tab.WorldMapEditorTab;
import house.x1337.app.smb3.ui.editor.map.tab.WorldMapTabs;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;

import javax.swing.ButtonGroup;
import javax.swing.JMenu;
import javax.swing.JRadioButtonMenuItem;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.Map;

import static java.util.Comparator.comparingInt;

/** The active tab's active layer, one radio item per layer, bottom to top. */
@Singleton
@RequiredArgsConstructor
public class WorldMapActiveLayerMenu extends JMenu {
    private final WorldMapTabs worldMapTabs;
    private final WorldMapTilePalettePanel tilePalettePanel;
    private final WorldMapNpcPalettePanel npcPalettePanel;
    private final ButtonGroup buttonGroup = new ButtonGroup();
    private final Map<WorldMapLayerType, JRadioButtonMenuItem> items = new EnumMap<>(WorldMapLayerType.class);

    @PostConstruct
    void init() {
        setText("Active Layer");
        Arrays.stream(WorldMapLayerType.values())
            .sorted(comparingInt(WorldMapLayerType::getOrder))
            .forEach(type -> {
                final JRadioButtonMenuItem item = new JRadioButtonMenuItem(type.getLabel());
                item.addActionListener(e -> activate(type));
                buttonGroup.add(item);
                items.put(type, item);
                add(item);
            });
        worldMapTabs.enableOnlyWhileActive(this);
        worldMapTabs.addActiveTabListener(e -> syncFromActiveTab());
        syncFromActiveTab();
    }

    /**
     * Makes {@code type} the active tab's active layer and re-greys the map palettes for it.
     *
     * @return {@code false} when no world map tab is active
     */
    public boolean activate(final WorldMapLayerType type) {
        final WorldMapEditorTab tab = worldMapTabs.getActiveTab();
        if (tab != null) {
            tab.setActiveLayerType(type);
        }
        syncFromActiveTab();
        tilePalettePanel.syncEnabledState();
        npcPalettePanel.syncEnabledState();
        return tab != null;
    }

    public JRadioButtonMenuItem getItem(final WorldMapLayerType type) {
        return items.get(type);
    }

    private void syncFromActiveTab() {
        final WorldMapEditorTab tab = worldMapTabs.getActiveTab();
        if (tab == null) {
            buttonGroup.clearSelection();
            return;
        }
        items.get(tab.getActiveLayerType()).setSelected(true);
    }
}
