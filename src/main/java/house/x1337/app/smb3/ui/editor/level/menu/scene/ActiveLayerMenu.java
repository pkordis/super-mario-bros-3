package house.x1337.app.smb3.ui.editor.level.menu.scene;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.enumeration.LevelSceneLayerType;
import house.x1337.app.smb3.game.level.scene.LevelScene.LevelSceneLayer;
import house.x1337.app.smb3.ui.editor.level.enemy.palette.EnemiesPalettePanel;
import house.x1337.app.smb3.ui.editor.level.levelobject.palette.ObjectsPalettePanel;
import house.x1337.app.smb3.ui.editor.level.tab.LevelSceneEditorTab;
import house.x1337.app.smb3.ui.editor.level.tab.LevelSceneTabs;
import house.x1337.app.smb3.ui.editor.level.tile.palette.TilePalettePanel;
import house.x1337.app.smb3.ui.editor.level.virtualobject.palette.VirtualObjectsPalettePanel;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;

import javax.swing.ButtonGroup;
import javax.swing.JMenu;
import javax.swing.JRadioButtonMenuItem;
import javax.swing.event.MenuEvent;
import javax.swing.event.MenuListener;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static java.util.Comparator.comparingInt;

@Singleton
@RequiredArgsConstructor
public class ActiveLayerMenu extends JMenu {
    private final LevelSceneTabs levelSceneTabs;
    private final EnemiesPalettePanel enemiesPalettePanel;
    private final ButtonGroup buttonGroup = new ButtonGroup();
    private final Map<LevelSceneLayerType, JRadioButtonMenuItem> radioButtons =
        new EnumMap<>(LevelSceneLayerType.class);

    @PostConstruct
    void init() {
        setText("Active Layer");

        final List<LevelSceneLayerType> sorted = Arrays.stream(LevelSceneLayerType.values())
            .sorted(comparingInt(LevelSceneLayerType::getOrder))
            .toList();

        for (final LevelSceneLayerType type : sorted) {
            final JRadioButtonMenuItem item = new JRadioButtonMenuItem(type.getLabel());
            item.addActionListener(e -> activate(type));
            buttonGroup.add(item);
            radioButtons.put(type, item);
            add(item);
        }

        levelSceneTabs.enableOnlyWhileActive(this);
        levelSceneTabs.addActiveTabListener(e -> syncFromActiveTab());
        addMenuListener(new MenuListener() {
            @Override
            public void menuSelected(final MenuEvent e) {
                syncFromActiveTab();
            }

            @Override
            public void menuDeselected(final MenuEvent e) {
                // no-op
            }

            @Override
            public void menuCanceled(final MenuEvent e) {
                // no-op
            }
        });
    }

    /**
     * Makes {@code type} the active layer, wherever the request came from — this menu, or either palette
     * when an entry belonging to another layer is picked (see {@code LayerGatedToggleButton}).
     *
     * <p>The single entry point for activation, so the things that must move together always do: the tab's
     * active layer, this menu's selected radio item, and every palette's gating. The tile and virtual object
     * palettes are resolved lazily because they call back in here, and constructor-injecting both ways would
     * be a cycle.
     *
     * @param type the layer to activate; ignored when the active scene has no such layer
     * @return {@code true} when the layer exists and is now the active one; {@code false} when there is no
     *     tab, the tab has no layers, or none of them is of {@code type} — so a palette knows not to arm an
     *     entry that would otherwise be painted onto whichever layer happens to be active
     */
    public boolean activate(final LevelSceneLayerType type) {
        final LevelSceneEditorTab tab = levelSceneTabs.getActiveTab();
        if (tab == null) {
            return false;
        }
        final List<LevelSceneLayer> layers = tab.getLayers();
        if (layers == null) {
            return false;
        }
        boolean activated = false;
        for (final LevelSceneLayer layer : layers) {
            if (layer.getType() == type) {
                tab.setActiveLayer(layer);
                activated = true;
                break;
            }
        }
        syncFromActiveTab();
        enemiesPalettePanel.syncEnabledState();
        getBean(ObjectsPalettePanel.class).syncEnabledState();
        getBean(TilePalettePanel.class).syncEnabledState();
        getBean(VirtualObjectsPalettePanel.class).syncEnabledState();
        return activated;
    }

    private void syncFromActiveTab() {
        final LevelSceneEditorTab tab = levelSceneTabs.getActiveTab();
        final List<LevelSceneLayer> layers = (tab != null) ? tab.getLayers() : null;
        final LevelSceneLayer activeLayer = (tab != null) ? tab.getActiveLayer() : null;

        for (final Map.Entry<LevelSceneLayerType, JRadioButtonMenuItem> entry : radioButtons.entrySet()) {
            final LevelSceneLayerType type = entry.getKey();
            final JRadioButtonMenuItem item = entry.getValue();
            if (layers != null) {
                boolean found = false;
                for (final LevelSceneLayer layer : layers) {
                    if (layer.getType() == type) {
                        found = true;
                        break;
                    }
                }
                item.setEnabled(found);
                item.setSelected(activeLayer != null && activeLayer.getType() == type);
            } else {
                item.setEnabled(false);
                item.setSelected(false);
            }
        }
    }
}
