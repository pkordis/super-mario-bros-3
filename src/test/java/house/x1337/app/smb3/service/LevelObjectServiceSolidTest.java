package house.x1337.app.smb3.service;

import house.x1337.app.smb3.enumeration.LevelObjectTypeMultiTiled;
import house.x1337.app.smb3.enumeration.LevelObjectTypeSingleTiled;
import house.x1337.app.smb3.enumeration.TileType;
import house.x1337.app.smb3.model.game.ColorVariant;
import house.x1337.app.smb3.model.repository.LevelObjectRecord;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.repository.LevelObjectRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static house.x1337.app.smb3.enumeration.LevelObjectTypeMultiTiled.WOODEN_PLATFORM;
import static house.x1337.app.smb3.enumeration.LevelObjectTypeSingleTiled.BRICK_BLOCK_NO_REWARD;
import static house.x1337.app.smb3.enumeration.LevelObjectTypeSingleTiled.COIN_FLIPPING;
import static house.x1337.app.smb3.enumeration.LevelObjectTypeSingleTiled.LAVA;
import static house.x1337.app.smb3.enumeration.LevelObjectTypeSingleTiled.NOTE_BLOCK_WARP;
import static house.x1337.app.smb3.enumeration.LevelObjectTypeSingleTiled.PRESSED_SWITCH_BLOCK;
import static house.x1337.app.smb3.enumeration.LevelObjectTypeSingleTiled.QUESTION_BLOCK;
import static house.x1337.app.smb3.enumeration.LevelObjectTypeSingleTiled.SOLID_OBJECT;
import static house.x1337.app.smb3.enumeration.TileType.BUSH;
import static house.x1337.app.smb3.enumeration.TileType.OBJECT_INTERACTIVE_SINGLE;
import static house.x1337.app.smb3.enumeration.TileType.SOLID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Which tiles {@link LevelObjectService#isSolid} calls solid: the solid dummy objects and the visible blocks. */
class LevelObjectServiceSolidTest {
    private final List<LevelObjectRecord> records = new ArrayList<>();
    private LevelObjectService levelObjectService;
    private int nextId = 1;

    @BeforeEach
    void prepare() {
        final LevelObjectRepository repository = mock(LevelObjectRepository.class);
        when(repository.findAll()).thenAnswer(invocation -> records);
        levelObjectService = new LevelObjectService(repository);
    }

    @Test
    @DisplayName("Blocks and solid dummy objects are solid")
    void blocksAndDummySolidsAreSolid() {
        // Prepare
        final Tile questionBlock = tileOf(QUESTION_BLOCK, Map.of());
        final Tile brick = tileOf(BRICK_BLOCK_NO_REWARD, Map.of());
        final Tile solidObject = tileOf(SOLID_OBJECT, Map.of());
        levelObjectService.initCache();

        // Execute & Verify
        assertThat(levelObjectService.isSolid(questionBlock)).isTrue();
        assertThat(levelObjectService.isSolid(brick)).isTrue();
        assertThat(levelObjectService.isSolid(solidObject)).isTrue();
    }

    @Test
    @DisplayName("Coins and other rewards, lava, hidden blocks, warp note blocks and pressed switches are not")
    void othersAreNotSolid() {
        // Prepare
        final Tile coin = tileOf(COIN_FLIPPING, Map.of());
        final Tile lava = tileOf(LAVA, Map.of());
        final Tile hidden = tileOf(QUESTION_BLOCK, Map.of("invisible", true));
        final Tile warpNoteBlock = tileOf(NOTE_BLOCK_WARP, Map.of());
        final Tile pressedSwitch = tileOf(PRESSED_SWITCH_BLOCK, Map.of());
        levelObjectService.initCache();

        // Execute & Verify
        assertThat(levelObjectService.isSolid(coin)).isFalse();
        assertThat(levelObjectService.isSolid(lava)).isFalse();
        assertThat(levelObjectService.isSolid(hidden)).isFalse();
        assertThat(levelObjectService.isSolid(warpNoteBlock)).isFalse();
        assertThat(levelObjectService.isSolid(pressedSwitch)).isFalse();
    }

    @Test
    @DisplayName("A tile without a single-tiled object is solid when its type is a colliding one")
    void plainTilesGoByTheirType() {
        // Prepare
        final Tile terrain = plainTile(SOLID);
        final Tile bush = plainTile(BUSH);
        final Tile platformPart = tileOf(WOODEN_PLATFORM, SOLID);
        levelObjectService.initCache();

        // Execute & Verify
        assertThat(levelObjectService.isSolid(terrain)).isTrue();
        assertThat(levelObjectService.isSolid(bush)).isFalse();
        assertThat(levelObjectService.isSolid(platformPart)).isTrue();
    }

    private Tile tileOf(final LevelObjectTypeSingleTiled type, final Map<String, Object> data) {
        final Tile tile = plainTile(OBJECT_INTERACTIVE_SINGLE);
        records.add(LevelObjectRecord.builder()
            .id(tile.getId())
            .type(type.name())
            .colorVariant(0)
            .data(new HashMap<>(data))
            .build());
        return tile;
    }

    private Tile tileOf(final LevelObjectTypeMultiTiled type, final TileType tileType) {
        final Tile tile = plainTile(tileType);
        records.add(LevelObjectRecord.builder()
            .id(tile.getId())
            .type(type.name())
            .colorVariant(0)
            .build());
        return tile;
    }

    private Tile plainTile(final TileType type) {
        return Tile.builder().id(nextId++).type(type).argbData(new int[256]).build();
    }
}
