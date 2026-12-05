package house.x1337.app.smb3.util.converter;

import house.x1337.app.smb3.game.map.Level;
import house.x1337.app.smb3.model.repository.LevelRecord;

public interface LevelConverter {
    default Level toLevel(final LevelRecord record) {
        return Level.builder()
            .id(record.getId())
            .worldMapId(record.getWorldMapId())
            .anchor(record.getAnchor())
            .cell(record.getCell())
            .number(record.getNumber())
            .levelSceneId(record.getLevelSceneId())
            .build();
    }

    default LevelRecord toLevelRecord(final Level level) {
        return LevelRecord.builder()
            .id(level.getId())
            .worldMapId(level.getWorldMapId())
            .anchor(level.getAnchor())
            .cell(level.getCell())
            .number(level.getNumber())
            .levelSceneId(level.getLevelSceneId())
            .build();
    }
}
