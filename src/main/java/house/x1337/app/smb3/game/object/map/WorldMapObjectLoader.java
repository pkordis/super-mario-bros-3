package house.x1337.app.smb3.game.object.map;

import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.enumeration.WorldMapLayerType;
import house.x1337.app.smb3.enumeration.WorldMapObjectTypeSingleTiled;
import house.x1337.app.smb3.game.map.WorldMap;
import house.x1337.app.smb3.game.object.Animator;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.repository.WorldMapObjectRecord;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.service.WorldMapObjectService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static house.x1337.app.smb3.GameConstants.NULL_TILE;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.BACKGROUND;

/**
 * Hands the objects of a built world map to their animators: every cell of a layer other than Background whose tile
 * has a world map object record. The animators paint into the layer geometries of the map node.
 */
@Slf4j
@Singleton
@RequiredArgsConstructor
public class WorldMapObjectLoader {
    private final WorldMapObjectService worldMapObjectService;
    private final Animator.Registry animatorRegistry;

    public void load(
        final Node worldMapNode,
        final WorldMap worldMap
    ) {
        animatorRegistry.resetAll(WorldMapObjectAnimator.class);
        for (final WorldMapObject object : findObjects(worldMap)) {
            animatorRegistry.findSuitableWorldMapObjectAnimator(object.getType()).add(object);
        }
        final Map<WorldMapLayerType, Geometry> layerGeometries = findLayerGeometries(worldMapNode);
        animatorRegistry
            .getWorldMapObjectAnimators()
            .forEach(animator -> animator.registerMap(layerGeometries, worldMap.getDimensions()));
    }

    public List<WorldMapObject> findObjects(final WorldMap worldMap) {
        final List<WorldMapObject> objects = new ArrayList<>();
        for (final WorldMapLayerType layerType : WorldMapLayerType.values()) {
            final WorldMap.WorldMapLayer layer = worldMap.getLayer(layerType);
            if (layerType == BACKGROUND || layer == null || layer.getTiles() == null) {
                continue;
            }
            final Tile[][] tiles = layer.getTiles();
            final Map<Integer, WorldMapObjectRecord> recordsById = worldMapObjectService
                .findAllByTiles(distinctTiles(tiles));
            for (int row = 0; row < tiles.length; row++) {
                for (int column = 0; column < tiles[row].length; column++) {
                    final Tile tile = tiles[row][column];
                    if (tile == null || tile == NULL_TILE) {
                        continue;
                    }
                    final Coordinates cell = Coordinates.of(column, row);
                    findType(recordsById.get(tile.getId()))
                        .ifPresent(type -> objects.add(new WorldMapObject(cell, type, layerType)));
                }
            }
        }
        return objects;
    }

    private Optional<WorldMapObjectTypeSingleTiled> findType(final WorldMapObjectRecord record) {
        if (record == null) {
            return Optional.empty();
        }
        final Optional<WorldMapObjectTypeSingleTiled> type = record.findWorldMapObjectType();
        if (type.isEmpty()) {
            log.warn("World map object {} names no known type ({}), so it does not animate.", record.getId(),
                record.getType());
        }
        return type;
    }

    private List<Tile> distinctTiles(final Tile[][] tiles) {
        final Map<Integer, Tile> byId = new HashMap<>();
        for (final Tile[] row : tiles) {
            for (final Tile tile : row) {
                if (tile != null && tile != NULL_TILE) {
                    byId.putIfAbsent(tile.getId(), tile);
                }
            }
        }
        return List.copyOf(byId.values());
    }

    private Map<WorldMapLayerType, Geometry> findLayerGeometries(
        final Node worldMapNode
    ) {
        final Map<WorldMapLayerType, Geometry> geometries = new EnumMap<>(WorldMapLayerType.class);
        for (final WorldMapLayerType layerType : WorldMapLayerType.values()) {
            final Spatial spatial = worldMapNode.getChild(layerType.name());
            if (layerType != BACKGROUND && spatial instanceof final Geometry geometry) {
                geometries.put(layerType, geometry);
            }
        }
        return geometries;
    }
}
