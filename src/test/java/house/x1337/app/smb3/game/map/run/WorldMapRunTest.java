package house.x1337.app.smb3.game.map.run;

import house.x1337.app.smb3.enumeration.TileType;
import house.x1337.app.smb3.enumeration.WorldMapLayerType;
import house.x1337.app.smb3.game.map.Level;
import house.x1337.app.smb3.game.map.WorldMap;
import house.x1337.app.smb3.game.map.WorldMap.WorldMapLayer;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.WorldMapDimensions;
import house.x1337.app.smb3.model.game.enemy.EnemyStamp;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.ui.editor.map.tab.WorldMapEditorTab;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static house.x1337.app.smb3.GameConstants.NULL_TILE;
import static house.x1337.app.smb3.enumeration.LevelAnchor.NPC;
import static house.x1337.app.smb3.enumeration.LevelAnchor.TILE;
import static house.x1337.app.smb3.enumeration.PlayerMode.RACCOON;
import static house.x1337.app.smb3.enumeration.PlayerMode.SHRUNK;
import static house.x1337.app.smb3.enumeration.TileType.ENEMY_PART;
import static house.x1337.app.smb3.enumeration.TileType.MAP_BRIDGE;
import static house.x1337.app.smb3.enumeration.TileType.MAP_LAND;
import static house.x1337.app.smb3.enumeration.TileType.MAP_LEVEL;
import static house.x1337.app.smb3.enumeration.TileType.MAP_LOCK_GATE;
import static house.x1337.app.smb3.enumeration.TileType.MAP_PATH;
import static house.x1337.app.smb3.enumeration.TileType.MAP_START;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.ACTIVE_MAP_OBJECTS;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.BACKGROUND;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.PATHS_AND_LEVELS;
import static house.x1337.app.smb3.enumeration.enemy.EnemyType.HAMMER_BRO;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Paths and bridges can be walked, a lock cannot. A Level is entered on its cell while its tile or NPC is there and it
 * has a scene; an NPC's comes first. A Level holds the player until it is cleared, and a death sends them back small.
 */
class WorldMapRunTest {
    private static final Coordinates LEVEL_CELL = of(4, 2);

    private final WorldMap worldMap = blankMap(8, 5);
    private final List<Level> levels = new ArrayList<>();
    private final List<WorldMapNpc> npcs = new ArrayList<>();
    private final Level tileLevel = Level.builder()
        .id("tile-level")
        .anchor(TILE)
        .cell(LEVEL_CELL)
        .number(1)
        .levelSceneId("scene-1")
        .build();

    @BeforeEach
    void prepare() {
        put(PATHS_AND_LEVELS, of(2, 2), MAP_START);
        put(PATHS_AND_LEVELS, of(3, 2), MAP_PATH);
        put(PATHS_AND_LEVELS, LEVEL_CELL, MAP_LEVEL);
        put(PATHS_AND_LEVELS, of(5, 2), MAP_BRIDGE);
        put(BACKGROUND, of(6, 2), MAP_LAND);
        levels.add(tileLevel);
    }

    @Test
    @DisplayName("Paths and bridges can be walked; a lock over a path, land, a level tile and off the map cannot")
    void whatCanBeWalked() {
        // Prepare
        put(PATHS_AND_LEVELS, of(3, 3), MAP_PATH);
        put(ACTIVE_MAP_OBJECTS, of(3, 3), MAP_LOCK_GATE);
        final WorldMapRun run = run();

        // Execute & Verify
        assertThat(run.isWalkable(of(3, 2))).isTrue();
        assertThat(run.isWalkable(of(5, 2))).isTrue();
        assertThat(run.isWalkable(of(3, 3))).as("Locked").isFalse();
        assertThat(run.isWalkable(of(6, 2))).as("Land").isFalse();
        assertThat(run.isWalkable(LEVEL_CELL)).isFalse();
        assertThat(run.isWalkable(of(-1, 2))).isFalse();
        assertThat(run.isWalkable(of(8, 2))).isFalse();
    }

    @Test
    @DisplayName("The Level of a level tile is found on its cell, and not once the tile is gone")
    void aTileLevelNeedsItsTile() {
        // Prepare
        final WorldMapRun run = run();

        // Execute & Verify
        assertThat(run.findLevelAt(LEVEL_CELL)).contains(tileLevel);
        assertThat(run.findLevelAt(of(3, 2))).isEmpty();
        put(PATHS_AND_LEVELS, LEVEL_CELL, MAP_PATH);
        assertThat(run.findLevelAt(LEVEL_CELL)).as("Painted over").isEmpty();
    }

