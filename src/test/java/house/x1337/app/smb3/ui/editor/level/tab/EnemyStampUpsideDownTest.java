package house.x1337.app.smb3.ui.editor.level.tab;

import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.enumeration.LevelSceneLayerType;
import house.x1337.app.smb3.enumeration.TileType;
import house.x1337.app.smb3.enumeration.enemy.EnemyType;
import house.x1337.app.smb3.game.level.scene.LevelScene.LevelSceneLayer;
import house.x1337.app.smb3.model.game.enemy.EnemyPlacement;
import house.x1337.app.smb3.model.game.enemy.EnemyStamp;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.service.LevelObjectService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.MockedStatic;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static house.x1337.app.smb3.GameConstants.NULL_TILE;
import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.DECORATIONS_LAND;
import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.INTERACTIVE_OBJECTS;
import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.NON_PLAYABLE_CHARACTERS;
import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.STATIC_ENVIRONMENT;
import static house.x1337.app.smb3.enumeration.TileType.ENEMY_PART;
import static house.x1337.app.smb3.enumeration.TileType.OBJECT_INTERACTIVE_SINGLE;
import static house.x1337.app.smb3.enumeration.TileType.PIPE_BODY_PART;
import static house.x1337.app.smb3.enumeration.TileType.PIPE_TERMINATION_PART;
import static house.x1337.app.smb3.enumeration.TileType.SOLID;
import static house.x1337.app.smb3.enumeration.enemy.EnemyType.BUZZY_BEETLE;
import static house.x1337.app.smb3.enumeration.enemy.EnemyType.GOOMBA_NORMAL;
import static house.x1337.app.smb3.enumeration.enemy.EnemyType.PIRANHA_PLANT_GREEN;
import static house.x1337.app.smb3.enumeration.enemy.EnemyType.VENUS_FIRE_TRAP_RED;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

/**
 * Which enemies the level scene editor draws upside down. The scene is 6 by 6. On row 1: solid terrain on column 2,
 * a block on column 4, a coin on column 5 over solid terrain, and a solid tile on the land decorations layer on
 * column 0. On row 3: a pipe termination tile on column 1 and a pipe body tile on column 3. The level object service
 * answers which tiles are solid. A pipe plant's rendering starter is its stamp's lower-left cell.
 */
class EnemyStampUpsideDownTest {
    private static final int SIZE = 6;

    private final EnemyStampCapabilities capabilities = mock(EnemyStampCapabilities.class, CALLS_REAL_METHODS);
    private final EnemyStamp buzzyBeetle = stampOf(BUZZY_BEETLE);
    private final Tile[][] staticEnvironment = emptyTiles();
    private final Tile[][] interactiveObjects = emptyTiles();
    private final Tile[][] decorations = emptyTiles();
    private final Set<Tile> solidTiles = new HashSet<>();
    private MockedStatic<StaticBeanFactory> staticBeanFactory;
    private int nextTileId = 1;

    @BeforeEach
    void prepare() {
        staticEnvironment[1][2] = solid(tile(SOLID));
        interactiveObjects[1][4] = solid(tile(OBJECT_INTERACTIVE_SINGLE));
        staticEnvironment[1][5] = solid(tile(SOLID));
        interactiveObjects[1][5] = tile(OBJECT_INTERACTIVE_SINGLE);
        decorations[1][0] = solid(tile(SOLID));
        staticEnvironment[3][1] = tile(PIPE_TERMINATION_PART);
        staticEnvironment[3][3] = tile(PIPE_BODY_PART);
        when(capabilities.getLayers()).thenReturn(List.of(
            layer(DECORATIONS_LAND, decorations),
            layer(STATIC_ENVIRONMENT, staticEnvironment),
            layer(INTERACTIVE_OBJECTS, interactiveObjects),
            layer(NON_PLAYABLE_CHARACTERS, emptyTiles())
        ));

        final LevelObjectService levelObjectService = mock(LevelObjectService.class);
        when(levelObjectService.isSolid(any()))
            .thenAnswer(invocation -> solidTiles.contains(invocation.getArgument(0)));
        staticBeanFactory = mockStatic(StaticBeanFactory.class);
        staticBeanFactory
            .when(() -> StaticBeanFactory.getBean(LevelObjectService.class))
            .thenReturn(levelObjectService);
    }

    @AfterEach
    void tearDown() {
        staticBeanFactory.close();
    }

    @Test
    @DisplayName("A Buzzy Beetle right under solid terrain or a solid block is drawn upside down")
    void underASolidTile() {
        // Execute & Verify
        assertThat(capabilities.isDrawnUpsideDown(buzzyBeetle, buzzyBeetle.placedAt(of(2, 2)))).isTrue();
        assertThat(capabilities.isDrawnUpsideDown(buzzyBeetle, buzzyBeetle.placedAt(of(4, 2)))).isTrue();
    }

    @Test
    @DisplayName("A Buzzy Beetle under air, a decoration, a coin, or two cells below the solid tile is drawn as it is")
    void notUnderASolidTile() {
        // Execute & Verify
        assertThat(capabilities.isDrawnUpsideDown(buzzyBeetle, buzzyBeetle.placedAt(of(1, 2)))).isFalse();
        assertThat(capabilities.isDrawnUpsideDown(buzzyBeetle, buzzyBeetle.placedAt(of(0, 2))))
            .as("Decoration layers are not looked at")
            .isFalse();
        assertThat(capabilities.isDrawnUpsideDown(buzzyBeetle, buzzyBeetle.placedAt(of(5, 2))))
            .as("The coin over the terrain is what the game sees there")
            .isFalse();
        assertThat(capabilities.isDrawnUpsideDown(buzzyBeetle, buzzyBeetle.placedAt(of(2, 3)))).isFalse();
        assertThat(capabilities.isDrawnUpsideDown(buzzyBeetle, buzzyBeetle.placedAt(of(2, 0))))
            .as("Nothing above the top row")
            .isFalse();
    }

