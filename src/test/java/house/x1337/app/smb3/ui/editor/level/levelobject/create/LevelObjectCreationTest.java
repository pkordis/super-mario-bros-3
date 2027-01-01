package house.x1337.app.smb3.ui.editor.level.levelobject.create;

import house.x1337.app.smb3.model.game.ColorVariant;
import house.x1337.app.smb3.model.repository.LevelObjectRecord;
import house.x1337.app.smb3.model.repository.TileRecord;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.service.InventoryItemService;
import house.x1337.app.smb3.service.LevelObjectService;
import house.x1337.app.smb3.service.TileService;
import house.x1337.app.smb3.ui.editor.level.tile.palette.TilePalettes;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static house.x1337.app.smb3.enumeration.TileType.OBJECT_INTERACTIVE_SINGLE;
import static house.x1337.app.smb3.enumeration.ItemType.SUPER_LEAF;
import static house.x1337.app.smb3.enumeration.ItemType.SUPER_MUSHROOM;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.inOrder;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Creating a custom level object stores an interactive level scene tile and the object with the tile's id, and shows
 * the tile in the Tiles palette at once.
 */
class LevelObjectCreationTest {
    private static final int TILE_ID = 4242;

    private final TileService tileService = mock(TileService.class);
    private final LevelObjectService levelObjectService = mock(LevelObjectService.class);
    private final TilePalettes tilePalettes = mock(TilePalettes.class);
    private final InventoryItemService inventoryItemService = mock(InventoryItemService.class);
    private final LevelObjectCreation creation = new LevelObjectCreation(
        tileService,
        levelObjectService,
        tilePalettes,
        inventoryItemService
    );

    @Test
    @DisplayName("The new object's tile is stored, the object gets its id, and the tile appears in the palette")
    void theNewTileAppearsInThePalette() {
        // Prepare
        final int[] original = pixels(1);
        final int[] edited = pixels(2);
        final Tile tile = Tile.builder().id(TILE_ID).build();
        when(tileService.createCustomTile(OBJECT_INTERACTIVE_SINGLE, "Wood", original, edited))
            .thenReturn(TileRecord.builder().id(TILE_ID).build());
        when(tileService.findById(TILE_ID)).thenReturn(Optional.of(tile));

        // Execute
        final LevelObjectRecord record = creation.create(
            "WOOD_BLOCK_WITH_REWARD",
            "Wood",
            original,
            edited,
            Map.of("reward", "SUPER_LEAF"),
            ColorVariant.DEFAULT
        );

        // Verify
        assertThat(record.getId()).isEqualTo(TILE_ID);
        assertThat(record.getType()).isEqualTo("WOOD_BLOCK_WITH_REWARD");
        assertThat(record.getDescription()).isEqualTo("Wood");
        assertThat(record.getData()).containsEntry("reward", "SUPER_LEAF");
        final InOrder order = inOrder(levelObjectService, tilePalettes);
        order.verify(levelObjectService).upsert(record);
        order.verify(tilePalettes).addTile(tile);
    }

    @Test
    @DisplayName("The data is stored as given, and the color variant on the record beside it")
    void theDataIsStoredAsGiven() {
        // Prepare
        final int[] tilePixels = pixels(0);
        when(tileService.createCustomTile(OBJECT_INTERACTIVE_SINGLE, null, tilePixels, tilePixels))
            .thenReturn(TileRecord.builder().id(TILE_ID).build());

        // Execute
        final LevelObjectRecord record = creation.create(
            "QUESTION_BLOCK",
            null,
            tilePixels,
            tilePixels,
            Map.of("reward", "COIN"),
            new ColorVariant(2)
        );

        // Verify
        assertThat(record.getData()).containsExactlyEntriesOf(Map.of("reward", "COIN"));
        assertThat(record.colorVariant()).isEqualTo(new ColorVariant(2));
    }

    @Test
    @DisplayName("A treasure box whose reward is not an inventory item is refused, naming the items it may give")
    void aTreasureBoxNeedsAnInventoryItem() {
        // Prepare
        when(inventoryItemService.isOnboarded(SUPER_MUSHROOM)).thenReturn(true);
        when(inventoryItemService.getOnboarded()).thenReturn(List.of(SUPER_MUSHROOM));
        final int[] tilePixels = pixels(0);

        // Execute & Verify
        assertThatThrownBy(() -> creation.create(
            "TREASURE_BOX",
            null,
            tilePixels,
            tilePixels,
            Map.of("reward", SUPER_LEAF.name()),
            ColorVariant.DEFAULT
        ))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("SUPER_MUSHROOM");
        verify(tileService, never()).createCustomTile(any(), any(), any(), any());
    }

    @Test
    @DisplayName("A treasure box giving an inventory item is created")
    void aTreasureBoxWithAnInventoryItemIsCreated() {
        // Prepare
        when(inventoryItemService.isOnboarded(SUPER_MUSHROOM)).thenReturn(true);
        final int[] tilePixels = pixels(0);
        when(tileService.createCustomTile(OBJECT_INTERACTIVE_SINGLE, null, tilePixels, tilePixels))
            .thenReturn(TileRecord.builder().id(TILE_ID).build());

        // Execute
        final LevelObjectRecord record = creation.create(
            "TREASURE_BOX",
            null,
            tilePixels,
            tilePixels,
            Map.of("reward", SUPER_MUSHROOM.name()),
            ColorVariant.DEFAULT
        );

        // Verify
        assertThat(record.getType()).isEqualTo("TREASURE_BOX");
    }

    private int[] pixels(final int value) {
        final int[] pixels = new int[256];
        Arrays.fill(pixels, value);
        return pixels;
    }
}
