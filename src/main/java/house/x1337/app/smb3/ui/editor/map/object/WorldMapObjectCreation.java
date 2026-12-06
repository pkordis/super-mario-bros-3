package house.x1337.app.smb3.ui.editor.map.object;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.enumeration.WorldMapObjectTypeSingleTiled;
import house.x1337.app.smb3.model.repository.TileRecord;
import house.x1337.app.smb3.model.repository.WorldMapObjectRecord;
import house.x1337.app.smb3.service.TileService;
import house.x1337.app.smb3.service.WorldMapObjectService;
import house.x1337.app.smb3.ui.editor.level.tile.palette.TilePalettes;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static house.x1337.app.smb3.enumeration.GameContext.WORLD_MAP;
import static java.util.Comparator.comparing;

/**
 * Creates a world map object: a world map tile of the object type's tile type, and the object's record with the
 * tile's id. The new tile is shown in the world map Tiles palette.
 */
@Slf4j
@Singleton
@RequiredArgsConstructor
public class WorldMapObjectCreation {
    private final TileService tileService;
    private final WorldMapObjectService worldMapObjectService;
    private final TilePalettes tilePalettes;

    /** @return the types a world map object can be created with, by label */
    public List<WorldMapObjectTypeSingleTiled> getCreatableTypes() {
        return Arrays.stream(WorldMapObjectTypeSingleTiled.values())
            .filter(this::isCreatable)
            .sorted(comparing(WorldMapObjectTypeSingleTiled::getLabel))
            .toList();
    }

    /** @throws IllegalArgumentException when the type's tile would go on the Background layer, or on none */
    public WorldMapObjectRecord create(
        final WorldMapObjectTypeSingleTiled type,
        final String description,
        final int[] originalArgbData,
        final int[] editedArgbData,
        final Map<String, Object> data
    ) {
        if (!isCreatable(type)) {
            final String tileType = type.getTileType() == null ? "an untyped" : "a " + type.getTileType().getLabel();
            throw new IllegalArgumentException(
                "A " + type.getLabel() + " is stored as " + tileType
                    + " tile, which cannot be a world map object: a world map object goes on any layer but Background."
            );
        }
        final TileRecord tileRecord = tileService.createCustomTile(
            type.getTileType(),
            description,
            originalArgbData,
            editedArgbData,
            WORLD_MAP
        );
        final WorldMapObjectRecord record = WorldMapObjectRecord.builder()
            .id(tileRecord.getId())
            .type(type.name())
            .description(description)
            .data(data == null || data.isEmpty() ? null : data)
            .build();
        worldMapObjectService.upsert(record);
        tileService.findById(tileRecord.getId()).ifPresent(tilePalettes::addTile);
        log.info("Created world map object: id={}, type={}, description={}", record.getId(), type, description);
        return record;
    }

    private boolean isCreatable(final WorldMapObjectTypeSingleTiled type) {
        return type.getTileType() != null && type.getTileType().canBeWorldMapObject();
    }
}