    @Test
    @DisplayName("The tile above is the one over the stamp's top centre pixel, wherever it sits in its cell")
    void followsThePixelPlacement() {
        // Execute & Verify - centre on x = 39, one pixel below the solid tile's bottom edge
        assertThat(capabilities.isDrawnUpsideDown(buzzyBeetle, new EnemyPlacement("buzzy", 31, 32))).isTrue();
        assertThat(capabilities.isDrawnUpsideDown(buzzyBeetle, new EnemyPlacement("buzzy", 24, 32)))
            .as("Centre on x = 32, still under the solid tile")
            .isTrue();
        assertThat(capabilities.isDrawnUpsideDown(buzzyBeetle, new EnemyPlacement("buzzy", 23, 32)))
            .as("Centre on x = 31, under the air beside it")
            .isFalse();
        assertThat(capabilities.isDrawnUpsideDown(buzzyBeetle, new EnemyPlacement("buzzy", 32, 33)))
            .as("A pixel lower leaves a gap above it")
            .isFalse();
    }

    @Test
    @DisplayName("Only an enemy that hangs from ceilings is drawn upside down")
    void onlyCeilingWalkers() {
        // Prepare
        final EnemyStamp goomba = stampOf(GOOMBA_NORMAL);

        // Execute & Verify
        assertThat(capabilities.isDrawnUpsideDown(goomba, goomba.placedAt(of(2, 2)))).isFalse();
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(value = EnemyType.class, names = {
        "PIRANHA_PLANT_GREEN", "PIRANHA_PLANT_RED", "VENUS_FIRE_TRAP_GREEN", "VENUS_FIRE_TRAP_RED"
    })
    @DisplayName("A pipe plant whose stamp sits right under a pipe termination tile is drawn upside down")
    void underACeilingPipe(final EnemyType type) {
        // Prepare
        final EnemyStamp plant = stampOf(type);

        // Execute & Verify - the starter two rows below the pipe puts the stamp's top row right under it
        assertThat(capabilities.isDrawnUpsideDown(plant, plant.placedAt(of(1, 5)))).isTrue();
    }

    @Test
    @DisplayName("A pipe plant away from a pipe termination tile, or under pipe body or terrain, is drawn as it is")
    void notUnderACeilingPipe() {
        // Prepare
        final EnemyStamp plant = stampOf(PIRANHA_PLANT_GREEN);

        // Execute & Verify
        assertThat(capabilities.isDrawnUpsideDown(plant, plant.placedAt(of(2, 5))))
            .as("Under the air beside the pipe")
            .isFalse();
        assertThat(capabilities.isDrawnUpsideDown(plant, plant.placedAt(of(1, 4))))
            .as("Its stamp's top row on the pipe's row")
            .isFalse();
        assertThat(capabilities.isDrawnUpsideDown(plant, new EnemyPlacement("plant", 16, 81)))
            .as("A pixel lower leaves a gap above it")
            .isFalse();
        assertThat(capabilities.isDrawnUpsideDown(plant, plant.placedAt(of(3, 5))))
            .as("Under a pipe body tile")
            .isFalse();
        assertThat(capabilities.isDrawnUpsideDown(plant, plant.placedAt(of(2, 3))))
            .as("Under solid terrain")
            .isFalse();
        assertThat(capabilities.isDrawnUpsideDown(plant, plant.placedAt(of(1, 1))))
            .as("Nothing above the top row")
            .isFalse();
    }

    @Test
    @DisplayName("The pipe above is the one over the starter's column, wherever the starter sits in its cell")
    void pipePlantFollowsThePixelPlacement() {
        // Prepare
        final EnemyStamp plant = stampOf(VENUS_FIRE_TRAP_RED);

        // Execute & Verify
        assertThat(capabilities.isDrawnUpsideDown(plant, new EnemyPlacement("plant", 31, 80))).isTrue();
        assertThat(capabilities.isDrawnUpsideDown(plant, new EnemyPlacement("plant", 32, 80)))
            .as("A pixel right puts the starter in the next column")
            .isFalse();
    }

    @Test
    @DisplayName("A Buzzy Beetle under a pipe termination tile follows its own rule, and a Goomba is never flipped")
    void pipesOnlyFlipPipePlants() {
        // Prepare
        final EnemyStamp goomba = stampOf(GOOMBA_NORMAL);

        // Execute & Verify
        assertThat(capabilities.isDrawnUpsideDown(buzzyBeetle, buzzyBeetle.placedAt(of(1, 4)))).isFalse();
        assertThat(capabilities.isDrawnUpsideDown(goomba, goomba.placedAt(of(1, 5)))).isFalse();
    }

    private EnemyStamp stampOf(final EnemyType type) {
        return EnemyStamp.builder()
            .id(type.name())
            .enemyType(type)
            .tiles(new Tile[][] {{tile(ENEMY_PART)}})
            .renderingStarter(of(0, 0))
            .build();
    }

    private LevelSceneLayer layer(final LevelSceneLayerType type, final Tile[][] tiles) {
        return LevelSceneLayer.builder().type(type).visible(true).tiles(tiles).build();
    }

    private Tile[][] emptyTiles() {
        final Tile[][] tiles = new Tile[SIZE][SIZE];
        for (final Tile[] row : tiles) {
            Arrays.fill(row, NULL_TILE);
        }
        return tiles;
    }

    private Tile solid(final Tile tile) {
        solidTiles.add(tile);
        return tile;
    }

    private Tile tile(final TileType type) {
        return Tile.builder().id(nextTileId++).type(type).argbData(new int[256]).build();
    }
}
