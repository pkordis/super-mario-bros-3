package house.x1337.app.smb3.model.game;

import java.util.LinkedHashMap;
import java.util.Map;

import static java.util.Collections.unmodifiableMap;

/**
 * What a color variant is unique for: no two stamps of the same kind, type and data share a variant. Only level
 * objects carry their data in the key, so that records of one type that differ in their data (a ? block's reward)
 * each start at variant 0; an enemy or an object stamp has none. The data is held as trimmed text, the form the
 * editor's custom data tables give it in, so {@code 10} and {@code "10"} are the same.
 */
public record ColorVariantKey(Kind kind, String type, Map<String, ?> data) {
    public ColorVariantKey {
        final Map<String, String> asText = new LinkedHashMap<>();
        if (data != null) {
            data.forEach((key, value) -> asText.put(key.trim(), value == null ? "" : String.valueOf(value).trim()));
        }
        data = unmodifiableMap(asText);
    }

    public ColorVariantKey(
        final Kind kind,
        final String type
    ) {
        this(kind, type, Map.of());
    }

    public enum Kind {
        ENEMY,
        LEVEL_OBJECT,
        OBJECT_STAMP
    }
}
