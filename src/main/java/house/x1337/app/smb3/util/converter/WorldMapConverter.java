package house.x1337.app.smb3.util.converter;

import house.x1337.app.smb3.enumeration.WorldMapLayerType;
import house.x1337.app.smb3.game.map.WorldMap;
import house.x1337.app.smb3.game.map.WorldMap.WorldMapLayer;
import house.x1337.app.smb3.model.game.WorldMapDimensions;
import house.x1337.app.smb3.model.game.enemy.EnemyPlacement;
import house.x1337.app.smb3.model.repository.EnemyPlacementRecord;
import house.x1337.app.smb3.model.repository.WorldMapRecord;
import house.x1337.app.smb3.model.repository.WorldMapRecord.WorldMapLayerData;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.util.extractor.TilesExtractor;
import house.x1337.app.smb3.util.normalizer.WorldMapRecordNormalizer;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static house.x1337.app.smb3.GameConstants.NULL_TILE;

/**
 * Converts between a stored world map and the one the editor works on. A layer, row or cell missing from the record,
 * or a tile id that no longer resolves, becomes {@code NULL_TILE}, so every layer of the map is a full grid.
 */
public interface WorldMapConverter extends TilesExtractor, WorldMapRecordNormalizer {
    default WorldMap toWorldMap(final WorldMapRecord record) {
        final Map<WorldMapLayerType, WorldMapLayer> layers = new EnumMap<>(WorldMapLayerType.class);
        for (final WorldMapLayerType type : WorldMapLayerType.values()) {
            final WorldMapLayerData data = record.getLayers() != null ? record.getLayers().get(type.name()) : null;
            layers.put(type, toWorldMapLayer(type, data, record.getRows(), record.getColumns()));
        }
        return WorldMap.builder()
            .id(record.getId())
            .number(record.getNumber())
            .title(record.getTitle())
            .description(record.getDescription())
            .dimensions(new WorldMapDimensions(record.getColumns(), record.getRows()))
            .updatedAt(record.getUpdatedAt())
            .backgroundMusic(record.getBackgroundMusic())
            .layers(layers)
            .build();
    }

    default WorldMapRecord toWorldMapRecord(final WorldMap worldMap) {
        final WorldMapRecord.WorldMapRecordBuilder builder = WorldMapRecord.builder()
            .id(worldMap.getId())
            .number(worldMap.getNumber())
            .title(worldMap.getTitle())
            .description(worldMap.getDescription())
            .rows(worldMap.getDimensions().rows())
            .columns(worldMap.getDimensions().columns())
            .updatedAt(worldMap.getUpdatedAt())
            .backgroundMusic(worldMap.getBackgroundMusic());
        for (final WorldMapLayerType type : WorldMapLayerType.values()) {
            builder.layer(type.name(), toLayerData(type, worldMap.getLayer(type)));
        }
        return normalize(builder.build());
    }

    private WorldMapLayer toWorldMapLayer(
        final WorldMapLayerType type,
        final WorldMapLayerData data,
        final int rows,
        final int columns
    ) {
        final int[] tileIds = data != null ? data.getTileIds() : null;
        final Tile[][] tiles = new Tile[rows][columns];
        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                final int index = row * columns + column;
                final int id = tileIds != null && index < tileIds.length ? tileIds[index] : NULL_TILE.getId();
                tiles[row][column] = getTilesProvider().findById(id).orElse(NULL_TILE);
            }
        }
        final List<EnemyPlacement> placements = new ArrayList<>();
        if (data != null && data.getEnemyPlacements() != null) {
            data.getEnemyPlacements().forEach(placement -> placements.add(
                new EnemyPlacement(placement.getStampId(), placement.getX(), placement.getY())
            ));
        }
        return WorldMapLayer.builder()
            .type(type)
            .visible(true)
            .tiles(tiles)
            .enemyPlacements(placements)
            .build();
    }

    private WorldMapLayerData toLayerData(final WorldMapLayerType type, final WorldMapLayer layer) {
        final List<EnemyPlacementRecord> placements = new ArrayList<>();
        if (layer != null && layer.getEnemyPlacements() != null) {
            layer.getEnemyPlacements().forEach(placement -> placements.add(
                new EnemyPlacementRecord(placement.stampId(), placement.x(), placement.y())
            ));
        }
        return WorldMapLayerData.builder()
            .type(type)
            .tileIds(layer != null ? extractTileIds(layer.getTiles()) : null)
            .enemyPlacements(placements)
            .build();
    }
}
