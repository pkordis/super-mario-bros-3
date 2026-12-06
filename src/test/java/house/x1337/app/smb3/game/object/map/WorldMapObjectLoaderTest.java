package house.x1337.app.smb3.game.object.map;

import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import house.x1337.app.smb3.enumeration.WorldMapLayerType;
import house.x1337.app.smb3.game.map.WorldMap;
import house.x1337.app.smb3.game.object.Animator;
import house.x1337.app.smb3.model.game.WorldMapDimensions;
import house.x1337.app.smb3.model.repository.WorldMapObjectRecord;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.service.WorldMapObjectService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;

import java.util.Collection;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static house.x1337.app.smb3.GameConstants.NULL_TILE;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.ACTIVE_MAP_OBJECTS;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.BACKGROUND;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.DECORATIONS;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.PATHS_AND_LEVELS;
import static house.x1337.app.smb3.enumeration.WorldMapObjectTypeSingleTiled.DANCING_BUSH;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * The objects of a map are the cells of every layer but Background whose tile has a map object record of a known
 * type; loading hands them to their animators and registers the animators with the map's layer geometries.
 */
class WorldMapObjectLoaderTest {
    private static final int BUSH_TILE = 100;
    private static final int UNKNOWN_TILE = 101;
    private static final int PLAIN_TILE = 102;

    private final WorldMapObjectService worldMapObjectService = mock(WorldMapObjectService.class);
    private final Animator.Registry animatorRegistry = mock(Animator.Registry.class);
    private final WorldMapObjectAnimator animator = mock(WorldMapObjectAnimator.class);
    private final WorldMapObjectLoader loader = new WorldMapObjectLoader(worldMapObjectService, animatorRegistry);

    @BeforeEach
    void prepare() {
        final Map<Integer, WorldMapObjectRecord> records = Map.of(
            BUSH_TILE, WorldMapObjectRecord.builder().id(BUSH_TILE).type(DANCING_BUSH.name()).build(),
            UNKNOWN_TILE, WorldMapObjectRecord.builder().id(UNKNOWN_TILE).type("GONE").build()
        );
        when(worldMapObjectService.findAllByTiles(any())).thenAnswer(invocation -> {
            final Map<Integer, WorldMapObjectRecord> found = new HashMap<>();
            for (final Tile tile : invocation.<Collection<Tile>>getArgument(0)) {
                if (records.containsKey(tile.getId())) {
                    found.put(tile.getId(), records.get(tile.getId()));
                }
            }
            return found;
        });
        when(animatorRegistry.findSuitableWorldMapObjectAnimator(DANCING_BUSH)).thenReturn(animator);
        when(animatorRegistry.getWorldMapObjectAnimators()).thenReturn(List.of(animator));
    }

    @Test
    @DisplayName("A map object tile is found on every layer but Background, on the layer it sits on")
    void findsTheObjectsOnTheLayersButBackground() {
        // Prepare
        final WorldMap worldMap = worldMap();

        // Execute
        final List<WorldMapObject> objects = loader.findObjects(worldMap);

        // Verify
        assertThat(objects).containsExactlyInAnyOrder(
            new WorldMapObject(of(1, 0), DANCING_BUSH, DECORATIONS),
            new WorldMapObject(of(0, 1), DANCING_BUSH, PATHS_AND_LEVELS),
            new WorldMapObject(of(1, 1), DANCING_BUSH, ACTIVE_MAP_OBJECTS)
        );
    }

    @Test
    @DisplayName("Loading resets the map animators, hands them the objects and registers them with the layers")
    void loadingRegistersTheAnimators() {
        // Prepare
        final Node node = new Node("WorldMap");
        for (final WorldMapLayerType type : WorldMapLayerType.values()) {
            node.attachChild(new Geometry(type.name()));
        }
        final WorldMap worldMap = worldMap();

        // Execute
        loader.load(node, worldMap);

        // Verify
        final InOrder order = inOrder(animatorRegistry, animator);
        order.verify(animatorRegistry).resetAll(WorldMapObjectAnimator.class);
        order.verify(animator).add(new WorldMapObject(of(1, 0), DANCING_BUSH, DECORATIONS));
        @SuppressWarnings("unchecked")
        final ArgumentCaptor<Map<WorldMapLayerType, Geometry>> layers = ArgumentCaptor.forClass(Map.class);
        verify(animator).registerMap(layers.capture(), eq(new WorldMapDimensions(2, 2)));
        assertThat(layers.getValue()).containsOnlyKeys(DECORATIONS, PATHS_AND_LEVELS, ACTIVE_MAP_OBJECTS);
        assertThat(layers.getValue().get(DECORATIONS)).isSameAs(node.getChild(DECORATIONS.name()));
    }

    private WorldMap worldMap() {
        final Map<WorldMapLayerType, WorldMap.WorldMapLayer> layers = new EnumMap<>(WorldMapLayerType.class);
        layers.put(BACKGROUND, layer(BACKGROUND, new Tile[][] {
            {tile(BUSH_TILE), tile(BUSH_TILE)},
            {tile(BUSH_TILE), tile(BUSH_TILE)}
        }));
        layers.put(DECORATIONS, layer(DECORATIONS, new Tile[][] {
            {tile(PLAIN_TILE), tile(BUSH_TILE)},
            {NULL_TILE, null}
        }));
        layers.put(PATHS_AND_LEVELS, layer(PATHS_AND_LEVELS, new Tile[][] {
            {tile(UNKNOWN_TILE), NULL_TILE},
            {tile(BUSH_TILE), NULL_TILE}
        }));
        layers.put(ACTIVE_MAP_OBJECTS, layer(ACTIVE_MAP_OBJECTS, new Tile[][] {
            {NULL_TILE, NULL_TILE},
            {NULL_TILE, tile(BUSH_TILE)}
        }));
        return WorldMap.builder().dimensions(new WorldMapDimensions(2, 2)).layers(layers).build();
    }

    private WorldMap.WorldMapLayer layer(final WorldMapLayerType type, final Tile[][] tiles) {
        return WorldMap.WorldMapLayer.builder().type(type).tiles(tiles).build();
    }

    private Tile tile(final int id) {
        return Tile.builder().id(id).build();
    }
}
