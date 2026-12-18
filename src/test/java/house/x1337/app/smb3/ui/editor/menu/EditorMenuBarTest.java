package house.x1337.app.smb3.ui.editor.menu;

import house.x1337.app.smb3.app.ApplicationTerminator;
import house.x1337.app.smb3.service.GameSettingsService;
import house.x1337.app.smb3.service.TileService;
import house.x1337.app.smb3.ui.editor.level.menu.LevelMenu;
import house.x1337.app.smb3.ui.editor.level.menu.LevelObjectsMenu;
import house.x1337.app.smb3.ui.editor.level.menu.LevelSceneMenu;
import house.x1337.app.smb3.ui.editor.level.tile.edit.TileWindows;
import house.x1337.app.smb3.ui.editor.map.menu.BrowseWorldMapsMenuItem;
import house.x1337.app.smb3.ui.editor.map.menu.ImportFromPngWorldMapMenuItem;
import house.x1337.app.smb3.ui.editor.map.menu.ImportInventoryItemMenuItem;
import house.x1337.app.smb3.ui.editor.map.menu.ClearWorldMapMenuItem;
import house.x1337.app.smb3.ui.editor.map.menu.CreateCustomWorldMapObjectMenuItem;
import house.x1337.app.smb3.ui.editor.map.menu.NewWorldMapMenuItem;
import house.x1337.app.smb3.ui.editor.map.menu.SetWorldMapSizeMenuItem;
import house.x1337.app.smb3.ui.editor.map.menu.TestWorldMapMenuItem;
import house.x1337.app.smb3.ui.editor.map.menu.WorldMapActiveLayerMenu;
import house.x1337.app.smb3.ui.editor.map.menu.WorldMapLayerVisibilityMenu;
import house.x1337.app.smb3.ui.editor.map.menu.WorldMapMenu;
import house.x1337.app.smb3.ui.editor.map.menu.WorldMapLevelsMenuItem;
import house.x1337.app.smb3.ui.editor.map.menu.WorldMapNpcsMenu;
import house.x1337.app.smb3.ui.editor.menu.file.ExitMenuItem;
import house.x1337.app.smb3.ui.editor.menu.file.SettingsMenuItem;
import house.x1337.app.smb3.ui.editor.menu.tile.HandleUnresolvedTilesMenuItem;
import house.x1337.app.smb3.ui.editor.tab.EditorTabSystem;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class EditorMenuBarTest {
    @Test
    @DisplayName("The menu bar holds File, Tiles, Level and Map, in that order, and Tiles holds Handle Unresolved")
    void fileTilesLevel() {
        // Prepare
        final EditorTabSystem editorTabSystem = mock(EditorTabSystem.class);
        when(editorTabSystem.getActiveTab()).thenReturn(Optional.empty());
        final FileMenu fileMenu = new FileMenu(
            editorTabSystem,
            List.of(),
            new SettingsMenuItem(mock(GameSettingsService.class)),
            new ExitMenuItem(mock(ApplicationTerminator.class))
        );
        fileMenu.init();
        final HandleUnresolvedTilesMenuItem handleUnresolved = new HandleUnresolvedTilesMenuItem(
            mock(TileService.class),
            mock(TileWindows.class)
        );
        final TilesMenu tilesMenu = new TilesMenu(handleUnresolved);
        tilesMenu.init();
        final LevelMenu levelMenu = new LevelMenu(mock(LevelSceneMenu.class), mock(LevelObjectsMenu.class));
        final WorldMapMenu worldMapMenu = new WorldMapMenu(
            mock(NewWorldMapMenuItem.class),
            mock(BrowseWorldMapsMenuItem.class),
            mock(ImportFromPngWorldMapMenuItem.class),
            mock(ClearWorldMapMenuItem.class),
            mock(SetWorldMapSizeMenuItem.class),
            mock(WorldMapActiveLayerMenu.class),
            mock(WorldMapLayerVisibilityMenu.class),
            mock(WorldMapNpcsMenu.class),
            mock(CreateCustomWorldMapObjectMenuItem.class),
            mock(ImportInventoryItemMenuItem.class),
            mock(WorldMapLevelsMenuItem.class),
            mock(TestWorldMapMenuItem.class)
        );
        final EditorMenuBar menuBar = new EditorMenuBar(fileMenu, tilesMenu, levelMenu, worldMapMenu);

        // Execute
        menuBar.init();

        // Verify
        assertThat(menuBar.getMenuCount()).isEqualTo(4);
        assertThat(menuBar.getMenu(0)).isSameAs(fileMenu);
        assertThat(menuBar.getMenu(0).getText()).isEqualTo("File");
        assertThat(menuBar.getMenu(1)).isSameAs(tilesMenu);
        assertThat(menuBar.getMenu(1).getText()).isEqualTo("Tiles");
        assertThat(menuBar.getMenu(1).getItemCount()).isEqualTo(1);
        assertThat(menuBar.getMenu(1).getItem(0)).isSameAs(handleUnresolved);
        assertThat(menuBar.getMenu(2)).isSameAs(levelMenu);
        assertThat(menuBar.getMenu(3)).isSameAs(worldMapMenu);
    }
}
