package house.x1337.app.smb3.ui.editor.level.tile.edit;

import house.x1337.app.smb3.enumeration.TileType;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.service.LevelObjectService;
import house.x1337.app.smb3.service.LevelSceneService;
import house.x1337.app.smb3.service.TileReferenceReplacement;
import house.x1337.app.smb3.service.TileService;
import house.x1337.app.smb3.service.WorldMapService;
import house.x1337.app.smb3.ui.editor.level.tab.LevelSceneTabs;
import house.x1337.app.smb3.ui.editor.level.tile.palette.TilePalettes;
import house.x1337.app.smb3.ui.editor.map.tab.WorldMapTabs;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static house.x1337.app.smb3.enumeration.GameContext.LEVEL_SCENE;
import static house.x1337.app.smb3.enumeration.GameContext.WORLD_MAP;
import static house.x1337.app.smb3.enumeration.TileType.BACKGROUND_COLOR;
import static house.x1337.app.smb3.enumeration.TileType.Category.VIRTUAL;
import static house.x1337.app.smb3.enumeration.TileType.ENEMY_PART;
import static house.x1337.app.smb3.enumeration.TileType.LAVA;
import static house.x1337.app.smb3.enumeration.TileType.MAP_LAND;
import static house.x1337.app.smb3.enumeration.TileType.MAP_WATER;
import static house.x1337.app.smb3.enumeration.TileType.SOLID;
import static house.x1337.app.smb3.enumeration.TileType.WATER;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Copy as New Type...: the types offered, and what a picked type or a cancel does. */
class TileEditingCopyTest {
    private final TileService tileService = mock(TileService.class);
    private final TilePalettes tilePalettes = mock(TilePalettes.class);
    private final TileWindows tileWindows = mock(TileWindows.class);
    private final TileEditing tileEditing = new TileEditing(
        tileService,
        mock(LevelObjectService.class),
        mock(LevelSceneService.class),
        mock(LevelSceneTabs.class),
        tilePalettes,
        tileWindows,
        mock(WorldMapTabs.class),
        mock(WorldMapService.class),
        mock(TileReferenceReplacement.class)
    );
    private final Tile sky = Tile.builder().id(1100).context(LEVEL_SCENE).type(BACKGROUND_COLOR).build();

    @Test
    @DisplayName("The types offered are the context's, by label, but the source's own and the ones already taken")
    void theTypesOffered() {
        // Prepare
        when(tileService.getTypesTakenBySamePixels(sky)).thenReturn(Set.of(LAVA));
        final Tile land = Tile.builder().id(2100).context(WORLD_MAP).type(MAP_LAND).build();

        // Execute
        final List<TileType> types = tileEditing.typesToCopyAs(sky);
        final List<TileType> mapTypes = tileEditing.typesToCopyAs(land);

        // Verify
        assertThat(types).contains(WATER, SOLID)
            .doesNotContain(BACKGROUND_COLOR, LAVA, ENEMY_PART, MAP_WATER)
            .isSortedAccordingTo((first, second) -> first.getLabel().compareTo(second.getLabel()));
        assertThat(types).as("No virtual type").noneMatch(type -> type.getCategory() == VIRTUAL);
        assertThat(mapTypes).contains(MAP_WATER).doesNotContain(MAP_LAND, WATER);
    }

    @Test
    @DisplayName("A picked type makes the copy and shows it in the palette")
    void aPickedTypeMakesTheCopy() {
        // Prepare
        final Tile copy = Tile.builder().id(1101).context(LEVEL_SCENE).type(WATER).build();
        when(tileWindows.chooseTypeToCopyAs(any(), eq(sky), any())).thenReturn(Optional.of(WATER));
        when(tileService.copyAsType(sky, WATER)).thenReturn(copy);

        // Execute
        final Optional<Tile> made = tileEditing.copyAsNewType(null, sky);

        // Verify
        assertThat(made).contains(copy);
        verify(tilePalettes).showTile(copy);
    }

    @Test
    @DisplayName("Cancelling makes no copy")
    void cancellingMakesNothing() {
        // Prepare
        when(tileWindows.chooseTypeToCopyAs(any(), eq(sky), any())).thenReturn(Optional.empty());

        // Execute
        final Optional<Tile> made = tileEditing.copyAsNewType(null, sky);

        // Verify
        assertThat(made).isEmpty();
        verify(tileService, never()).copyAsType(any(), any());
        verify(tilePalettes, never()).showTile(any());
    }
}
