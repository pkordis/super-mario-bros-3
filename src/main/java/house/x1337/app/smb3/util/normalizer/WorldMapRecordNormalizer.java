package house.x1337.app.smb3.util.normalizer;

import house.x1337.app.smb3.enumeration.WorldMapLayerType;
import house.x1337.app.smb3.model.repository.WorldMapRecord;
import house.x1337.app.smb3.model.repository.WorldMapRecord.WorldMapLayerData;

import java.util.ArrayList;
import java.util.Map;

import static house.x1337.app.smb3.GameConstants.NULL_TILE;

/**
 * Returns a copy of a world map record with an entry for every {@link WorldMapLayerType}, each holding a full
 * {@code rows * columns} array of tile ids ({@code NULL_TILE} where a cell or the layer is missing) and a list of
 * placements, empty when it has none. The copy shares no array or list with the record.
 */
public interface WorldMapRecordNormalizer {
    default WorldMapRecord normalize(final WorldMapRecord record) {
        final int rows = record.getRows();
        final int columns = record.getColumns();
        final Map<String, WorldMapLayerData> layers = record.getLayers();
        final WorldMapRecord.WorldMapRecordBuilder builder = WorldMapRecord.builder()
            .id(record.getId())
            .number(record.getNumber())
            .title(record.getTitle())
            .description(record.getDescription())
            .rows(rows)
            .columns(columns)
            .updatedAt(record.getUpdatedAt())
            .backgroundMusic(record.getBackgroundMusic());
        for (final WorldMapLayerType type : WorldMapLayerType.values()) {
            final WorldMapLayerData existing = layers != null ? layers.get(type.name()) : null;
            builder.layer(type.name(), WorldMapLayerData.builder()
                .type(type)
                .tileIds(fullTileIds(existing != null ? existing.getTileIds() : null, rows * columns))
                .enemyPlacements(existing != null && existing.getEnemyPlacements() != null
                    ? new ArrayList<>(existing.getEnemyPlacements())
                    : new ArrayList<>())
                .build());
        }
        return builder.build();
    }

    private int[] fullTileIds(
        final int[] tileIds,
        final int length
    ) {
        final int[] full = new int[length];
        for (int index = 0; index < length; index++) {
            full[index] = tileIds != null && index < tileIds.length ? tileIds[index] : NULL_TILE.getId();
        }
        return full;
    }
}
