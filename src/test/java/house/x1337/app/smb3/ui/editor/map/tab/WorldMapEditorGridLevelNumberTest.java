package house.x1337.app.smb3.ui.editor.map.tab;

import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.enumeration.TileType;
import house.x1337.app.smb3.game.map.Level;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.ui.editor.level.service.PaletteSelectionService;
import house.x1337.app.smb3.ui.editor.tab.EditorTabSystem;
import house.x1337.app.smb3.util.factory.WorldMapImportRouter;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.Arrays;

import static house.x1337.app.smb3.GameConstants.TILE_SCALE;
import static house.x1337.app.smb3.GameConstants.TILE_SIZE;
import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.enumeration.LevelAnchor.NPC;
import static house.x1337.app.smb3.enumeration.LevelAnchor.TILE;
import static house.x1337.app.smb3.enumeration.TileType.MAP_CASTLE;
import static house.x1337.app.smb3.enumeration.TileType.MAP_LEVEL;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.PATHS_AND_LEVELS;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static java.awt.image.BufferedImage.TYPE_INT_ARGB;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;

/** The grid draws a Level's number over its numbered level tile, and nothing over any other tile. */
class WorldMapEditorGridLevelNumberTest {
    private static final int RED = Color.RED.getRGB();
    private static final int WHITE = Color.WHITE.getRGB();

    private MockedStatic<StaticBeanFactory> staticBeanFactory;
    private WorldMapEditorTab tab;

    @BeforeEach
    void prepare() {
        staticBeanFactory = mockStatic(StaticBeanFactory.class);
        staticBeanFactory
            .when(() -> StaticBeanFactory.getBean(EditorTabSystem.class))
            .thenReturn(mock(EditorTabSystem.class));
        tab = new WorldMapEditorTab(new PaletteSelectionService(), new WorldMapImportRouter());
    }

    @AfterEach
    void tearDown() {
        tab.getGrid().dispose();
        staticBeanFactory.close();
    }

    @Test
    @DisplayName("A numbered level tile with Level 1 shows the 1 in white over the tile")
    void theNumberIsDrawn() {
        // Prepare
        placeTile(MAP_LEVEL);
        tab.putLevel(Level.builder().anchor(TILE).cell(of(0, 0)).number(1).build());

        // Execute
        final BufferedImage drawn = paintGrid();

        // Verify
        assertThat(pixelAt(drawn, 11, 8)).as("The top of the 1").isEqualTo(WHITE);
        assertThat(pixelAt(drawn, 2, 2)).as("The tile elsewhere").isEqualTo(RED);
    }

    @Test
    @DisplayName("No number shows over another level tile, nor for a Level on an NPC")
    void noNumberElsewhere() {
        // Prepare
        placeTile(MAP_CASTLE);
        tab.putLevel(Level.builder().anchor(TILE).cell(of(0, 0)).number(0).build());
        tab.putLevel(Level.builder().anchor(NPC).cell(of(0, 0)).number(0).build());

        // Execute
        final BufferedImage drawn = paintGrid();

        // Verify
        assertThat(pixelAt(drawn, 11, 8)).isEqualTo(RED);
    }

    private void placeTile(final TileType type) {
        final int[] pixels = new int[TILE_SPRITE_SIZE * TILE_SPRITE_SIZE];
        Arrays.fill(pixels, RED);
        tab.getLayer(PATHS_AND_LEVELS).getTiles()[0][0] = Tile.builder().id(2001).type(type).argbData(pixels).build();
    }

    private BufferedImage paintGrid() {
        final WorldMapEditorGrid grid = tab.getGrid();
        grid.setSize(TILE_SIZE * 2, TILE_SIZE * 2);
        final BufferedImage image = new BufferedImage(TILE_SIZE * 2, TILE_SIZE * 2, TYPE_INT_ARGB);
        final Graphics2D graphics = image.createGraphics();
        graphics.setClip(0, 0, TILE_SIZE * 2, TILE_SIZE * 2);
        grid.paint(graphics);
        graphics.dispose();
        return image;
    }

    /** The middle screen pixel of a tile pixel of cell (0, 0). */
    private int pixelAt(final BufferedImage image, final int x, final int y) {
        return image.getRGB(x * TILE_SCALE + TILE_SCALE / 2, y * TILE_SCALE + TILE_SCALE / 2);
    }
}
