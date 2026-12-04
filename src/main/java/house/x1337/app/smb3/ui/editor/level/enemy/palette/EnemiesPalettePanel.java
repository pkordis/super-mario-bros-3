package house.x1337.app.smb3.ui.editor.level.enemy.palette;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.enumeration.GameContext;
import house.x1337.app.smb3.game.level.scene.LevelScene.LevelSceneLayer;
import house.x1337.app.smb3.model.game.enemy.EnemyStamp;
import house.x1337.app.smb3.service.EnemyStampService;
import house.x1337.app.smb3.ui.editor.level.enemy.edit.EnemyContextMenu;
import house.x1337.app.smb3.ui.editor.level.service.PaletteSelectionService;
import house.x1337.app.smb3.ui.editor.level.tab.LevelSceneEditorTab;
import house.x1337.app.smb3.ui.editor.level.tab.LevelSceneTabs;

import javax.swing.event.ChangeListener;

import static house.x1337.app.smb3.enumeration.GameContext.LEVEL_SCENE;
import static house.x1337.app.smb3.ui.editor.level.enemy.palette.EnemyButton.OWNING_LAYER;

/**
 * The level scene Enemies palette. Its stamps belong on the {@code NON_PLAYABLE_CHARACTERS} layer. Every scene the
 * editor builds has one, but should a tab lack it there is nothing to switch to, so there the entries are disabled
 * outright, with a hint saying why.
 */
@Singleton
public class EnemiesPalettePanel extends EnemyStampPalettePanel {
    private final LevelSceneTabs levelSceneTabs;

    public EnemiesPalettePanel(
        final EnemyStampService enemyStampService,
        final PaletteSelectionService paletteSelectionService,
        final LevelSceneTabs levelSceneTabs,
        final EnemyContextMenu enemyContextMenu
    ) {
        super(enemyStampService, paletteSelectionService, enemyContextMenu);
        this.levelSceneTabs = levelSceneTabs;
    }

    @Override
    public GameContext getContext() {
        return LEVEL_SCENE;
    }

    @Override
    protected EnemyButton createButton(final EnemyStamp enemy) {
        return EnemyButton.fromEnemy(enemy);
    }

    @Override
    protected void addActiveTabListener(final ChangeListener listener) {
        // The active layer can change with the tab, and a new tab starts on Air.
        levelSceneTabs.addActiveTabListener(listener);
    }

    @Override
    protected boolean hasOwningLayer() {
        final LevelSceneEditorTab tab = levelSceneTabs.getActiveTab();
        if (tab == null || tab.getLayers() == null) {
            return false;
        }
        return tab.getLayers().stream().anyMatch(layer -> layer.getType() == OWNING_LAYER);
    }

    @Override
    protected boolean isOwningLayerActive() {
        final LevelSceneEditorTab tab = levelSceneTabs.getActiveTab();
        if (tab == null) {
            return false;
        }
        final LevelSceneLayer activeLayer = tab.getActiveLayer();
        return activeLayer != null && activeLayer.getType() == OWNING_LAYER;
    }

    @Override
    protected String resolveHint(final boolean layerExists, final boolean placeable) {
        if (levelSceneTabs.getActiveTab() == null) {
            return "<html>Open a level scene to place enemies.</html>";
        }
        if (!layerExists) {
            return "<html>This scene has no<br><b>"
                + OWNING_LAYER.getLabel()
                + "</b> layer,<br>so enemies cannot be placed in it.</html>";
        }
        if (!placeable) {
            return "<html>Enemies are placed on the<br><b>"
                + OWNING_LAYER.getLabel()
                + "</b> layer.<br>Clicking one switches to it.</html>";
        }
        if (isEmpty()) {
            return "<html>No enemies yet. Build one from<br>"
                + "Level &gt; Objects &gt; Enemies &gt; Create from Image...</html>";
        }
        return " ";
    }
}
