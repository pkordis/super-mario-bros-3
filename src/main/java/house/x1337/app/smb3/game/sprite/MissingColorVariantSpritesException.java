package house.x1337.app.smb3.game.sprite;

import house.x1337.app.smb3.model.game.ColorVariant;
import lombok.Getter;

/** The sprites an object needs in its color variant are not there. Nothing falls back to another variant. */
@Getter
public final class MissingColorVariantSpritesException extends IllegalStateException {
    private final String objectType;
    private final ColorVariant variant;

    /** @param cause the failed load, whose message names the file */
    public MissingColorVariantSpritesException(
        final String objectType,
        final ColorVariant variant,
        final RuntimeException cause
    ) {
        super("The sprites of object type: %s, variant %s are missing (%s)".formatted(
            objectType,
            variant,
            cause.getMessage()
        ), cause);
        this.objectType = objectType;
        this.variant = variant;
    }

    /** @return the explanation the game's error dialog shows */
    public String dialogMessage() {
        final String remedy = "Variant %s's sprites go into the %s/ subfolder of the type's sprite folder."
            .formatted(variant, variant);
        return "The sprites of object type: %s, variant %s are missing.%n%n%s%n%n%s".formatted(
            objectType,
            variant,
            getCause().getMessage(),
            remedy
        );
    }
}
