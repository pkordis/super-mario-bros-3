package house.x1337.app.smb3.game.map.run;

import house.x1337.app.smb3.enumeration.TileType;
import house.x1337.app.smb3.enumeration.WorldMapLayerType;
import house.x1337.app.smb3.game.map.Level;
import house.x1337.app.smb3.game.map.LevelNumberOverlay;
import house.x1337.app.smb3.game.map.WorldMap;
import house.x1337.app.smb3.game.map.WorldMap.WorldMapLayer;
import house.x1337.app.smb3.model.game.WorldMapDimensions;
import house.x1337.app.smb3.model.game.enemy.EnemyStamp;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.ui.editor.map.tab.WorldMapEditorTab;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static house.x1337.app.smb3.GameConstants.NULL_TILE;
import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.enumeration.LevelAnchor.TILE;
import static house.x1337.app.smb3.enumeration.LevelType.FORTRESS;
import static house.x1337.app.smb3.enumeration.PlayerIdentityType.MARIO;
import static house.x1337.app.smb3.enumeration.PlayerMode.SHRUNK;
import static house.x1337.app.smb3.enumeration.TileType.ENEMY_PART;
import static house.x1337.app.smb3.enumeration.TileType.MAP_FORTRESS;
import static house.x1337.app.smb3.enumeration.TileType.MAP_LEVEL;
import static house.x1337.app.smb3.enumeration.TileType.MAP_PATH;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.PATHS_AND_LEVELS;
import static house.x1337.app.smb3.enumeration.enemy.EnemyType.HAMMER_BRO;
import static house.x1337.app.smb3.enumeration.enemy.EnemyType.N_SPADE;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * The run draws each layer as the editor does: the tiles, the Level numbers over Paths and Levels (a cleared panel's
 * initial instead), and the NPCs.
 */
class WorldMapPictureTest {
    private static final int PANEL = 0xFF000000;
    private static final int PATH = 0xFFC08040;
    private static final int NPC = 0xFF20A020;

    private final WorldMapPicture picture = new WorldMapPicture();
    private final LevelNumberOverlay overlay = new LevelNumberOverlay();

    @Test
    @DisplayName("Paths and Levels shows its tiles and the number of a numbered Level over its panel")
    void theLevelNumberIsDrawnOverItsPanel() {
        // Prepare
        final WorldMapEditorTab mockTab = mock(WorldMapEditorTab.class);
        final WorldMap worldMap = blankMap();
        put(worldMap, 1, 0, MAP_PATH, PATH);
        put(worldMap, 2, 0, MAP_LEVEL, PANEL);
        final Level level = Level.builder().anchor(TILE).cell(of(2, 0)).number(7).levelSceneId("s").build();
        when(mockTab.toWorldMap()).thenReturn(worldMap);
        when(mockTab.getLevels()).thenReturn(List.of(level));
        when(mockTab.findStartTileCells()).thenReturn(List.of(of(0, 0)));
        final WorldMapRun run = new WorldMapRun(mockTab, List.of());

        // Execute
        final BufferedImage image = picture.drawLayer(run, PATHS_AND_LEVELS);

        // Verify
        final BufferedImage seven = overlay.imageOf(7);
        assertThat(image.getRGB(TILE_SPRITE_SIZE + 3, 3)).isEqualTo(PATH);
        assertThat(image.getRGB(0, 0) >>> 24).as("An empty cell stays transparent").isZero();
        for (int y = 0; y < TILE_SPRITE_SIZE; y++) {
            for (int x = 0; x < TILE_SPRITE_SIZE; x++) {
                final int expected = (seven.getRGB(x, y) >>> 24) == 0 ? PANEL : seven.getRGB(x, y);
                assertThat(image.getRGB(2 * TILE_SPRITE_SIZE + x, y)).as("Pixel %d,%d", x, y).isEqualTo(expected);
            }
        }
    }

    @Test
    @DisplayName("A cleared numbered panel shows its clearer's initial once it has flipped, instead of its number")
    void aClearedPanelShowsItsClearersInitial() throws IOException {
        // Prepare
        final WorldMapEditorTab mockTab = mock(WorldMapEditorTab.class);
        final WorldMap worldMap = blankMap();
        put(worldMap, 2, 0, MAP_LEVEL, PANEL);
        final Level level = Level.builder().id("l").anchor(TILE).cell(of(2, 0)).number(7).levelSceneId("s").build();
        when(mockTab.toWorldMap()).thenReturn(worldMap);
        when(mockTab.getLevels()).thenReturn(List.of(level));
        when(mockTab.findStartTileCells()).thenReturn(List.of(of(0, 0)));
        final WorldMapRun run = new WorldMapRun(mockTab, List.of());
        run.enter(level);
        run.returnFromLevel(true, SHRUNK, MARIO);
        final BufferedImage whileFlipping = picture.drawLayer(run, PATHS_AND_LEVELS);
        for (int tick = 0; tick < 27; tick++) {
            run.tick(of(0, 0));
        }

        // Execute
        final BufferedImage image = picture.drawLayer(run, PATHS_AND_LEVELS);

        // Verify
        final BufferedImage seven = overlay.imageOf(7);
        final BufferedImage initial;
        try (InputStream input = getClass().getClassLoader().getResourceAsStream("sprites/map/level/cleared/m.png")) {
            initial = ImageIO.read(input);
        }
        for (int y = 0; y < TILE_SPRITE_SIZE; y++) {
            for (int x = 0; x < TILE_SPRITE_SIZE; x++) {
                final int number = (seven.getRGB(x, y) >>> 24) == 0 ? PANEL : seven.getRGB(x, y);
                assertThat(whileFlipping.getRGB(2 * TILE_SPRITE_SIZE + x, y)).as("Flipping, %d,%d", x, y)
                    .isEqualTo(number);
                assertThat(image.getRGB(2 * TILE_SPRITE_SIZE + x, y)).as("Flipped, %d,%d", x, y)
                    .isEqualTo(initial.getRGB(x, y));
            }
        }
    }

