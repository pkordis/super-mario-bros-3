package house.x1337.app.smb3.util.converter;

import house.x1337.app.smb3.enumeration.LevelSceneLayerType;
import house.x1337.app.smb3.enumeration.ScrollMode;
import house.x1337.app.smb3.game.level.scene.LevelScene;
import house.x1337.app.smb3.model.game.LevelSceneDimensions;
import house.x1337.app.smb3.model.game.camera.CameraTimeline;
import house.x1337.app.smb3.model.game.camera.CameraTimelineEntry;
import house.x1337.app.smb3.model.repository.CameraTimelineEntryRecord;
import house.x1337.app.smb3.model.repository.LevelSceneRecord;
import house.x1337.app.smb3.util.normalizer.LevelSceneRecordNormalizer;

import java.util.List;

import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.*;
import static house.x1337.app.smb3.enumeration.LevelType.DEFAULT;
import static house.x1337.app.smb3.enumeration.ScrollMode.PLAYER_DRIVEN;
import static house.x1337.app.smb3.enumeration.ScrollMode.XY_TO_TIME_FUNCTION;
import static house.x1337.app.smb3.enumeration.VerticalScrollMode.FREE;

public interface LevelSceneConverter extends LevelSceneLayerConverter, LevelSceneRecordNormalizer {
    default LevelScene toLevelScene(final LevelSceneRecord levelSceneRecord) {
        final ScrollMode scrollMode = levelSceneRecord.getScrollMode() == null
            ? PLAYER_DRIVEN
            : levelSceneRecord.getScrollMode();
        return LevelScene.builder()
            .id(levelSceneRecord.getId())
            .title(levelSceneRecord.getTitle())
            .description(levelSceneRecord.getDescription())
            .dimensions(new LevelSceneDimensions(levelSceneRecord.getColumns(), levelSceneRecord.getRows()))
            .updatedAt(levelSceneRecord.getUpdatedAt())
            .renderingStarter(levelSceneRecord.getRenderingStarter())
            .spawnPoint(levelSceneRecord.getSpawnPoint())
            .toadSpawnPoint(levelSceneRecord.getToadSpawnPoint())
            .movingArea(levelSceneRecord.getMovingArea())
            .levelCompletionCard(levelSceneRecord.getLevelCompletionCard())
            .backgroundMusic(levelSceneRecord.getBackgroundMusic())
            .scrollMode(scrollMode)
            .type(levelSceneRecord.getType() == null ? DEFAULT : levelSceneRecord.getType())
            .cameraTimeline(scrollMode == XY_TO_TIME_FUNCTION
                ? toCameraTimeline(levelSceneRecord.getCameraTimeline())
                : null)
            .verticalScrollMode(levelSceneRecord.getVerticalScrollMode() == null
                ? FREE
                : levelSceneRecord.getVerticalScrollMode())
            .airLayer(toLevelSceneLayer(AIR, levelSceneRecord))
            .airDecorationsLayer(toLevelSceneLayer(DECORATIONS_AIR, levelSceneRecord))
            .landDecorationsLayer(toLevelSceneLayer(DECORATIONS_LAND, levelSceneRecord))
            .staticEnvironmentLayer(toLevelSceneLayer(STATIC_ENVIRONMENT, levelSceneRecord))
            .interactiveObjectsLayer(toLevelSceneLayer(INTERACTIVE_OBJECTS, levelSceneRecord))
            .nonPlayableCharactersLayer(toLevelSceneLayer(NON_PLAYABLE_CHARACTERS, levelSceneRecord))
            .build();
    }

    default LevelSceneRecord toLevelSceneRecord(final LevelScene levelScene) {
        final LevelSceneRecord.LevelSceneRecordBuilder builder = LevelSceneRecord.builder()
            .id(levelScene.getId())
            .title(levelScene.getTitle())
            .description(levelScene.getDescription())
            .rows(levelScene.getDimensions().rows())
            .columns(levelScene.getDimensions().columns())
            .updatedAt(System.currentTimeMillis())
            .renderingStarter(levelScene.getRenderingStarter())
            .spawnPoint(levelScene.getSpawnPoint())
            .toadSpawnPoint(levelScene.getToadSpawnPoint())
            .movingArea(levelScene.getMovingArea())
            .levelCompletionCard(levelScene.getLevelCompletionCard())
            .backgroundMusic(levelScene.getBackgroundMusic())
            .scrollMode(levelScene.getScrollMode())
            .type(levelScene.getType())
            .cameraTimeline(toCameraTimelineRecords(levelScene.getCameraTimeline()))
            .verticalScrollMode(levelScene.getVerticalScrollMode());
        for (final LevelSceneLayerType type : values()) {
            builder.layer(type.name(), toLayerData(type, levelScene.getLayer(type)));
        }
        return normalize(builder.build());
    }

    private CameraTimeline toCameraTimeline(final List<CameraTimelineEntryRecord> records) {
        if (records == null) {
            return null;
        }
        return new CameraTimeline(records.stream()
            .map(entry -> new CameraTimelineEntry(entry.getTick(), entry.getX(), entry.getY()))
            .toList());
    }

    private List<CameraTimelineEntryRecord> toCameraTimelineRecords(final CameraTimeline timeline) {
        if (timeline == null) {
            return null;
        }
        return timeline.entries().stream()
            .map(entry -> new CameraTimelineEntryRecord(entry.tick(), entry.x(), entry.y()))
            .toList();
    }
}
