package house.x1337.app.smb3.ui.editor.level.tab;

import house.x1337.app.smb3.enumeration.enemy.EnemyType;
import house.x1337.app.smb3.game.level.scene.LevelScene.LevelSceneLayer;
import house.x1337.app.smb3.model.game.LevelSceneDimensions;
import house.x1337.app.smb3.model.game.PixelArea;
import house.x1337.app.smb3.model.game.enemy.CeilingPipeRules;
import house.x1337.app.smb3.model.game.enemy.EnemyPlacement;
import house.x1337.app.smb3.model.game.enemy.EnemyStamp;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.service.LevelObjectService;
import house.x1337.app.smb3.ui.editor.component.EnemyPlacementCapabilities;
import house.x1337.app.smb3.ui.editor.component.EnemyPlacementGrid;

import java.util.List;
import java.util.stream.Stream;

import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.INTERACTIVE_OBJECTS;
import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.NON_PLAYABLE_CHARACTERS;
import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.STATIC_ENVIRONMENT;
import static java.lang.Math.floorDiv;

/**
 * The enemies placed in a level scene's NPC layer. The placing itself is shared with the world map; a level scene
 * adds the stamps' placement rules, checked against the static environment. See kb/editor.md, "Enemy placements".
 */
public interface EnemyStampCapabilities extends PixelAreaCapabilities, EnemyPlacementCapabilities, CeilingPipeRules {
    List<LevelSceneLayer> getLayers();

    @Override
    default EnemyPlacementGrid getEnemyPlacementGrid() {
        return getLevelSceneEditorGrid();
    }

    @Override
    default boolean isNpcLayerActive() {
        final LevelSceneLayer activeLayer = getActiveLayer();
        return activeLayer != null && activeLayer.getType() == NON_PLAYABLE_CHARACTERS;
    }

    @Override
    default List<EnemyPlacement> findEnemyPlacements() {
        final List<LevelSceneLayer> layers = getLayers();
        if (layers == null) {
            return List.of();
        }
        return layers.stream()
            .filter(layer -> layer.getType() == NON_PLAYABLE_CHARACTERS && layer.getEnemyPlacements() != null)
            .findFirst()
            .map(LevelSceneLayer::getEnemyPlacements)
            .orElse(List.of());
    }

    @Override
    default List<PixelArea> enemiesOverlapping(final PixelArea area, final EnemyPlacement ignored) {
        return EnemyPlacementCapabilities.super.enemiesOverlapping(area, ignored);
    }

    @Override
    default boolean refusesOverlap(final PixelArea area, final EnemyPlacement ignored) {
        return PixelAreaCapabilities.super.refusesOverlap(area, ignored);
    }

    @Override
    default boolean allowsApplication(final EnemyStamp enemy, final EnemyPlacement placement) {
        return enemy.validateApplication(staticEnvironmentTiles(), placement);
    }

    /**
     * Drawn upside down as the enemy appears in the game: an enemy that hangs from ceilings right under a solid tile,
     * and a pipe plant right under a ceiling pipe.
     */
    @Override
    default boolean isDrawnUpsideDown(final EnemyStamp enemy, final EnemyPlacement placement) {
        final EnemyType type = enemy.getEnemyType();
        if (type.growsFromPipes()) {
            return isUnderACeilingPipe(staticEnvironmentTiles(), placement.x(), placement.y());
        }
        return type.hangsFromCeilings() && isSolidTileAbove(placement);
    }

    /**
     * Whether the cell just above the placement's top centre pixel holds a solid tile: a solid block on the interactive
     * objects layer, or else a solid tile of the static environment, as {@link LevelObjectService#isSolid} tells.
     */
    default boolean isSolidTileAbove(final EnemyPlacement placement) {
        final List<LevelSceneLayer> layers = getLayers();
        final int column = floorDiv(placement.x() + TILE_SPRITE_SIZE / 2, TILE_SPRITE_SIZE);
        final int row = floorDiv(placement.y() - 1, TILE_SPRITE_SIZE);
        if (layers == null || row < 0 || column < 0) {
            return false;
        }
        return Stream.of(INTERACTIVE_OBJECTS, STATIC_ENVIRONMENT)
            .flatMap(type -> layers.stream().filter(layer -> layer.getType() == type))
            .map(layer -> tileAt(layer.getTiles(), column, row))
            .filter(tile -> tile != null && tile.isRenderable())
            .findFirst()
            .map(tile -> getBean(LevelObjectService.class).isSolid(tile))
            .orElse(false);
    }

    private Tile tileAt(final Tile[][] tiles, final int column, final int row) {
        if (tiles == null || row >= tiles.length || tiles[row] == null || column >= tiles[row].length) {
            return null;
        }
        return tiles[row][column];
    }

    @Override
    default boolean isOffTheGrid(final EnemyPlacement placement) {
        return isOutsideTheScene(placement);
    }

    default Tile[][] staticEnvironmentTiles() {
        final List<LevelSceneLayer> layers = getLayers();
        if (layers == null) {
            return null;
        }
        return layers.stream()
            .filter(layer -> layer.getType() == STATIC_ENVIRONMENT)
            .findFirst()
            .map(LevelSceneLayer::getTiles)
            .orElse(null);
    }

    default boolean isOutsideTheScene(final EnemyPlacement placement) {
        final LevelSceneDimensions dimensions = getLevelSceneDimensions();
        return placement.x() < 0 || placement.y() < 0
            || placement.x() >= dimensions.columns() * TILE_SPRITE_SIZE
            || placement.y() >= dimensions.rows() * TILE_SPRITE_SIZE;
    }
}
