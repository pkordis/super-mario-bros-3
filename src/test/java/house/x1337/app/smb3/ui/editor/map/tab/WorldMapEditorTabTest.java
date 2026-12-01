package house.x1337.app.smb3.ui.editor.map.tab;

import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.config.enumeration.GameEnumHydrator;
import house.x1337.app.smb3.enumeration.TileType;
import house.x1337.app.smb3.enumeration.WorldMapLayerType;
import house.x1337.app.smb3.game.map.WorldMap;
import house.x1337.app.smb3.model.game.WorldMapDimensions;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.ui.editor.level.service.PaletteSelectionService;
import house.x1337.app.smb3.ui.editor.tab.EditorTabSystem;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.lang.reflect.Field;

import static house.x1337.app.smb3.GameConstants.NULL_TILE;
import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.enumeration.TileType.BUSH;
import static house.x1337.app.smb3.enumeration.TileType.SOLID;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.BACKGROUND;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.PATHS_AND_LEVELS;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

/**
 * A tile paints only on the world map layer its type owns, and only while that layer shows; a right click empties the
 * cell. No world map tile type exists yet, so one test type is made to own the paths layer for the time of a test.
 */
class WorldMapEditorTabTest {
    private static final TileType PATH_TYPE = BUSH;

    private final PaletteSelectionService paletteSelectionService = mock(PaletteSelectionService.class);
    private MockedStatic<StaticBeanFactory> staticBeanFactory;
    private WorldMapEditorTab tab;

    @BeforeEach
    void prepare() throws ReflectiveOperationException {
        staticBeanFactory = mockStatic(StaticBeanFactory.class);
        staticBeanFactory
            .when(() -> StaticBeanFactory.getBean(EditorTabSystem.class))
            .thenReturn(mock(EditorTabSystem.class));
        tab = new WorldMapEditorTab(paletteSelectionService);
        ownWorldMapLayer(PATH_TYPE, PATHS_AND_LEVELS);
    }

    @AfterEach
    void tearDown() {
        staticBeanFactory.close();
        new GameEnumHydrator().hydrate(TileType.class);
    }

    @Test
    @DisplayName("A blank map has the four layers, empty and showing, at the chosen size, Background active")
    void aBlankMapHasEveryLayer() {
        // Execute
        tab.newMap(70, 10);

        // Verify
        assertThat(tab.getDimensions()).isEqualTo(new WorldMapDimensions(70, 10));
        assertThat(tab.getLayersBottomToTop())
            .extracting(WorldMap.WorldMapLayer::getType)
            .containsExactly(WorldMapLayerType.values());
        assertThat(tab.getLayersBottomToTop()).allSatisfy(layer -> {
            assertThat(layer.isVisible()).isTrue();
            assertThat(layer.getTiles()).hasDimensions(10, 70);
            assertThat(layer.getTiles()[9][69]).isSameAs(NULL_TILE);
        });
        assertThat(tab.getActiveLayerType()).isEqualTo(BACKGROUND);
    }

    @Test
    @DisplayName("A tile paints on the layer its type owns")
    void aTilePaintsOnItsLayer() {
        // Prepare
        final Tile path = arm(PATH_TYPE);
        tab.setActiveLayerType(PATHS_AND_LEVELS);

        // Execute
        tab.paintAt(of(3, 2));

        // Verify
        assertThat(tab.getLayer(PATHS_AND_LEVELS).getTiles()[2][3]).isSameAs(path);
    }

    @Test
    @DisplayName("A tile does not paint on a layer its type does not own")
    void aTileDoesNotPaintElsewhere() {
        // Prepare
        arm(PATH_TYPE);
        tab.setActiveLayerType(BACKGROUND);

        // Execute
        tab.paintAt(of(3, 2));

        // Verify
        assertThat(tab.getLayer(BACKGROUND).getTiles()[2][3]).isSameAs(NULL_TILE);
        assertThat(tab.canPaintSelectedTile()).isFalse();
    }

