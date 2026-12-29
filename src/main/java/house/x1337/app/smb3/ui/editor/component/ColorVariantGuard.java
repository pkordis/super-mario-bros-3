package house.x1337.app.smb3.ui.editor.component;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.model.game.ColorVariant;
import house.x1337.app.smb3.model.game.ColorVariantKey;
import house.x1337.app.smb3.service.ColorVariantClaims;
import lombok.RequiredArgsConstructor;

import java.awt.Component;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static house.x1337.app.smb3.model.game.ColorVariant.ATTRIBUTE;
import static javax.swing.JOptionPane.WARNING_MESSAGE;
import static javax.swing.JOptionPane.showMessageDialog;

/**
 * Keeps the editor's stamp forms to the color variant rules: a variant is set with the Color variant drop-down, not as
 * custom data, and no two stamps of one {@link ColorVariantKey} share one. Each check tells the author why a save is
 * refused.
 */
@Singleton
@RequiredArgsConstructor
public class ColorVariantGuard {
    static final String TAKEN_TITLE = "Color Variant Taken";
    static final String RESERVED_TITLE = "Reserved Custom Data Key";
    static final String NONE_FREE_TITLE = "No Free Color Variant";

    private final ColorVariantClaims colorVariantClaims;

    /**
     * @param ownId the stamp being saved; {@code null} for a new one
     * @return whether the save is refused because another stamp of {@code key} holds {@code variant}
     */
    public boolean refusesTaken(
        final Component parent,
        final ColorVariantKey key,
        final ColorVariant variant,
        final String ownId
    ) {
        if (variant == null) {
            showMessageDialog(parent, noneFreeMessage(key), NONE_FREE_TITLE, WARNING_MESSAGE);
            return true;
        }
        final Optional<String> holder = colorVariantClaims.findHolder(key, variant, ownId);
        holder.ifPresent(name -> showMessageDialog(
            parent,
            "Color variant %s of %s is already held by:%n  %s%n%nPick another variant to save.".formatted(
                variant,
                key.type(),
                name
            ),
            TAKEN_TITLE,
            WARNING_MESSAGE
        ));
        return holder.isPresent();
    }

    /** @return whether the save is refused because the custom data sets the color variant itself */
    public boolean refusesDataKey(
        final Component parent,
        final Map<String, Object> data
    ) {
        if (!data.containsKey(ATTRIBUTE)) {
            return false;
        }
        showMessageDialog(
            parent,
            "The \"%s\" key comes from the Color variant drop-down.%n%nRemove that row to save.".formatted(ATTRIBUTE),
            RESERVED_TITLE,
            WARNING_MESSAGE
        );
        return true;
    }

    /** @return the variants no stamp of {@code key} holds yet */
    public List<ColorVariant> freeVariants(final ColorVariantKey key) {
        return colorVariantClaims.findFree(key);
    }

    /** @return the variants a stamp holding {@code own} may take: its own and the free ones, in number order */
    public List<ColorVariant> variantsFor(
        final ColorVariantKey key,
        final ColorVariant own
    ) {
        final List<ColorVariant> free = freeVariants(key);
        return own.all().stream().filter(variant -> variant.equals(own) || free.contains(variant)).toList();
    }

    /** @return a copy of {@code data} holding {@code variant} */
    public Map<String, Object> withVariant(
        final Map<String, Object> data,
        final ColorVariant variant
    ) {
        final Map<String, Object> stored = new LinkedHashMap<>(data);
        variant.writeTo(stored);
        return stored;
    }

    private String noneFreeMessage(final ColorVariantKey key) {
        return "Every color variant of %s, 0 to %d, is taken.".formatted(key.type(), ColorVariant.COUNT - 1);
    }
}
