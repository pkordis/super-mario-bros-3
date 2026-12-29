package house.x1337.app.smb3.model.game;

import jakarta.annotation.Nonnull;

import java.io.Serializable;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

/**
 * One of the {@value #COUNT} looks a stamp type can have, numbered from 0. Each variant has its own sprite folder: a
 * sprite path names it with {@value #PLACEHOLDER}, which {@link #pathOf(String)} replaces with the variant's number.
 * Variant 0 is the look a new stamp gets. A stamp stores its variant in its data under {@value #ATTRIBUTE}. See
 * kb/color-variants.md.
 */
public record ColorVariant(int number) implements Serializable {
    public static final String ATTRIBUTE = "colorVariant";
    public static final int COUNT = 16;
    public static final ColorVariant DEFAULT = new ColorVariant(0);
    public static final String PLACEHOLDER = "{variant}";

    public ColorVariant {
        if (number < 0 || number >= COUNT) {
            throw new IllegalArgumentException("A color variant is 0 to " + (COUNT - 1) + ", not " + number);
        }
    }

    /**
     * @param path a sprite path naming the variant's folder with {@value #PLACEHOLDER}
     * @throws IllegalArgumentException when {@code path} has no {@value #PLACEHOLDER}
     */
    public String pathOf(final String path) {
        if (!path.contains(PLACEHOLDER)) {
            throw new IllegalArgumentException(path + " has no " + PLACEHOLDER + " for the color variant's folder");
        }
        return path.replace(PLACEHOLDER, String.valueOf(number));
    }

    /** Writes this variant into a stamp's data. */
    public void writeTo(final Map<String, Object> data) {
        data.put(ATTRIBUTE, number);
    }

    /** @return every variant, 0 first */
    public List<ColorVariant> all() {
        return IntStream.range(0, COUNT).mapToObj(ColorVariant::new).toList();
    }

    @Nonnull
    @Override
    public String toString() {
        return String.valueOf(number);
    }
}
