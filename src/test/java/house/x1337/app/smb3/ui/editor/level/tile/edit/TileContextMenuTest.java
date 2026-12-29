package house.x1337.app.smb3.ui.editor.level.tile.edit;

import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.model.repository.LevelObjectRecord;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.service.LevelObjectService;
import house.x1337.app.smb3.ui.editor.level.variant.ColorVariantSource.LevelObjectSource;
import house.x1337.app.smb3.ui.editor.level.variant.ColorVariantWindows;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.event.PopupMenuEvent;
import javax.swing.event.PopupMenuListener;
import java.util.Optional;

import static house.x1337.app.smb3.enumeration.GameContext.WORLD_MAP;
import static house.x1337.app.smb3.enumeration.TileType.MAP_PATH;
import static house.x1337.app.smb3.enumeration.TileType.OBJECT_INTERACTIVE_SINGLE;
import static house.x1337.app.smb3.enumeration.TileType.SOLID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TileContextMenuTest {
    private final TileWindows tileWindows = mock(TileWindows.class);
    private final TileReplacementPicker picker = mock(TileReplacementPicker.class);
    private final TileStampCreation tileStampCreation = mock(TileStampCreation.class);
    private final TileContextMenu tileContextMenu = new TileContextMenu(tileWindows, picker, tileStampCreation);
    private final Tile tile = Tile.builder().id(1001).type(SOLID).build();

    @Test
    @DisplayName("A palette tile's menu holds Edit, which opens the edit window for that tile, then Replace With...")
    void editOpensTheEditWindow() {
        // Prepare
        final JPopupMenu menu = tileContextMenu.forTile(tile);

        // Execute
        final JMenuItem edit = (JMenuItem) menu.getComponent(0);
        edit.doClick();

        // Verify
        assertThat(menu.getComponentCount())
            .as("Edit, Replace With..., Copy as New Type..., a separator and the two stamps")
            .isEqualTo(6);
        assertThat(edit.getText()).isEqualTo("Edit");
        assertThat(((JMenuItem) menu.getComponent(1)).getText()).isEqualTo("Replace With...");
        assertThat(((JMenuItem) menu.getComponent(2)).getText()).isEqualTo("Copy as New Type...");
        verify(tileWindows).openEditor(tile);
    }

    @Test
    @DisplayName("A level object tile also offers Create Variant... of the level object it stands for")
    void aLevelObjectTileOffersCreateVariant() {
        // Prepare
        final Tile blockTile = Tile.builder().id(1037).type(OBJECT_INTERACTIVE_SINGLE).build();
        final LevelObjectRecord record = LevelObjectRecord.builder().id(1037).type("QUESTION_BLOCK").build();
        final LevelObjectService levelObjectService = mock(LevelObjectService.class);
        when(levelObjectService.findByTile(blockTile)).thenReturn(Optional.of(record));
        final ColorVariantWindows windows = mock(ColorVariantWindows.class);
        final JPopupMenu menu = tileContextMenu.forTile(blockTile);

        // Execute
        final JMenuItem createVariant = (JMenuItem) menu.getComponent(6);
        try (MockedStatic<StaticBeanFactory> beans = mockStatic(StaticBeanFactory.class)) {
            beans.when(() -> StaticBeanFactory.getBean(LevelObjectService.class)).thenReturn(levelObjectService);
            beans.when(() -> StaticBeanFactory.getBean(ColorVariantWindows.class)).thenReturn(windows);
            createVariant.doClick();
        }

        // Verify
        assertThat(createVariant.getText()).isEqualTo(TileContextMenu.CREATE_VARIANT);
        verify(windows).openCreation(new LevelObjectSource(record, blockTile));
    }

    @Test
    @DisplayName("A level scene tile offers an enemy or an object made from it; a world map tile an NPC")
    void theStampsMadeFromATile() {
        // Prepare
        final Tile mapTile = Tile.builder().id(2001).type(MAP_PATH).context(WORLD_MAP).build();
        final JPopupMenu levelMenu = tileContextMenu.forTile(tile);
        final JPopupMenu mapMenu = tileContextMenu.forTile(mapTile);

        // Execute
        ((JMenuItem) levelMenu.getComponent(4)).doClick();
        ((JMenuItem) levelMenu.getComponent(5)).doClick();
        ((JMenuItem) mapMenu.getComponent(4)).doClick();

        // Verify
        assertThat(((JMenuItem) levelMenu.getComponent(4)).getText()).isEqualTo("Create Enemy from Tile...");
        assertThat(((JMenuItem) levelMenu.getComponent(5)).getText()).isEqualTo("Create Object from Tile...");
        assertThat(mapMenu.getComponentCount()).isEqualTo(5);
        assertThat(((JMenuItem) mapMenu.getComponent(4)).getText()).isEqualTo("Create NPC from Tile...");
        verify(tileStampCreation).createEnemyFrom(tile);
        verify(tileStampCreation).createObjectFrom(tile);
        verify(tileStampCreation).createEnemyFrom(mapTile);
    }

    @Test
    @DisplayName("Replace With... arms the picker with the tile")
    void replaceWithArmsThePicker() {
        // Prepare
        final JPopupMenu menu = tileContextMenu.forTile(tile);

        // Execute
        ((JMenuItem) menu.getComponent(1)).doClick();

        // Verify
        verify(picker).arm(tile);
    }

    @Test
    @DisplayName("A right click while the picker waits gives up instead of opening the menu")
    void aRightClickWhileArmedGivesUp() {
        // Prepare
        final JPopupMenu menu = tileContextMenu.forTile(tile);
        when(picker.isArmed()).thenReturn(true);

        // Execute
        for (final PopupMenuListener listener : menu.getPopupMenuListeners()) {
            listener.popupMenuWillBecomeVisible(new PopupMenuEvent(menu));
        }

        // Verify
        verify(picker).cancel();
    }

    @Test
    @DisplayName("Without a replacement waiting, the menu opens as usual")
    void theMenuOpensWhenNothingWaits() {
        // Prepare
        final JPopupMenu menu = tileContextMenu.forTile(tile);

        // Execute
        for (final PopupMenuListener listener : menu.getPopupMenuListeners()) {
            listener.popupMenuWillBecomeVisible(new PopupMenuEvent(menu));
        }

        // Verify
        verify(picker, never()).cancel();
    }
}
