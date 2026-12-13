package house.x1337.app.smb3.ui.editor.level.menu.file;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.model.game.camera.CameraTimeline;
import house.x1337.app.smb3.model.game.camera.CameraTimelineEntry;
import tools.jackson.core.JacksonException;
import tools.jackson.core.StreamReadFeature;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Reads a camera timeline file, {@code {"entries": [{"tick": 0, "x": 0, "y": 239}, ...]}}, strictly: no other
 * property, every property present, no {@code null}, whole numbers only. The timeline must then start at tick 0, have
 * strictly rising ticks and no negative position. Anything else is a {@link CameraTimelineRejectedException} whose
 * message is the reason.
 */
@Singleton
public class CameraTimelineReader {
    private static final String ENTRIES = "entries";
    private static final List<String> ENTRY_PROPERTIES = List.of("tick", "x", "y");

    private final JsonMapper jsonMapper = JsonMapper.builder()
        .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
        .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
        .build();

    public CameraTimeline read(final Path file) {
        final String json;
        try {
            json = Files.readString(file);
        } catch (final IOException exception) {
            throw new CameraTimelineRejectedException("The file cannot be read: " + exception.getMessage(), exception);
        }
        return parse(json);
    }

    public CameraTimeline parse(final String json) {
        final JsonNode root = readTree(json);
        if (root == null || !root.isObject()) {
            throw new CameraTimelineRejectedException("The file must hold one JSON object with an \"entries\" array.");
        }
        rejectUnknownProperties(root, List.of(ENTRIES), "The file");
        final JsonNode entries = root.get(ENTRIES);
        if (entries == null) {
            throw new CameraTimelineRejectedException("The file has no \"entries\" property.");
        }
        if (!entries.isArray()) {
            throw new CameraTimelineRejectedException("\"entries\" must be an array.");
        }
        if (entries.isEmpty()) {
            throw new CameraTimelineRejectedException("The timeline has no entries.");
        }
        final List<CameraTimelineEntry> parsed = new ArrayList<>();
        for (int index = 0; index < entries.size(); index++) {
            parsed.add(toEntry(entries.get(index), "entries[" + index + "]"));
        }
        validate(parsed);
        return new CameraTimeline(parsed);
    }

    private JsonNode readTree(final String json) {
        try {
            return jsonMapper.readTree(json);
        } catch (final JacksonException exception) {
            throw new CameraTimelineRejectedException(
                "The file is not valid JSON: " + exception.getOriginalMessage(),
                exception
            );
        }
    }

    private CameraTimelineEntry toEntry(final JsonNode node, final String path) {
        if (node == null || !node.isObject()) {
            throw new CameraTimelineRejectedException(path + " must be an object with \"tick\", \"x\" and \"y\".");
        }
        rejectUnknownProperties(node, ENTRY_PROPERTIES, path);
        return new CameraTimelineEntry(
            wholeNumber(node, "tick", path),
            wholeNumber(node, "x", path),
            wholeNumber(node, "y", path)
        );
    }

    private void rejectUnknownProperties(final JsonNode node, final List<String> known, final String path) {
        for (final String name : node.propertyNames()) {
            if (!known.contains(name)) {
                throw new CameraTimelineRejectedException(path + " has an unknown property \"" + name + "\".");
            }
        }
    }

    private int wholeNumber(final JsonNode node, final String name, final String path) {
        final JsonNode value = node.get(name);
        if (value == null) {
            throw new CameraTimelineRejectedException(path + " has no \"" + name + "\".");
        }
        if (value.isNull()) {
            throw new CameraTimelineRejectedException(path + "." + name + " is null.");
        }
        if (!value.isInt()) {
            throw new CameraTimelineRejectedException(path + "." + name + " is not a whole number: " + value + ".");
        }
        return value.intValue();
    }

    private void validate(final List<CameraTimelineEntry> entries) {
        if (entries.getFirst().tick() != 0) {
            throw new CameraTimelineRejectedException(
                "The first entry is at tick " + entries.getFirst().tick() + "; it must be at tick 0."
            );
        }
        for (int index = 0; index < entries.size(); index++) {
            final CameraTimelineEntry entry = entries.get(index);
            if (index > 0 && entry.tick() <= entries.get(index - 1).tick()) {
                throw new CameraTimelineRejectedException(
                    "entries[" + index + "] is at tick " + entry.tick() + ", which does not come after tick "
                        + entries.get(index - 1).tick() + "."
                );
            }
            if (entry.x() < 0 || entry.y() < 0) {
                throw new CameraTimelineRejectedException(
                    "entries[" + index + "] is at x " + entry.x() + ", y " + entry.y()
                        + "; neither may be negative."
                );
            }
        }
    }
}