    @Test
    @DisplayName("A level scene tile, which owns no world map layer, paints nowhere on a map")
    void aLevelSceneTilePaintsNowhere() {
        // Prepare
        arm(SOLID);

        // Execute & Verify
        for (final WorldMapLayerType type : WorldMapLayerType.values()) {
            tab.setActiveLayerType(type);
            tab.paintAt(of(0, 0));
            assertThat(tab.getLayer(type).getTiles()[0][0]).as("On %s", type).isSameAs(NULL_TILE);
        }
    }

    @Test
    @DisplayName("Nothing paints on a hidden layer, nor outside the map")
    void hiddenLayersAndOutsideAreLeftAlone() {
        // Prepare
        arm(PATH_TYPE);
        tab.setActiveLayerType(PATHS_AND_LEVELS);
        tab.setLayerVisible(PATHS_AND_LEVELS, false);

        // Execute
        tab.paintAt(of(1, 1));
        tab.setLayerVisible(PATHS_AND_LEVELS, true);
        tab.paintAt(of(64, 0));
        tab.paintAt(of(-1, 0));

        // Verify
        assertThat(tab.getLayer(PATHS_AND_LEVELS).getTiles()[1][1]).isSameAs(NULL_TILE);
    }

    @Test
    @DisplayName("A right click empties the cell of the active layer only")
    void erasingEmptiesTheActiveLayer() {
        // Prepare
        final Tile path = arm(PATH_TYPE);
        tab.setActiveLayerType(PATHS_AND_LEVELS);
        tab.paintAt(of(3, 2));
        tab.getLayer(BACKGROUND).getTiles()[2][3] = path;

        // Execute
        tab.eraseAt(of(3, 2));

        // Verify
        assertThat(tab.getLayer(PATHS_AND_LEVELS).getTiles()[2][3]).isSameAs(NULL_TILE);
        assertThat(tab.getLayer(BACKGROUND).getTiles()[2][3]).isSameAs(path);
    }

    @Test
    @DisplayName("A stored map loads into the tab and comes back out unchanged, under its own id")
    void aStoredMapRoundTrips() {
        // Prepare
        final Tile path = arm(PATH_TYPE);
        tab.setActiveLayerType(PATHS_AND_LEVELS);
        tab.paintAt(of(5, 4));
        final WorldMap stored = tab.toWorldMap();
        stored.setId("world-1");
        stored.setTitle("World 1");

        // Execute
        final WorldMapEditorTab other = new WorldMapEditorTab(paletteSelectionService);
        other.load(stored);
        final WorldMap again = other.toWorldMap();

        // Verify
        assertThat(other.getMapId()).isEqualTo("world-1");
        assertThat(other.resolveTitle()).isEqualTo("World 1");
        assertThat(again.getId()).isEqualTo("world-1");
        assertThat(again.getLayer(PATHS_AND_LEVELS).getTiles()[4][5]).isSameAs(path);
    }

    @Test
    @DisplayName("A tab without a stored title reads Untitled Map")
    void anUntitledMap() {
        // Execute & Verify
        assertThat(tab.resolveTitle()).isEqualTo("Untitled Map");
        tab.setMapTitle("  ");
        assertThat(tab.resolveTitle()).isEqualTo("Untitled Map");
    }

    private Tile arm(final TileType type) {
        final int[] pixels = new int[TILE_SPRITE_SIZE * TILE_SPRITE_SIZE];
        final Tile tile = Tile.builder().id(1042).type(type).argbData(pixels).originalArgbData(pixels).build();
        when(paletteSelectionService.getSelectedTile()).thenReturn(tile);
        return tile;
    }

    private void ownWorldMapLayer(final TileType type, final WorldMapLayerType layer)
        throws ReflectiveOperationException {
        final Field field = TileType.class.getDeclaredField("worldMapLayerOwningType");
        field.setAccessible(true);
        field.set(type, layer);
    }
}
