package house.x1337.app.smb3.ui.editor.map.object;

import house.x1337.app.smb3.enumeration.TileType;
import house.x1337.app.smb3.enumeration.WorldMapObjectTypeSingleTiled;
import house.x1337.app.smb3.model.repository.TileRecord;
import house.x1337.app.smb3.model.repository.WorldMapObjectRecord;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.service.TileService;
import house.x1337.app.smb3.service.WorldMapObjectService;
import house.x1337.app.smb3.ui.editor.level.tile.palette.TilePalettes;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Map;
import java.util.Optional;

import static house.x1337.app.smb3.enumeration.GameContext.WORLD_MAP;
import static house.x1337.app.smb3.enumeration.TileType.ENEMY_PART;
import static house.x1337.app.smb3.enumeration.TileType.MAP_BUSH_TREE;
import static house.x1337.app.smb3.enumeration.TileType.MAP_LAND;
import static house.x1337.app.smb3.enumeration.TileType.MAP_LOCK_GATE;
import static house.x1337.app.smb3.enumeration.TileType.MAP_PATH;
import static house.x1337.app.smb3.enumeration.TileType.MAP_WATER;
import static house.x1337.app.smb3.enumeration.TileType.SOLID;
import static house.x1337.app.smb3.enumeration.WorldMapObjectTypeSingleTiled.DANCING_BUSH;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Creating a map object stores a world map tile of the type's tile type and the map object with the tile's id; a
 * type whose tile would go on Background is refused.
 */
class WorldMapObjectCreationTest {
    private static final int TILE_ID = 4242;

    private final TileService tileService = mock(TileService.class);
    private final WorldMapObjectService worldMapObjectService = mock(WorldMapObjectService.class);
    private final TilePalettes tilePalettes = mock(TilePalettes.class);
    private final WorldMapObjectCreation creation = new WorldMapObjectCreation(
        tileService,
        worldMapObjectService,
        tilePalettes
    );

    @Test
    @DisplayName("A Dancing Bush is a Bush / Tree world map tile and a map object with the tile's id")
    void createsTheTileAndTheMapObject() {
        // Prepare
        final int[] original = pixels(1);
        final int[] edited = pixels(2);
        final Tile tile = Tile.builder().id(TILE_ID).build();
        when(tileService.createCustomTile(MAP_BUSH_TREE, "Bush", original, edited, WORLD_MAP))
            .thenReturn(TileRecord.builder().id(TILE_ID).build());
        when(tileService.findById(TILE_ID)).thenReturn(Optional.of(tile));

        // Execute
        final WorldMapObjectRecord record = creation.create(DANCING_BUSH, "Bush", original, edited, Map.of("a", "b"));

        // Verify
        assertThat(record.getId()).isEqualTo(TILE_ID);
        assertThat(record.getType()).isEqualTo(DANCING_BUSH.name());
        assertThat(record.getDescription()).isEqualTo("Bush");
        assertThat(record.getData()).containsEntry("a", "b");
        verify(worldMapObjectService).upsert(record);
        verify(tilePalettes).addTile(tile);
    }

    @Test
    @DisplayName("A type whose tile would go on the Background layer is refused before anything is stored")
    void aBackgroundTypeIsRefused() {
        // Prepare
        final WorldMapObjectTypeSingleTiled backgroundType = mock(WorldMapObjectTypeSingleTiled.class);
        when(backgroundType.getTileType()).thenReturn(MAP_LAND);
        when(backgroundType.getLabel()).thenReturn("Wavy Land");

        // Execute & Verify
        assertThatThrownBy(() -> creation.create(backgroundType, null, pixels(1), pixels(1), Map.of()))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Wavy Land")
            .hasMessageContaining("any layer but Background");
        verifyNoInteractions(worldMapObjectService, tilePalettes);
        verify(tileService, never()).createCustomTile(any(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("Every map object type can be created")
    void everyTypeIsCreatable() {
        // Execute & Verify
        assertThat(creation.getCreatableTypes()).containsExactlyInAnyOrder(WorldMapObjectTypeSingleTiled.values());
    }

    @Test
    @DisplayName("Only world map types off the Background layer can be map objects")
    void whichTileTypesCanBeMapObjects() {
        // Execute & Verify
        assertThat(MAP_BUSH_TREE.canBeWorldMapObject()).as("Decorations").isTrue();
        assertThat(MAP_PATH.canBeWorldMapObject()).as("Paths and Levels").isTrue();
        assertThat(MAP_LOCK_GATE.canBeWorldMapObject()).as("Active Map Objects").isTrue();
        assertThat(MAP_LAND.canBeWorldMapObject()).as("Background").isFalse();
        assertThat(MAP_WATER.canBeWorldMapObject()).as("Background").isFalse();
        assertThat(SOLID.canBeWorldMapObject()).as("A level scene type").isFalse();
        assertThat(ENEMY_PART.canBeWorldMapObject()).as("An NPC part").isFalse();
        assertThat(Arrays.stream(WorldMapObjectTypeSingleTiled.values()).map(type -> type.getTileType()))
            .as("Every map object type is stored with a tile type that can be one")
            .allMatch(TileType::canBeWorldMapObject);
    }

    private int[] pixels(final int value) {
        final int[] pixels = new int[256];
        Arrays.fill(pixels, value);
        return pixels;
    }
}
