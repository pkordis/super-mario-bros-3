package house.x1337.app.smb3.ui.editor.level.tile.edit;

import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.ui.editor.level.service.PaletteSelectionService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import static house.x1337.app.smb3.enumeration.GameContext.LEVEL_SCENE;
import static house.x1337.app.smb3.enumeration.TileType.SOLID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

/** Armed with a tile, the picker takes the next palette tile as its replacement, or gives up. */
class TileReplacementPickerTest {
    private final PaletteSelectionService paletteSelectionService = mock(PaletteSelectionService.class);
    private final TileEditing tileEditing = mock(TileEditing.class);
    private final TileReplacementPicker picker = new TileReplacementPicker(paletteSelectionService);
    private final Tile source = Tile.builder().id(1100).context(LEVEL_SCENE).type(SOLID).build();
    private final Tile target = Tile.builder().id(1200).context(LEVEL_SCENE).type(SOLID).build();

    private MockedStatic<StaticBeanFactory> staticBeanFactory;

    @BeforeEach
    void prepare() {
        staticBeanFactory = mockStatic(StaticBeanFactory.class);
        staticBeanFactory.when(() -> StaticBeanFactory.getBean(TileEditing.class)).thenReturn(tileEditing);
    }

    @AfterEach
    void tearDown() {
        picker.cancel();
        staticBeanFactory.close();
    }

    @Test
    @DisplayName("Arming releases the palette's armed tile, and the next tile picked replaces the armed one")
    void thePickedTileReplacesTheArmedOne() {
        // Prepare
        picker.arm(source);
        final boolean armed = picker.isArmed();

        // Execute
        final boolean taken = picker.pick(null, target);

        // Verify
        assertThat(armed).isTrue();
        assertThat(taken).isTrue();
        assertThat(picker.isArmed()).isFalse();
        verify(paletteSelectionService).clearSelection();
        verify(tileEditing).replaceWith(null, source, target);
    }

    @Test
    @DisplayName("Picking the armed tile itself only gives up")
    void pickingTheSameTileGivesUp() {
        // Prepare
        picker.arm(source);

        // Execute
        final boolean taken = picker.pick(null, source);

        // Verify
        assertThat(taken).isTrue();
        assertThat(picker.isArmed()).isFalse();
        verify(tileEditing, never()).replaceWith(any(), any(), any());
    }

    @Test
    @DisplayName("Given up, a click is no longer the picker's")
    void aCancelledPickerTakesNoClick() {
        // Prepare
        picker.arm(source);
        picker.cancel();

        // Execute
        final boolean taken = picker.pick(null, target);

        // Verify
        assertThat(taken).isFalse();
        verify(tileEditing, never()).replaceWith(any(), any(), any());
    }
}
