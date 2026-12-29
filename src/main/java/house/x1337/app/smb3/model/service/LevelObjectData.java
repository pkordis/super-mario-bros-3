package house.x1337.app.smb3.model.service;

import house.x1337.app.smb3.model.game.ColorVariant;

import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;

import static house.x1337.app.smb3.model.game.ColorVariant.ATTRIBUTE;

public record LevelObjectData(Map<String, Object> asMap) {
    public <T extends Enum<T>> Optional<T> getEnum(
        final Class<T> type,
        final String propertyName
    ) {
        try {
            final T option = Enum.valueOf(type, String.valueOf(asMap.get(propertyName)));
            return Optional.of(option);
        } catch (final Exception e) {
            return Optional.empty();
        }
    }

    /** @return whether the property is set to {@code true}, as a boolean or as the text the editor stores */
    public boolean getBoolean(final String propertyName) {
        return asMap != null && Boolean.parseBoolean(String.valueOf(asMap.get(propertyName)).trim());
    }

    /** @return the property as a whole number, from a number or from the text the editor stores; empty if neither */
    public OptionalInt getInteger(final String propertyName) {
        final Object value = asMap == null ? null : asMap.get(propertyName);
        if (value instanceof final Number number) {
            return OptionalInt.of(number.intValue());
        }
        try {
            return OptionalInt.of(Integer.parseInt(String.valueOf(value).trim()));
        } catch (final NumberFormatException e) {
            return OptionalInt.empty();
        }
    }

    /** @return the stamp's color variant; empty when the data has none */
    public Optional<ColorVariant> findColorVariant() {
        final OptionalInt number = getInteger(ATTRIBUTE);
        return number.isPresent() ? Optional.of(new ColorVariant(number.getAsInt())) : Optional.empty();
    }

    /**
     * @param owner names the stamp in the error
     * @throws IllegalStateException when the data has no color variant
     */
    public ColorVariant colorVariantOf(final String owner) {
        return findColorVariant().orElseThrow(() -> new IllegalStateException(
            owner + " has no " + ATTRIBUTE + " in its data"
        ));
    }

    public boolean areAvailable() {
        return asMap != null && !asMap.isEmpty();
    }
}