    @Test
    @DisplayName("A cleared fortress shows its rubble, in the fortress's red, once its puff is gone")
    void aClearedFortressShowsItsRubble() throws IOException {
        // Prepare
        final WorldMapEditorTab mockTab = mock(WorldMapEditorTab.class);
        final WorldMap worldMap = blankMap();
        put(worldMap, 3, 0, MAP_FORTRESS, new Color(183, 41, 19).getRGB());
        final Level level = Level.builder().id("f").anchor(TILE).cell(of(3, 0)).levelSceneId("s").type(FORTRESS).build();
        when(mockTab.toWorldMap()).thenReturn(worldMap);
        when(mockTab.getLevels()).thenReturn(List.of(level));
        when(mockTab.findStartTileCells()).thenReturn(List.of(of(0, 0)));
        final WorldMapRun run = new WorldMapRun(mockTab, List.of());
        run.enter(level);
        run.returnFromLevel(true, SHRUNK, MARIO);
        for (int tick = 0; tick < 39; tick++) {
            run.tick(of(0, 0));
        }

        // Execute
        final BufferedImage image = picture.drawLayer(run, PATHS_AND_LEVELS);

        // Verify
        final BufferedImage rubble;
        try (InputStream input = getClass().getClassLoader()
            .getResourceAsStream("sprites/map/level/cleared/red/rubble.png")) {
            rubble = ImageIO.read(input);
        }
        for (int y = 0; y < TILE_SPRITE_SIZE; y++) {
            for (int x = 0; x < TILE_SPRITE_SIZE; x++) {
                assertThat(image.getRGB(3 * TILE_SPRITE_SIZE + x, y)).as("%d,%d", x, y).isEqualTo(rubble.getRGB(x, y));
            }
        }
    }

    @Test
    @DisplayName("The NPCs that never move are drawn on their cells, and the brothers are not")
    void theNpcsAreDrawnOnTheirCells() {
        // Prepare
        final WorldMapEditorTab mockTab = mock(WorldMapEditorTab.class);
        final EnemyStamp stamp = EnemyStamp.builder()
            .id("spade")
            .enemyType(N_SPADE)
            .tiles(new Tile[][] {{tile(ENEMY_PART, NPC)}})
            .renderingStarter(of(0, 0))
            .build();
        final WorldMapNpc npc = new WorldMapNpc(stamp.placedAt(of(3, 1)), stamp);
        final EnemyStamp brotherStamp = EnemyStamp.builder()
            .id("hammer")
            .enemyType(HAMMER_BRO)
            .tiles(new Tile[][] {{tile(ENEMY_PART, NPC)}})
            .renderingStarter(of(0, 0))
            .build();
        final WorldMapNpc brother = new WorldMapNpc(brotherStamp.placedAt(of(1, 1)), brotherStamp);
        when(mockTab.toWorldMap()).thenReturn(blankMap());
        when(mockTab.getLevels()).thenReturn(List.of());
        when(mockTab.findStartTileCells()).thenReturn(List.of(of(0, 0)));
        final WorldMapRun run = new WorldMapRun(mockTab, List.of(npc, brother));

        // Execute
        final BufferedImage image = picture.drawNonPlayableCharacters(run);

        // Verify
        assertThat(image.getRGB(3 * TILE_SPRITE_SIZE, TILE_SPRITE_SIZE)).isEqualTo(NPC);
        assertThat(image.getRGB(4 * TILE_SPRITE_SIZE - 1, 2 * TILE_SPRITE_SIZE - 1)).isEqualTo(NPC);
        assertThat(image.getRGB(2 * TILE_SPRITE_SIZE, TILE_SPRITE_SIZE) >>> 24).isZero();
        assertThat(image.getRGB(TILE_SPRITE_SIZE, TILE_SPRITE_SIZE) >>> 24).as("The brother").isZero();
    }

    private void put(final WorldMap worldMap, final int column, final int row, final TileType type, final int argb) {
        worldMap.getLayer(PATHS_AND_LEVELS).getTiles()[row][column] = tile(type, argb);
    }

    private Tile tile(final TileType type, final int argb) {
        final int[] pixels = new int[TILE_SPRITE_SIZE * TILE_SPRITE_SIZE];
        Arrays.fill(pixels, argb);
        return Tile.builder().id(argb).type(type).argbData(pixels).build();
    }

    private WorldMap blankMap() {
        final Map<WorldMapLayerType, WorldMapLayer> layers = new EnumMap<>(WorldMapLayerType.class);
        for (final WorldMapLayerType type : WorldMapLayerType.values()) {
            final Tile[][] tiles = new Tile[2][4];
            for (final Tile[] row : tiles) {
                Arrays.fill(row, NULL_TILE);
            }
            layers.put(type, WorldMapLayer.builder().type(type).visible(true).tiles(tiles).build());
        }
        return WorldMap.builder().dimensions(new WorldMapDimensions(4, 2)).layers(layers).build();
    }
}
