package house.x1337.app.smb3.ui.editor.map.palette;

import house.x1337.app.smb3.enumeration.LevelSceneLayerType;
import house.x1337.app.smb3.enumeration.WorldMapLayerType;
import house.x1337.app.smb3.model.game.enemy.EnemyStamp;
import house.x1337.app.smb3.ui.editor.level.enemy.palette.EnemyButton;
import house.x1337.app.smb3.ui.editor.map.menu.WorldMapActiveLayerMenu;

import java.awt.Insets;

import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static house.x1337.app.smb3.enumeration.TileType.ENEMY_PART;

/** A world map NPC palette entry, gated by the world map layer NPCs are placed on. */
public class WorldMapEnemyButton extends EnemyButton {
    public static final WorldMapLayerType OWNING_WORLD_MAP_LAYER = ENEMY_PART.getWorldMapLayerOwningType();

    public WorldMapEnemyButton(final EnemyStamp enemy) {
        super(enemy);
        setMargin(new Insets(2, 2, 2, 2));
    }

    @Override
    public LevelSceneLayerType getOwningLayer() {
        return null;
    }

    @Override
    protected boolean activateOwningLayer() {
        return getBean(WorldMapActiveLayerMenu.class).activate(OWNING_WORLD_MAP_LAYER);
    }

    @Override
    protected String owningLayerLabel() {
        return OWNING_WORLD_MAP_LAYER.getLabel();
    }

    @Override
    protected String describe(final EnemyStamp enemy) {
        return enemy.getEnemyType().getLabel();
    }
}
