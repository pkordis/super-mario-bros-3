package house.x1337.app.smb3.util.normalizer;

import house.x1337.app.smb3.enumeration.LevelSceneLayerType;
import house.x1337.app.smb3.enumeration.ScrollMode;
import house.x1337.app.smb3.model.repository.LevelSceneRecord;
import house.x1337.app.smb3.model.repository.LevelSceneRecord.LevelSceneLayerData;

import java.util.ArrayList;
import java.util.Map;

import static house.x1337.app.smb3.GameConstants.NULL_TILE;
import static house.x1337.app.smb3.enumeration.LevelType.DEFAULT;
import static house.x1337.app.smb3.enumeration.ScrollMode.PLAYER_DRIVEN;
import static house.x1337.app.smb3.enumeration.ScrollMode.XY_TO_TIME_FUNCTION;
import static house.x1337.app.smb3.enumeration.VerticalScrollMode.FREE;

/**
 * Enforces the data-driven assumptions of a persisted {@link LevelSceneRecord}: a record may never
 * have a layer missing. After normalization the record's layer map contains an entry for every
 * {@link LevelSceneLayerType} and each layer holds a complete flattened {@code rows * columns} grid.
 * Any gap — a missing layer type or a missing cell — is filled with the {@code NULL_TILE} id
 * ({@code 0}), so an empty layer is represented by an all-zero array rather than {@code null}. A layer's enemy and
 * object placements are kept, an empty list when it has none. A record without a scroll mode gets
 * {@code PLAYER_DRIVEN}, one without a type {@code DEFAULT}, one without a vertical scroll mode {@code FREE}, and
 * the camera timeline is kept for {@code XY_TO_TIME_FUNCTION} only.
 */
public interface LevelSceneRecordNormalizer {
    default LevelSceneRecord normalize(final LevelSceneRecord record) {
        final int rows = record.getRows();
        final int columns = record.getColumns();
        final Map<String, LevelSceneLayerData> layers = record.getLayers();
        final ScrollMode scrollMode = record.getScrollMode() == null ? PLAYER_DRIVEN : record.getScrollMode();
        final LevelSceneRecord.LevelSceneRecordBuilder builder = LevelSceneRecord.builder()
            .id(record.getId())
            .title(record.getTitle())
            .description(record.getDescription())
            .rows(rows)
            .columns(columns)
            .updatedAt(record.getUpdatedAt())
            .renderingStarter(record.getRenderingStarter())
            .spawnPoint(record.getSpawnPoint())
            .toadSpawnPoint(record.getToadSpawnPoint())
            .movingArea(record.getMovingArea())
            .levelCompletionCard(record.getLevelCompletionCard())
            .backgroundMusic(record.getBackgroundMusic())
            .scrollMode(scrollMode)
            .type(record.getType() == null ? DEFAULT : record.getType())
            .cameraTimeline(scrollMode == XY_TO_TIME_FUNCTION && record.getCameraTimeline() != null
                ? new ArrayList<>(record.getCameraTimeline())
                : null)
            .verticalScrollMode(record.getVerticalScrollMode() == null ? FREE : record.getVerticalScrollMode());
        for (final LevelSceneLayerType type : LevelSceneLayerType.values()) {
            final LevelSceneLayerData existing = (layers != null) ? layers.get(type.name()) : null;
            final int[] tileIds = normalizeTileIds(
                (existing != null) ? existing.getTileIds() : null, rows, columns);
            builder.layer(type.name(), LevelSceneLayerData.builder()
                .type(type)
                .tileIds(tileIds)
                .enemyPlacements(existing != null && existing.getEnemyPlacements() != null
                    ? new ArrayList<>(existing.getEnemyPlacements())
                    : new ArrayList<>())
                .objectPlacements(existing != null && existing.getObjectPlacements() != null
                    ? new ArrayList<>(existing.getObjectPlacements())
                    : new ArrayList<>())
                .build());
        }
        return builder.build();
    }

    default int[] normalizeTileIds(final int[] tileIds, final int rows, final int columns) {
        final int length = rows * columns;
        final int[] normalized = new int[length];
        for (int i = 0; i < length; i++) {
            normalized[i] = (tileIds != null && i < tileIds.length)
                    ? tileIds[i]
                    : NULL_TILE.getId();
        }
        return normalized;
    }
}
