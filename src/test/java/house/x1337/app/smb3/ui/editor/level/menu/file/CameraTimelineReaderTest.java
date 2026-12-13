package house.x1337.app.smb3.ui.editor.level.menu.file;

import house.x1337.app.smb3.model.game.camera.CameraTimeline;
import house.x1337.app.smb3.model.game.camera.CameraTimelineEntry;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.TestInstance.Lifecycle.PER_CLASS;
import static org.junit.jupiter.params.provider.Arguments.arguments;

/**
 * Reading camera timeline files: the exact format is accepted, and every other shape or an unusable timeline is
 * rejected with a reason.
 */
@TestInstance(PER_CLASS)
class CameraTimelineReaderTest {
    private final CameraTimelineReader reader = new CameraTimelineReader();

    @TempDir
    Path folder;

    @Test
    @DisplayName("A well-formed file gives its entries in order")
    void readsAWellFormedFile() throws IOException {
        // Prepare
        final Path file = folder.resolve("timeline.json");
        Files.writeString(file, """
            {"entries": [{"tick": 0, "x": 0, "y": 239}, {"tick": 1, "x": 1, "y": 239}, {"tick": 5, "x": 3, "y": 0}]}
            """);

        // Execute
        final CameraTimeline timeline = reader.read(file);

        // Verify
        assertThat(timeline.entries()).containsExactly(
            new CameraTimelineEntry(0, 0, 239),
            new CameraTimelineEntry(1, 1, 239),
            new CameraTimelineEntry(5, 3, 0)
        );
    }

    @Test
    @DisplayName("A single entry at tick 0 is a timeline")
    void acceptsASingleEntry() {
        // Prepare
        final String json = "{\"entries\": [{\"tick\": 0, \"x\": 16, \"y\": 32}]}";

        // Execute
        final CameraTimeline timeline = reader.parse(json);

        // Verify
        assertThat(timeline.entries()).containsExactly(new CameraTimelineEntry(0, 16, 32));
    }

    @Test
    @DisplayName("A file that cannot be read is rejected")
    void rejectsAMissingFile() {
        // Prepare
        final Path missing = folder.resolve("missing.json");

        // Execute & Verify
        assertThatThrownBy(() -> reader.read(missing))
            .isInstanceOf(CameraTimelineRejectedException.class)
            .hasMessageStartingWith("The file cannot be read");
    }

    Stream<Arguments> rejectedFiles() {
        return Stream.of(
            arguments("Not JSON", "{\"entries\": [", "The file is not valid JSON"),
            arguments("Trailing content", "{\"entries\": [{\"tick\": 0, \"x\": 0, \"y\": 0}]} {}",
                "The file is not valid JSON"),
            arguments("A duplicate property", "{\"entries\": [{\"tick\": 0, \"tick\": 1, \"x\": 0, \"y\": 0}]}",
                "The file is not valid JSON"),
            arguments("An array at the top", "[]", "The file must hold one JSON object"),
            arguments("An unknown top property", "{\"entries\": [{\"tick\": 0, \"x\": 0, \"y\": 0}], \"speed\": 1}",
                "The file has an unknown property \"speed\""),
            arguments("No entries", "{}", "The file has no \"entries\" property."),
            arguments("Null entries", "{\"entries\": null}", "\"entries\" must be an array."),
            arguments("Entries as an object", "{\"entries\": {}}", "\"entries\" must be an array."),
            arguments("An empty timeline", "{\"entries\": []}", "The timeline has no entries."),
            arguments("A null entry", "{\"entries\": [null]}", "entries[0] must be an object"),
            arguments("An unknown entry property", "{\"entries\": [{\"tick\": 0, \"x\": 0, \"y\": 0, \"z\": 0}]}",
                "entries[0] has an unknown property \"z\"."),
            arguments("A missing entry property", "{\"entries\": [{\"tick\": 0, \"x\": 0}]}",
                "entries[0] has no \"y\"."),
            arguments("A null value", "{\"entries\": [{\"tick\": 0, \"x\": null, \"y\": 0}]}",
                "entries[0].x is null."),
            arguments("A string value", "{\"entries\": [{\"tick\": 0, \"x\": \"4\", \"y\": 0}]}",
                "entries[0].x is not a whole number"),
            arguments("A fraction", "{\"entries\": [{\"tick\": 0, \"x\": 1.5, \"y\": 0}]}",
                "entries[0].x is not a whole number"),
            arguments("A boolean", "{\"entries\": [{\"tick\": 0, \"x\": 0, \"y\": true}]}",
                "entries[0].y is not a whole number"),
            arguments("A number too large", "{\"entries\": [{\"tick\": 0, \"x\": 3000000000, \"y\": 0}]}",
                "entries[0].x is not a whole number"),
            arguments("A first tick other than 0", "{\"entries\": [{\"tick\": 2, \"x\": 0, \"y\": 0}]}",
                "The first entry is at tick 2; it must be at tick 0."),
            arguments("A repeated tick",
                "{\"entries\": [{\"tick\": 0, \"x\": 0, \"y\": 0}, {\"tick\": 0, \"x\": 1, \"y\": 0}]}",
                "entries[1] is at tick 0, which does not come after tick 0."),
            arguments("A falling tick",
                "{\"entries\": [{\"tick\": 0, \"x\": 0, \"y\": 0}, {\"tick\": 4, \"x\": 1, \"y\": 0},"
                    + " {\"tick\": 3, \"x\": 2, \"y\": 0}]}",
                "entries[2] is at tick 3, which does not come after tick 4."),
            arguments("A negative x",
                "{\"entries\": [{\"tick\": 0, \"x\": 0, \"y\": 0}, {\"tick\": 1, \"x\": -1, \"y\": 0}]}",
                "entries[1] is at x -1, y 0; neither may be negative."),
            arguments("A negative y", "{\"entries\": [{\"tick\": 0, \"x\": 0, \"y\": -8}]}",
                "entries[0] is at x 0, y -8; neither may be negative.")
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("rejectedFiles")
    @DisplayName("A file breaking the format or the timeline rules is rejected with the reason")
    void rejectsWithTheReason(final String what, final String json, final String reason) {
        // Execute & Verify
        assertThatThrownBy(() -> reader.parse(json))
            .as(what)
            .isInstanceOf(CameraTimelineRejectedException.class)
            .hasMessageContaining(reason);
    }
}
