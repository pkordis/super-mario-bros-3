package house.x1337.app.smb3.ui.editor.level.tile.edit;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.service.TileReferenceReplacement;
import house.x1337.app.smb3.service.TileService;
import house.x1337.app.smb3.ui.editor.GameEditorWindow;
import house.x1337.app.smb3.ui.editor.level.enemy.create.CreateEnemyFromImageWindow;
import house.x1337.app.smb3.ui.editor.level.levelobject.create.CreateObjectFromImageWindow;
import house.x1337.app.smb3.ui.editor.level.tab.LevelSceneEditorTab;
import house.x1337.app.smb3.ui.editor.level.tab.LevelSceneTabs;
import house.x1337.app.smb3.ui.editor.level.tile.palette.TilePalettes;
import house.x1337.app.smb3.ui.editor.map.tab.WorldMapEditorTab;
import house.x1337.app.smb3.ui.editor.map.tab.WorldMapTabs;
import lombok.RequiredArgsConstructor;

import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static house.x1337.app.smb3.enumeration.GameContext.WORLD_MAP;

/**
 * Makes an enemy, an object or a map NPC out of a Tiles palette tile, in the creation window an image would open.
 * Once the stamp is saved it stands for the tile: the tile leaves the palettes (its record stays), every stored level
 * scene or world map and every open tab of its context gets the stamp where the tile was, and later PNG imports place
 * the stamp wherever its pixels are. See kb/editor.md, "Stamps made from a tile".
 */
@Singleton
@RequiredArgsConstructor
public class TileStampCreation {
    private final TileService tileService;
    private final TileReferenceReplacement tileReferenceReplacement;
    private final TileWindows tileWindows;

    /** Opens the enemy window, or the map NPC window for a world map tile, on the tile's picture. */
    public void createEnemyFrom(final Tile tile) {
        final CreateEnemyFromImageWindow window = getBean(
            CreateEnemyFromImageWindow.class,
            getBean(GameEditorWindow.class),
            tile.getContext()
        );
        window.render(tile.toImage());
        window.whenCreated(enemy -> standFor(tile, enemy.getId(), null));
        window.setVisible(true);
    }

    public void createObjectFrom(final Tile tile) {
        final CreateObjectFromImageWindow window = getBean(
            CreateObjectFromImageWindow.class,
            getBean(GameEditorWindow.class)
        );
        window.render(tile.toImage());
        window.whenCreated(stamp -> standFor(tile, null, stamp.getId()));
        window.setVisible(true);
    }

    /** Makes the stamp stand for {@code tile} in the database, the open tabs and the palettes, then says where. */
    void standFor(
        final Tile tile,
        final String enemyStampId,
        final String objectStampId
    ) {
        tileService.markReplacedByStamp(tile, enemyStampId, objectStampId);
        final int cells = tileReferenceReplacement.replaceWithStamp(tile, done -> {
        });
        if (tile.getContext() == WORLD_MAP) {
            for (final WorldMapEditorTab tab : getBean(WorldMapTabs.class).getWorldMapTabs()) {
                tab.replaceTileWithItsNpc(tile);
            }
        } else {
            for (final LevelSceneEditorTab tab : getBean(LevelSceneTabs.class).getLevelSceneTabs()) {
                tab.replaceTileWithItsStamp(tile);
            }
        }
        // Looked up here, as the palettes build their menus with this class
        getBean(TilePalettes.class).showTile(tile);
        tileWindows.sayReplacedByItsStamp(tile, cells);
    }
}
