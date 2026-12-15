package house.x1337.app.smb3.util.converter;

import house.x1337.app.smb3.enumeration.LevelSceneLayerType;
import house.x1337.app.smb3.game.level.scene.LevelScene.LevelSceneLayer;
import house.x1337.app.smb3.model.game.enemy.EnemyPlacement;
import house.x1337.app.smb3.model.game.levelobject.ObjectPlacement;
import house.x1337.app.smb3.model.repository.EnemyPlacementRecord;
import house.x1337.app.smb3.model.repository.LevelSceneRecord;
import house.x1337.app.smb3.model.repository.LevelSceneRecord.LevelSceneLayerData;
import house.x1337.app.smb3.model.repository.ObjectPlacementRecord;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.util.extractor.TilesExtractor;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public interface LevelSceneLayerConverter extends TilesExtractor {
    /**
     * Builds a runtime layer for the given {@code type}, always producing a fully populated
     * {@code rows x columns} grid. A missing layer ({@code data == null}), a missing row or a missing
     * cell — as well as any unknown tile id — is filled with {@code NULL_TILE}, so the resulting
     * layer never has gaps and never has a {@code null} type.
     */
    default LevelSceneLayer toLevelSceneLayer(
        final LevelSceneLayerType type,
        final LevelSceneLayerData data,
        final int rows,
        final int columns
    ) {
        final int[] tileIds = (data != null) ? data.getTileIds() : null;
        final Tile[][] tiles = toTileGrid(tileIds, rows, columns);
        return LevelSceneLayer.builder()
            .type(type)
            .visible(true)
            .tiles(tiles)
            .enemyPlacements(toEnemyPlacements(data))
            .objectPlacements(toObjectPlacements(data))
            .build();
    }

    private List<EnemyPlacement> toEnemyPlacements(final LevelSceneLayerData data) {
        final List<EnemyPlacement> placements = new ArrayList<>();
        if (data != null && data.getEnemyPlacements() != null) {
            data.getEnemyPlacements().forEach(record -> placements.add(
                new EnemyPlacement(record.getStampId(), record.getX(), record.getY())
            ));
        }
        return placements;
    }

    default LevelSceneLayer toLevelSceneLayer(
        final LevelSceneLayerType layerType,
        final LevelSceneRecord levelSceneRecord
    ) {
        final Map<String, LevelSceneLayerData> layers = levelSceneRecord.getLayers();
        final LevelSceneLayerData layerData = (layers != null) ? layers.get(layerType.name()) : null;
        return toLevelSceneLayer(
            layerType,
            layerData,
            levelSceneRecord.getRows(),
            levelSceneRecord.getColumns()
        );
    }

    default LevelSceneLayerData toLayerData(final LevelSceneLayerType type, final LevelSceneLayer layer) {
        return LevelSceneLayerData.builder()
            .type(type)
            .tileIds((layer != null) ? extractTileIds(layer.getTiles()) : null)
            .enemyPlacements(toEnemyPlacementRecords(layer))
            .objectPlacements(toObjectPlacementRecords(layer))
            .build();
    }

    private List<EnemyPlacementRecord> toEnemyPlacementRecords(final LevelSceneLayer layer) {
        if (layer == null || layer.getEnemyPlacements() == null) {
            return new ArrayList<>();
        }
        return new ArrayList<>(layer
            .getEnemyPlacements()
            .stream()
            .map(placement -> new EnemyPlacementRecord(placement.stampId(), placement.x(), placement.y()))
            .toList());
    }

    private List<ObjectPlacement> toObjectPlacements(final LevelSceneLayerData data) {
        final List<ObjectPlacement> placements = new ArrayList<>();
        if (data != null && data.getObjectPlacements() != null) {
            data.getObjectPlacements().forEach(record -> placements.add(new ObjectPlacement(
                record.getStampId(),
                record.getColumn(),
                record.getRow(),
                record.getBehaviour()
            )));
        }
        return placements;
    }

    private List<ObjectPlacementRecord> toObjectPlacementRecords(final LevelSceneLayer layer) {
        if (layer == null || layer.getObjectPlacements() == null) {
            return new ArrayList<>();
        }
        return new ArrayList<>(layer
            .getObjectPlacements()
            .stream()
            .map(placement -> new ObjectPlacementRecord(
                placement.stampId(),
                placement.column(),
                placement.row(),
                placement.behaviour()
            ))
            .toList());
    }
}
