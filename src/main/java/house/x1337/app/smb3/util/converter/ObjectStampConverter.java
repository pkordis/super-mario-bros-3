package house.x1337.app.smb3.util.converter;

import house.x1337.app.smb3.model.game.levelobject.ObjectStamp;
import house.x1337.app.smb3.model.repository.ObjectStampRecord;
import house.x1337.app.smb3.util.extractor.TilesExtractor;

import java.util.HashMap;
import java.util.Map;

/** Converts an object stamp between its domain shape, holding resolved tiles, and the record it is stored as. */
public interface ObjectStampConverter extends TilesExtractor {
    /** @throws IllegalStateException when the stamp has no color variant */
    default ObjectStamp toObjectStamp(final ObjectStampRecord record) {
        final ObjectStamp stamp = ObjectStamp.builder()
            .id(record.getId())
            .description(record.getDescription())
            .objectType(record.getObjectType())
            .tiles(toTileGrid(record.getTileIds(), record.getRows(), record.getColumns()))
            .renderingStarter(record.getRenderingStarter())
            .updatedAt(record.getUpdatedAt())
            .data(copyOf(record.getData()))
            .build();
        stamp.colorVariant();
        return stamp;
    }

    default ObjectStampRecord toObjectStampRecord(final ObjectStamp stamp) {
        return ObjectStampRecord.builder()
            .id(stamp.getId())
            .description(stamp.getDescription())
            .objectType(stamp.getObjectType())
            .rows(stamp.getRows())
            .columns(stamp.getColumns())
            .tileIds(extractTileIds(stamp.getTiles()))
            .renderingStarter(stamp.getRenderingStarter())
            .updatedAt(stamp.getUpdatedAt())
            .data(copyOf(stamp.getData()))
            .build();
    }

    private Map<String, Object> copyOf(final Map<String, Object> data) {
        return data == null ? new HashMap<>() : new HashMap<>(data);
    }
}
