package house.x1337.app.smb3.ui.editor.level.variant;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.model.game.ColorVariant;
import house.x1337.app.smb3.model.game.enemy.EnemyStamp;
import house.x1337.app.smb3.model.game.levelobject.ObjectStamp;
import house.x1337.app.smb3.model.repository.LevelObjectRecord;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.service.EnemyStampService;
import house.x1337.app.smb3.service.ObjectStampService;
import house.x1337.app.smb3.service.TileService;
import house.x1337.app.smb3.ui.editor.level.enemy.palette.EnemyStampPalettes;
import house.x1337.app.smb3.ui.editor.level.levelobject.create.LevelObjectCreation;
import house.x1337.app.smb3.ui.editor.level.levelobject.palette.ObjectsPalettePanel;
import house.x1337.app.smb3.ui.editor.level.tab.LevelSceneTabs;
import house.x1337.app.smb3.ui.editor.level.tile.palette.TilePalettes;
import house.x1337.app.smb3.ui.editor.level.variant.ColorVariantSource.EnemySource;
import house.x1337.app.smb3.ui.editor.level.variant.ColorVariantSource.LevelObjectSource;
import house.x1337.app.smb3.ui.editor.level.variant.ColorVariantSource.ObjectStampSource;
import lombok.RequiredArgsConstructor;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static house.x1337.app.smb3.GameConstants.NULL_TILE;
import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.enumeration.GameContext.LEVEL_SCENE;
import static java.lang.System.currentTimeMillis;

/**
 * Makes a color variant of a stamp: a new stamp of the same type and mode, drawn with the edited pixels as new tiles,
 * holding the variant picked and the rest of the source stamp's record. The source stays as it is. Also saves the edits
 * of an object stamp on the stamp itself. See kb/color-variants.md, "Create Variant" and "Edit Object".
 */
@Singleton
@RequiredArgsConstructor
public class ColorVariantCreation {
    private final TileService tileService;
    private final EnemyStampService enemyStampService;
    private final ObjectStampService objectStampService;
    private final LevelObjectCreation levelObjectCreation;
    private final EnemyStampPalettes enemyStampPalettes;
    private final ObjectsPalettePanel objectsPalettePanel;
    private final TilePalettes tilePalettes;
    private final LevelSceneTabs levelSceneTabs;

    /** @return the stamp's pixels as one picture, row by row; an empty part is transparent */
    public int[] pixelsOf(final ColorVariantSource source) {
        final Tile[][] tiles = source.tiles();
        final int width = tiles[0].length * TILE_SPRITE_SIZE;
        final int[] pixels = new int[tiles.length * TILE_SPRITE_SIZE * width];
        for (int row = 0; row < tiles.length; row++) {
            for (int column = 0; column < tiles[row].length; column++) {
                final int[] part = isPart(tiles[row][column]) ? tiles[row][column].getDisplayArgbData() : null;
                if (part == null) {
                    continue;
                }
                for (int line = 0; line < TILE_SPRITE_SIZE; line++) {
                    System.arraycopy(
                        part,
                        line * TILE_SPRITE_SIZE,
                        pixels,
                        (row * TILE_SPRITE_SIZE + line) * width + column * TILE_SPRITE_SIZE,
                        TILE_SPRITE_SIZE
                    );
                }
            }
        }
        return pixels;
    }

    /**
     * @param pixels the stamp's pixels as edited, laid out as {@link #pixelsOf(ColorVariantSource)} gives them
     * @return the name of the new stamp
     * @throws IllegalArgumentException when a single-tiled object's new tile is refused, e.g. for unchanged pixels
     */
    public String create(
        final ColorVariantSource source,
        final int[] pixels,
        final ColorVariant variant
    ) {
        return switch (source) {
            case EnemySource enemy -> createEnemy(enemy.stamp(), pixels, variant);
            case ObjectStampSource object -> createObjectStamp(object.stamp(), pixels, variant);
            case LevelObjectSource levelObject -> createLevelObject(levelObject.record(), pixels, variant);
        };
    }

    /**
     * Stores the edited pixels and variant on the object stamp itself, under its id, so every placement of it shows
     * them. The tiles it had are left as they are, as other stamps or cells may share them.
     *
     * @param pixels the stamp's pixels as edited, laid out as {@link #pixelsOf(ColorVariantSource)} gives them
     * @return whether anything changed; nothing is stored when neither the pixels nor the variant did
     */
    public boolean edit(
        final ObjectStampSource source,
        final int[] pixels,
        final ColorVariant variant
    ) {
        final ObjectStamp edited = source.stamp();
        if (variant.equals(edited.colorVariant()) && Arrays.equals(pixels, pixelsOf(source))) {
            return false;
        }
        final int[] tileIds = partTilesOf(edited.getTiles(), pixels, edited.getDescription());
        final ObjectStamp stamp = ObjectStamp.builder()
            .id(edited.getId())
            .description(edited.getDescription())
            .objectType(edited.getObjectType())
            .tiles(objectStampService.toTileGrid(tileIds, edited.getRows(), edited.getColumns()))
            .renderingStarter(edited.getRenderingStarter())
            .updatedAt(currentTimeMillis())
            .data(dataOf(edited.getData(), variant))
            .build();
        objectStampService.upsert(stamp);
        objectsPalettePanel.addStamp(stamp);
        levelSceneTabs.getLevelSceneTabs().forEach(tab -> tab.getLevelSceneEditorGrid().repaint());
        return true;
    }

