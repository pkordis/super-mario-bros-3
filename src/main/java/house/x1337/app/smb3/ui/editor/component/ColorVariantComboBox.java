package house.x1337.app.smb3.ui.editor.component;

import house.x1337.app.smb3.model.game.ColorVariant;

import javax.swing.JComboBox;
import java.util.List;

import static house.x1337.app.smb3.model.game.ColorVariant.DEFAULT;

/** The Color variant drop-down of a stamp's form. It offers every variant unless told which ones are free. */
public final class ColorVariantComboBox extends JComboBox<ColorVariant> {
    public ColorVariantComboBox() {
        offer(DEFAULT.all(), DEFAULT);
        setToolTipText("The stamp's look: no two stamps of one type and mode share a color variant");
    }

    /** Lists {@code options} and selects {@code selected}, or the first option when it is not one of them. */
    public void offer(
        final List<ColorVariant> options,
        final ColorVariant selected
    ) {
        removeAllItems();
        options.forEach(this::addItem);
        if (options.contains(selected)) {
            setSelectedItem(selected);
        } else if (!options.isEmpty()) {
            setSelectedIndex(0);
        }
    }

    /** @return the variant picked; {@code null} when none is offered */
    public ColorVariant getSelectedVariant() {
        return (ColorVariant) getSelectedItem();
    }
}
