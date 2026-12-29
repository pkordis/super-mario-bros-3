package house.x1337.app.smb3.ui.editor.level.levelobject.create;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.model.game.ColorVariant;
import house.x1337.app.smb3.model.repository.LevelObjectRecord;
import house.x1337.app.smb3.model.repository.TileRecord;
import house.x1337.app.smb3.service.LevelObjectService;
import house.x1337.app.smb3.service.TileService;
import house.x1337.app.smb3.ui.editor.level.tile.palette.TilePalettes;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.Map;

import static house.x1337.app.smb3.enumeration.TileType.OBJECT_INTERACTIVE_SINGLE;

/**
 * Creates a custom single-tiled level object: a level scene tile and the object's record with the tile's id. The new
 * tile is shown in the level scene Tiles palette straight away.
 */
@Slf4j
@Singleton
@RequiredArgsConstructor
public class LevelObjectCreation {
    private final TileService tileService;
    private final LevelObjectService levelObjectService;
    private final TilePalettes tilePalettes;

    public LevelObjectRecord create(
        final String type,
        final String description,
        final int[] originalArgbData,
        final int[] editedArgbData,
        final Map<String, Object> data,
        final ColorVariant variant
    ) {
        final TileRecord tileRecord = tileService.createCustomTile(
            OBJECT_INTERACTIVE_SINGLE,
            description,
            originalArgbData,
            editedArgbData
        );
        final LevelObjectRecord record = LevelObjectRecord.builder()
            .id(tileRecord.getId())
            .type(type)
            .description(description)
            .colorVariant(variant.number())
            .data(data)
            .build();
        levelObjectService.upsert(record);
        tileService.findById(tileRecord.getId()).ifPresent(tilePalettes::addTile);
        log.info("Created custom level object: id={}, type={}, description={}", record.getId(), type, description);
        return record;
    }
}