    @Test
    @DisplayName("A Level without a scene is not entered")
    void aLevelNeedsAScene() {
        // Prepare
        levels.set(0, tileLevel.toBuilder().levelSceneId(null).build());

        // Execute & Verify
        assertThat(run().findLevelAt(LEVEL_CELL)).isEmpty();
        assertThat(run().blocksPassage(LEVEL_CELL)).isFalse();
    }

    @Test
    @DisplayName("An NPC's Level comes before the tile's under it, and needs the NPC")
    void anNpcLevelComesFirst() {
        // Prepare
        final Level npcLevel = Level.builder().id("npc-level").anchor(NPC).cell(LEVEL_CELL).levelSceneId("s").build();
        levels.add(npcLevel);
        final WorldMapRun withoutTheNpc = run();
        npcs.add(npcAt(LEVEL_CELL));

        // Execute
        final WorldMapRun withTheNpc = run();

        // Verify
        assertThat(withTheNpc.findLevelAt(LEVEL_CELL)).contains(npcLevel);
        assertThat(withoutTheNpc.findLevelAt(LEVEL_CELL)).contains(tileLevel);
    }

    @Test
    @DisplayName("A cleared Level lets the player pass and keeps the power-up the level ended with")
    void aClearedLevelLetsThePlayerPass() {
        // Prepare
        final WorldMapRun run = run();
        run.enter(tileLevel);

        // Execute
        run.returnFromLevel(true, RACCOON);

        // Verify
        assertThat(run.isInLevel()).isFalse();
        assertThat(run.blocksPassage(LEVEL_CELL)).isFalse();
        assertThat(run.getMode()).isEqualTo(RACCOON);
        assertThat(run.getWalk().cell()).as("Still on the start").isEqualTo(of(2, 2));
    }

    @Test
    @DisplayName("After a death the Level still holds the player, who comes back small")
    void aDeathLeavesTheLevelBlocking() {
        // Prepare
        final WorldMapRun run = run();
        run.enter(tileLevel);

        // Execute
        run.returnFromLevel(false, RACCOON);

        // Verify
        assertThat(run.blocksPassage(LEVEL_CELL)).isTrue();
        assertThat(run.getMode()).isEqualTo(SHRUNK);
        assertThat(run.isInLevel()).isFalse();
    }

    private WorldMapRun run() {
        final WorldMapEditorTab mockTab = mock(WorldMapEditorTab.class);
        when(mockTab.toWorldMap()).thenReturn(worldMap);
        when(mockTab.getLevels()).thenReturn(levels);
        when(mockTab.findStartTileCells()).thenReturn(List.of(of(2, 2)));
        return new WorldMapRun(mockTab, npcs);
    }

    private WorldMapNpc npcAt(final Coordinates cell) {
        final EnemyStamp stamp = EnemyStamp.builder()
            .id("hammer")
            .enemyType(HAMMER_BRO)
            .tiles(new Tile[][] {{Tile.builder().id(3000).type(ENEMY_PART).build()}})
            .renderingStarter(of(0, 0))
            .build();
        return new WorldMapNpc(stamp.placedAt(cell), stamp);
    }

    private void put(final WorldMapLayerType layerType, final Coordinates cell, final TileType type) {
        worldMap.getLayer(layerType).getTiles()[cell.y()][cell.x()] = Tile.builder()
            .id(1000 + type.ordinal())
            .type(type)
            .build();
    }

    private WorldMap blankMap(final int columns, final int rows) {
        final Map<WorldMapLayerType, WorldMapLayer> layers = new EnumMap<>(WorldMapLayerType.class);
        for (final WorldMapLayerType type : WorldMapLayerType.values()) {
            final Tile[][] tiles = new Tile[rows][columns];
            for (final Tile[] row : tiles) {
                Arrays.fill(row, NULL_TILE);
            }
            layers.put(type, WorldMapLayer.builder().type(type).visible(true).tiles(tiles).build());
        }
        return WorldMap.builder().dimensions(new WorldMapDimensions(columns, rows)).layers(layers).build();
    }
}
