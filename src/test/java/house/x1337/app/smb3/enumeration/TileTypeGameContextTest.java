package house.x1337.app.smb3.enumeration;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.Arrays;

import static house.x1337.app.smb3.enumeration.GameContext.LEVEL_SCENE;
import static house.x1337.app.smb3.enumeration.GameContext.WORLD_MAP;
import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.INTERACTIVE_OBJECTS;
import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.NON_PLAYABLE_CHARACTERS;
import static house.x1337.app.smb3.enumeration.TileType.Category.VIRTUAL;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.ACTIVE_MAP_OBJECTS;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.BACKGROUND;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.DECORATIONS;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.PATHS_AND_LEVELS;
import static org.assertj.core.api.Assertions.assertThat;

class TileTypeGameContextTest {

    @ParameterizedTest
    @EnumSource(TileType.class)
    @DisplayName("A type owns a layer in each of its contexts and none in a context it is not in")
    void theOwningLayersFollowTheContexts(final TileType type) {
        // Execute & Verify
        assertThat(type.getContext()).as("%s belongs somewhere", type).isNotEmpty();
        if (type.belongsTo(WORLD_MAP)) {
            assertThat(type.getWorldMapLayerOwningType()).as("%s on a world map", type).isNotNull();
        } else {
            assertThat(type.getWorldMapLayerOwningType()).as("%s on a world map", type).isNull();
        }
        if (!type.belongsTo(LEVEL_SCENE)) {
            assertThat(type.getLevelSceneLayerOwningType()).as("%s in a level scene", type).isNull();
        } else if (type.getCategory() != VIRTUAL) {
            assertThat(type.getLevelSceneLayerOwningType()).as("%s in a level scene", type).isNotNull();
        }
    }

    @Test
    @DisplayName("The world map types per layer, interactive objects, NPC parts and the lock on active map objects")
    void theWorldMapTypesPerLayer() {
        // Execute & Verify
        assertThat(worldMapTypesOn(BACKGROUND)).containsExactlyInAnyOrder(TileType.MAP_LAND, TileType.MAP_WATER);
        assertThat(worldMapTypesOn(DECORATIONS)).containsExactlyInAnyOrder(
            TileType.MAP_BUSH_TREE,
            TileType.MAP_ROCK,
            TileType.MAP_RIVER,
            TileType.MAP_BORDER
        );
        assertThat(worldMapTypesOn(PATHS_AND_LEVELS)).containsExactlyInAnyOrder(
            TileType.MAP_PATH,
            TileType.MAP_LEVEL,
            TileType.MAP_FORTRESS,
            TileType.MAP_CASTLE,
            TileType.MAP_TOAD_HOUSE,
            TileType.MAP_SPADE_PANEL,
            TileType.MAP_START,
            TileType.MAP_BRIDGE,
            TileType.MAP_PIPE
        );
        assertThat(worldMapTypesOn(ACTIVE_MAP_OBJECTS)).containsExactlyInAnyOrder(
            TileType.OBJECT_INTERACTIVE_SINGLE,
            TileType.OBJECT_INTERACTIVE_PART,
            TileType.ENEMY_PART,
            TileType.MAP_LOCK_GATE
        );
    }

    @Test
    @DisplayName("An enemy part is an NPC on a level scene and on a world map")
    void anEnemyPartBelongsToBothContexts() {
        // Execute & Verify
        assertThat(TileType.ENEMY_PART.getContext()).containsExactlyInAnyOrder(LEVEL_SCENE, WORLD_MAP);
        assertThat(TileType.ENEMY_PART.getLevelSceneLayerOwningType()).isEqualTo(NON_PLAYABLE_CHARACTERS);
        assertThat(TileType.ENEMY_PART.getWorldMapLayerOwningType()).isEqualTo(ACTIVE_MAP_OBJECTS);
    }

    @Test
    @DisplayName("A world map only type paints on its own world map layer and on no level scene layer")
    void aWorldMapOnlyTypePaintsOnlyOnItsMapLayer() {
        // Execute & Verify
        assertThat(TileType.MAP_PATH.getContext()).containsExactlyInAnyOrder(WORLD_MAP);
        assertThat(TileType.MAP_PATH.isPaintableOnWorldMapLayer(PATHS_AND_LEVELS)).isTrue();
        assertThat(TileType.MAP_PATH.isPaintableOnWorldMapLayer(BACKGROUND)).isFalse();
        for (final LevelSceneLayerType layer : LevelSceneLayerType.values()) {
            assertThat(TileType.MAP_PATH.isPaintableOn(layer)).as("On %s", layer).isFalse();
        }
        assertThat(TileType.MAP_PATH.isPaintableOn(null)).as("With no scene open").isFalse();
    }

    @ParameterizedTest
    @EnumSource(value = TileType.class, names = {"OBJECT_INTERACTIVE_SINGLE", "OBJECT_INTERACTIVE_PART"})
    @DisplayName("An interactive object paints on the interactive objects of a scene and the active objects of a map")
    void anInteractiveObjectPaintsInBothContexts(final TileType type) {
        // Execute & Verify
        assertThat(type.getContext()).containsExactlyInAnyOrder(LEVEL_SCENE, WORLD_MAP);
        assertThat(type.isPaintableOn(INTERACTIVE_OBJECTS)).isTrue();
        assertThat(type.isPaintableOnWorldMapLayer(ACTIVE_MAP_OBJECTS)).isTrue();
        assertThat(type.isPaintableOnWorldMapLayer(PATHS_AND_LEVELS)).isFalse();
    }

    private TileType[] worldMapTypesOn(final WorldMapLayerType layer) {
        return Arrays.stream(TileType.values())
            .filter(type -> type.belongsTo(WORLD_MAP))
            .filter(type -> type.getWorldMapLayerOwningType() == layer)
            .toArray(TileType[]::new);
    }
}
