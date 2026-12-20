package house.x1337.app.smb3.model.repository;

import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.object.level.block.Block;
import house.x1337.app.smb3.game.sprite.LevelObjectPictures;
import house.x1337.app.smb3.model.ImageResource;
import house.x1337.app.smb3.model.ui.tile.Tile;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.HashMap;
import java.util.Map;

import static house.x1337.app.smb3.enumeration.LevelObjectTypeSingleTiled.NOTE_BLOCK_WARP;
import static house.x1337.app.smb3.enumeration.LevelObjectTypeSingleTiled.QUESTION_BLOCK;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;

class LevelObjectRecordBlockTypeTest {
    private MockedStatic<StaticBeanFactory> staticBeanFactory;

    @BeforeEach
    void prepare() {
        staticBeanFactory = mockStatic(StaticBeanFactory.class, invocation ->
            invocation.getArgument(0) == ImageResource.class ? new ImageResource()
                : invocation.getArgument(0) == LevelObjectPictures.class ? null
                : mock(Block.class)
        );
    }

    @AfterEach
    void tearDown() {
        staticBeanFactory.close();
    }

    @Test
    @DisplayName("A block whose record stores no data still learns its block type")
    void aBlockWithoutDataLearnsItsBlockType() {
        // Prepare
        final LevelObjectRecord record = LevelObjectRecord.builder()
            .id(1500)
            .type(NOTE_BLOCK_WARP.name())
            .data(null)
            .build();

        // Execute
        record.toLevelObject(mock(GameEngine.class), of(0, 0), tile());

        // Verify
        assertThat(record.getData()).containsExactlyEntriesOf(Map.of("blockType", NOTE_BLOCK_WARP.name()));
    }

    @Test
    @DisplayName("A block whose record stores data keeps it and learns its block type")
    void aBlockWithDataKeepsItAndLearnsItsBlockType() {
        // Prepare
        final LevelObjectRecord record = LevelObjectRecord.builder()
            .id(1500)
            .type(QUESTION_BLOCK.name())
            .data(new HashMap<>(Map.of("reward", "SUPER_LEAF")))
            .build();

        // Execute
        record.toLevelObject(mock(GameEngine.class), of(0, 0), tile());

        // Verify
        assertThat(record.getData())
            .containsEntry("reward", "SUPER_LEAF")
            .containsEntry("blockType", QUESTION_BLOCK.name());
    }

    private Tile tile() {
        return Tile.builder().id(2000).argbData(new int[256]).build();
    }
}
