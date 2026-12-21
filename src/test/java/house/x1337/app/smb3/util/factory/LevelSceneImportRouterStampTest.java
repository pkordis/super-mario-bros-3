package house.x1337.app.smb3.util.factory;

import house.x1337.app.smb3.enumeration.LevelSceneLayerType;
import house.x1337.app.smb3.game.level.scene.LevelScene.LevelSceneLayer;
import house.x1337.app.smb3.model.game.LevelSceneDimensions;
import house.x1337.app.smb3.model.game.enemy.EnemyPlacement;
import house.x1337.app.smb3.model.game.levelobject.ObjectPlacement;
import house.x1337.app.smb3.model.ui.tile.Tile;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static house.x1337.app.smb3.GameConstants.NULL_TILE;
import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.NON_PLAYABLE_CHARACTERS;
import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.STATIC_ENVIRONMENT;
import static house.x1337.app.smb3.enumeration.TileType.SOLID;
import static org.assertj.core.api.Assertions.assertThat;

/** A tile an enemy or object stamp was made from is imported as that stamp, placed on its cell on the NPC layer. */
class LevelSceneImportRouterStampTest {
    private final LevelSceneImportRouter router = new LevelSceneImportRouter();

    @Test
    @DisplayName("The enemy and the object take their tiles' cells, and no layer keeps those tiles")
    void stampsTakeTheirTilesCells() {
        // Prepare
        final Tile ground = Tile.builder().id(1000).type(SOLID).build();
        final Tile enemy = Tile.builder().id(1001).type(SOLID).replacedByEnemyStampId("goomba").build();
        final Tile object = Tile.builder().id(1002).type(SOLID).replacedByObjectStampId("platform").build();
        final Tile[][] grid = {{ground, enemy}, {object, ground}};

        // Execute
        final List<LevelSceneLayer> layers = router.route(grid, new LevelSceneDimensions(2, 2));

        // Verify
        final LevelSceneLayer npcs = layerOf(layers, NON_PLAYABLE_CHARACTERS);
        assertThat(npcs.getEnemyPlacements()).containsExactly(new EnemyPlacement("goomba", 16, 0));
        assertThat(npcs.getObjectPlacements()).containsExactly(new ObjectPlacement("platform", 0, 1, null));
        assertThat(layerOf(layers, STATIC_ENVIRONMENT).getTiles()[0][1]).isSameAs(NULL_TILE);
        assertThat(layerOf(layers, STATIC_ENVIRONMENT).getTiles()[0][0]).isSameAs(ground);
    }

    private LevelSceneLayer layerOf(
        final List<LevelSceneLayer> layers,
        final LevelSceneLayerType type
    ) {
        return layers.stream().filter(layer -> layer.getType() == type).findFirst().orElseThrow();
    }
}