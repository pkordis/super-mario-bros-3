package house.x1337.app.smb3.ui.editor.map.palette;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.enumeration.GameContext;
import house.x1337.app.smb3.model.game.enemy.EnemyStamp;
import house.x1337.app.smb3.service.EnemyStampService;
import house.x1337.app.smb3.ui.editor.level.enemy.edit.EnemyContextMenu;
import house.x1337.app.smb3.ui.editor.level.enemy.palette.EnemyButton;
import house.x1337.app.smb3.ui.editor.level.enemy.palette.EnemyStampPalettePanel;
import house.x1337.app.smb3.ui.editor.level.service.PaletteSelectionService;
import house.x1337.app.smb3.ui.editor.map.tab.WorldMapEditorTab;
import house.x1337.app.smb3.ui.editor.map.tab.WorldMapTabs;

import javax.swing.event.ChangeListener;

import static house.x1337.app.smb3.enumeration.GameContext.WORLD_MAP;
import static house.x1337.app.smb3.ui.editor.map.palette.WorldMapEnemyButton.OWNING_WORLD_MAP_LAYER;

/** The world map NPC palette: the stamps of world map types, placed on the Active Map Objects layer. */
@Singleton
public class WorldMapNpcPalettePanel extends EnemyStampPalettePanel {
    private final WorldMapTabs worldMapTabs;

    public WorldMapNpcPalettePanel(
        final EnemyStampService enemyStampService,
        final PaletteSelectionService paletteSelectionService,
        final WorldMapTabs worldMapTabs,
        final EnemyContextMenu enemyContextMenu
    ) {
        super(enemyStampService, paletteSelectionService, enemyContextMenu);
        this.worldMapTabs = worldMapTabs;
    }

    @Override
    public GameContext getContext() {
        return WORLD_MAP;
    }

    @Override
    protected EnemyButton createButton(final EnemyStamp enemy) {
        final WorldMapEnemyButton button = new WorldMapEnemyButton(enemy);
        button.show(enemy);
        return button;
    }

    @Override
    protected void addActiveTabListener(final ChangeListener listener) {
        worldMapTabs.addActiveTabListener(listener);
    }

    @Override
    protected boolean hasOwningLayer() {
        return worldMapTabs.hasActiveTab();
    }

    @Override
    protected boolean isOwningLayerActive() {
        final WorldMapEditorTab tab = worldMapTabs.getActiveTab();
        return tab != null && tab.getActiveLayerType() == OWNING_WORLD_MAP_LAYER;
    }

    @Override
    protected String resolveHint(final boolean layerExists, final boolean placeable) {
        if (!layerExists) {
            return "<html>Open a world map to place NPCs.</html>";
        }
        if (!placeable) {
            return "<html>NPCs are placed on the<br><b>"
                + OWNING_WORLD_MAP_LAYER.getLabel()
                + "</b> layer.<br>Clicking one switches to it.</html>";
        }
        if (isEmpty()) {
            return "<html>No NPCs yet. Build one from<br>Map &gt; NPCs &gt; Create from Image...</html>";
        }
        return " ";
    }
}
