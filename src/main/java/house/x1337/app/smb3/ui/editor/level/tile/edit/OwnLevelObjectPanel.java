package house.x1337.app.smb3.ui.editor.level.tile.edit;

import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.model.game.ColorVariant;
import house.x1337.app.smb3.model.game.ColorVariantKey;
import house.x1337.app.smb3.model.repository.LevelObjectRecord;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.service.LevelObjectService;
import house.x1337.app.smb3.ui.editor.component.ColorVariantComboBox;
import house.x1337.app.smb3.ui.editor.component.ColorVariantGuard;
import house.x1337.app.smb3.ui.editor.component.CustomDataTablePanel;
import jakarta.annotation.PostConstruct;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import static house.x1337.app.smb3.model.game.ColorVariantKey.Kind.LEVEL_OBJECT;
import static java.awt.BorderLayout.CENTER;
import static java.awt.BorderLayout.NORTH;

/**
 * The data and color variant of the level object a single-tiled interactive tile stands for itself, the record under
 * the tile's own id, in the Tile Properties section of the tile form. The variant is shown only for a record with a
 * level object type; it must stay free for the record's type and data.
 */
@Prototype
@RequiredArgsConstructor
@Getter(AccessLevel.PACKAGE)
public class OwnLevelObjectPanel extends JPanel {
    private final LevelObjectService levelObjectService;
    private final CustomDataTablePanel dataPanel;
    private final ColorVariantGuard colorVariantGuard;
    private final ColorVariantComboBox variantCombo = new ColorVariantComboBox();
    private final JPanel variantRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
    private LevelObjectRecord own;

    @PostConstruct
    void init() {
        dataPanel.render("Level object data");
        setLayout(new BorderLayout(4, 4));
        variantRow.add(new JLabel("Color variant:"));
        variantRow.add(variantCombo);
        add(variantRow, NORTH);
        dataPanel.setMinimumSize(new Dimension(280, 160));
        dataPanel.setPreferredSize(new Dimension(280, 200));
        add(dataPanel, CENTER);
        load(null);
    }

    /** Shows the own level object of {@code tile}; none for {@code null} or a tile that has none yet. */
    public void load(final Tile tile) {
        own = tile == null ? null : levelObjectService.findById(tile.getId()).orElse(null);
        dataPanel.show(own == null || own.getData() == null ? Map.of() : own.getData());
        final boolean typed = own != null && own.getType() != null;
        variantRow.setVisible(typed);
        if (typed) {
            final ColorVariant variant = own.colorVariant();
            variantCombo.offer(colorVariantGuard.variantsFor(own.colorVariantKey(), variant), variant);
        }
    }

    public void setActive(final boolean active) {
        dataPanel.setEditable(active);
        variantCombo.setEnabled(active);
    }

    /**
     * @return whether the edited data or variant cannot be saved: a repeated or reserved data key, or a variant another
     *     level object of the type and data holds; the author has been told
     */
    public boolean refuses(final Component parent) {
        if (dataPanel.warnAboutDuplicateKeys(parent) || colorVariantGuard.refusesDataKey(parent, dataPanel.getData())) {
            return true;
        }
        return own != null && own.getType() != null && isModified() && colorVariantGuard.refusesTaken(
            parent,
            new ColorVariantKey(LEVEL_OBJECT, own.getType(), dataPanel.getData()),
            variantCombo.getSelectedVariant(),
            String.valueOf(own.getId())
        );
    }

    /**
     * @return the own level object of {@code tile} with the data and variant edited, when they differ from the stored
     *     ones; a new record of no type when the tile has none and data was typed in
     */
    public Optional<LevelObjectRecord> edited(final Tile tile) {
        final Map<String, Object> data = dataPanel.getData();
        if (own == null) {
            return data.isEmpty()
                ? Optional.empty()
                : Optional.of(LevelObjectRecord.builder().id(tile.getId()).data(new LinkedHashMap<>(data)).build());
        }
        if (!isModified()) {
            return Optional.empty();
        }
        return Optional.of(LevelObjectRecord.builder()
            .id(own.getId())
            .type(own.getType())
            .description(own.getDescription())
            .colorVariant(own.getType() == null ? own.getColorVariant() : variantCombo.getSelectedVariant().number())
            .data(new LinkedHashMap<>(data))
            .build());
    }

    private boolean isModified() {
        return !dataPanel.getData().equals(asShown(own.getData()))
            || own.getType() != null && !Objects.equals(variantCombo.getSelectedVariant(), own.colorVariant());
    }

    // The table holds trimmed strings, so the stored data is compared in that form
    private Map<String, Object> asShown(final Map<String, Object> data) {
        final Map<String, Object> shown = new LinkedHashMap<>();
        if (data != null) {
            data.forEach((key, value) -> shown.put(key.trim(), value == null ? "" : String.valueOf(value).trim()));
        }
        return shown;
    }
}