    private String createEnemy(
        final EnemyStamp source,
        final int[] pixels,
        final ColorVariant variant
    ) {
        final int[] tileIds = partTilesOf(source.getTiles(), pixels, source.getDescription());
        final EnemyStamp stamp = EnemyStamp.builder()
            .id(UUID.randomUUID().toString())
            .description(source.getDescription())
            .enemyType(source.getEnemyType())
            .tiles(enemyStampService.toTileGrid(tileIds, source.getRows(), source.getColumns()))
            .renderingStarter(source.getRenderingStarter())
            .updatedAt(currentTimeMillis())
            .data(dataOf(source.getData(), variant))
            .build();
        enemyStampService.upsert(stamp);
        enemyStampPalettes.addEnemy(stamp);
        return stamp.getName();
    }

    private String createObjectStamp(
        final ObjectStamp source,
        final int[] pixels,
        final ColorVariant variant
    ) {
        final int[] tileIds = partTilesOf(source.getTiles(), pixels, source.getDescription());
        final ObjectStamp stamp = ObjectStamp.builder()
            .id(UUID.randomUUID().toString())
            .description(source.getDescription())
            .objectType(source.getObjectType())
            .tiles(objectStampService.toTileGrid(tileIds, source.getRows(), source.getColumns()))
            .renderingStarter(source.getRenderingStarter())
            .updatedAt(currentTimeMillis())
            .data(dataOf(source.getData(), variant))
            .build();
        objectStampService.upsert(stamp);
        objectsPalettePanel.addStamp(stamp);
        return stamp.getName();
    }

    private String createLevelObject(
        final LevelObjectRecord source,
        final int[] pixels,
        final ColorVariant variant
    ) {
        final LevelObjectRecord record = levelObjectCreation.create(
            source.getType(),
            source.getDescription(),
            pixels,
            pixels,
            source.getData() == null ? new HashMap<>() : new HashMap<>(source.getData()),
            variant
        );
        return new LevelObjectSource(record, null).name() + " #" + record.getId();
    }

    /** Makes the edited parts into tiles, reusing a tile that has a part's pixels already; empty parts stay empty. */
    private int[] partTilesOf(
        final Tile[][] tiles,
        final int[] pixels,
        final String description
    ) {
        final int width = tiles[0].length * TILE_SPRITE_SIZE;
        final List<int[]> parts = new ArrayList<>();
        final List<Integer> partCells = new ArrayList<>();
        for (int row = 0; row < tiles.length; row++) {
            for (int column = 0; column < tiles[row].length; column++) {
                if (isPart(tiles[row][column])) {
                    parts.add(partAt(pixels, width, row, column));
                    partCells.add(row * tiles[row].length + column);
                }
            }
        }
        final int[] partIds = tileService.createEnemyPartTiles(parts, description, LEVEL_SCENE);
        final int[] tileIds = new int[tiles.length * tiles[0].length];
        Arrays.fill(tileIds, NULL_TILE.getId());
        for (int index = 0; index < partIds.length; index++) {
            tileIds[partCells.get(index)] = partIds[index];
            tileService.findById(partIds[index]).ifPresent(tilePalettes::addTile);
        }
        return tileIds;
    }

    private int[] partAt(
        final int[] pixels,
        final int width,
        final int row,
        final int column
    ) {
        final int[] part = new int[TILE_SPRITE_SIZE * TILE_SPRITE_SIZE];
        for (int line = 0; line < TILE_SPRITE_SIZE; line++) {
            System.arraycopy(
                pixels,
                (row * TILE_SPRITE_SIZE + line) * width + column * TILE_SPRITE_SIZE,
                part,
                line * TILE_SPRITE_SIZE,
                TILE_SPRITE_SIZE
            );
        }
        return part;
    }

    private Map<String, Object> dataOf(
        final Map<String, Object> source,
        final ColorVariant variant
    ) {
        final Map<String, Object> data = source == null ? new HashMap<>() : new HashMap<>(source);
        variant.writeTo(data);
        return data;
    }

    private boolean isPart(final Tile tile) {
        return tile != null && tile != NULL_TILE && tile.getId() != NULL_TILE.getId()
            && tile.getDisplayArgbData() != null;
    }
}
