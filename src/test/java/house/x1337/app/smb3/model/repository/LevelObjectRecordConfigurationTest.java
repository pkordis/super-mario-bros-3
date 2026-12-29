package house.x1337.app.smb3.model.repository;

import house.x1337.app.smb3.game.object.level.LevelObject;
import house.x1337.app.smb3.game.object.level.block.Block;
import house.x1337.app.smb3.model.service.LevelObjectData;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.HashMap;
import java.util.Map;

import static house.x1337.app.smb3.enumeration.LevelObjectTypeSingleTiled.NOTE_BLOCK_WARP;
import static house.x1337.app.smb3.enumeration.LevelObjectTypeSingleTiled.QUESTION_BLOCK;
import static house.x1337.app.smb3.enumeration.LevelObjectTypeSingleTiled.WALL_SPIKE;
import static house.x1337.app.smb3.model.game.ColorVariant.ATTRIBUTE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.entry;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

/** A level object is configured with its record's data, its block type and its record's color variant. */
class LevelObjectRecordConfigurationTest {
    @Test
    @DisplayName("A block is configured with the record's data, its block type and the record's color variant")
    void aBlockLearnsItsBlockTypeAndVariant() {
        // Prepare
        final LevelObjectRecord record = LevelObjectRecord.builder()
            .id(1500)
            .type(QUESTION_BLOCK.name())
            .colorVariant(3)
            .data(new HashMap<>(Map.of("reward", "SUPER_LEAF")))
            .build();
        final Block block = mock(Block.class);

        // Execute
        record.configure(block);

        // Verify
        assertThat(configuredData(block)).containsOnly(
            entry("reward", "SUPER_LEAF"),
            entry("blockType", QUESTION_BLOCK.name()),
            entry(ATTRIBUTE, 3)
        );
        assertThat(record.getData()).as("The record's data is left as it is")
            .containsOnly(entry("reward", "SUPER_LEAF"));
    }

    @Test
    @DisplayName("A block whose record has no data is configured with its block type and variant")
    void aBlockWithoutData() {
        // Prepare
        final LevelObjectRecord record = LevelObjectRecord.builder()
            .id(1500)
            .type(NOTE_BLOCK_WARP.name())
            .colorVariant(0)
            .data(null)
            .build();
        final Block block = mock(Block.class);

        // Execute
        record.configure(block);

        // Verify
        assertThat(configuredData(block)).containsOnly(entry("blockType", NOTE_BLOCK_WARP.name()), entry(ATTRIBUTE, 0));
    }

    @Test
    @DisplayName("Another level object gets no block type")
    void anotherObjectGetsNoBlockType() {
        // Prepare
        final LevelObjectRecord record = LevelObjectRecord.builder().id(1311).type(WALL_SPIKE.name()).colorVariant(1)
            .build();
        final LevelObject spike = mock(LevelObject.class);

        // Execute
        record.configure(spike);

        // Verify
        assertThat(configuredData(spike)).containsOnly(entry(ATTRIBUTE, 1));
    }

    @Test
    @DisplayName("A typed record without a color variant cannot be configured")
    void aRecordWithoutAVariantFails() {
        // Prepare
        final LevelObjectRecord record = LevelObjectRecord.builder().id(1500).type(QUESTION_BLOCK.name()).build();

        // Execute & Verify
        assertThatThrownBy(() -> record.configure(mock(Block.class)))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("#1500");
    }

    private Map<String, Object> configuredData(final LevelObject levelObject) {
        final ArgumentCaptor<LevelObjectData> data = ArgumentCaptor.forClass(LevelObjectData.class);
        verify(levelObject).configure(data.capture());
        return data.getValue().asMap();
    }
}
