package house.x1337.app.smb3.ui.editor.level.tile.edit;

import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.enumeration.WorldMapObjectTypeSingleTiled;
import house.x1337.app.smb3.model.repository.WorldMapObjectRecord;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.service.WorldMapObjectService;
import jakarta.annotation.Nonnull;
import jakarta.annotation.PostConstruct;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.Objects;

import static java.awt.BorderLayout.CENTER;
import static java.awt.BorderLayout.NORTH;
import static java.awt.BorderLayout.SOUTH;
import static java.awt.Font.BOLD;
import static java.awt.GridBagConstraints.HORIZONTAL;
import static java.awt.GridBagConstraints.WEST;
import static java.awt.event.ItemEvent.SELECTED;
import static javax.swing.BorderFactory.createCompoundBorder;
import static javax.swing.BorderFactory.createEmptyBorder;
import static javax.swing.BorderFactory.createEtchedBorder;

/**
 * The Associate with Existing Map Object section of the tile form, for a world map tile that can be a map object.
 * Its dropdown offers every map object, plus None, which clears an existing link. Linking to another tile's object
 * merges the tile into that one ({@link TileEditing#associateWorldMapObject}).
 */
@Prototype
@RequiredArgsConstructor
@Getter(AccessLevel.PACKAGE)
public class WorldMapObjectAssociationPanel extends JPanel {
    static final String LINK_LABEL = "Link";
    static final String UNLINK_LABEL = "Unlink";
    static final String NONE_LABEL = "- (none)";

    private final WorldMapObjectService worldMapObjectService;
    private final JRadioButton radio = new JRadioButton("Associate with existing map object");
    private final JComboBox<Choice> worldMapObjectCombo = new JComboBox<>();
    private final JButton saveButton = new JButton(LINK_LABEL);
    private boolean active;
    private boolean linked;

    @PostConstruct
    void init() {
        worldMapObjectCombo.addItemListener(event -> {
            if (event.getStateChange() == SELECTED) {
                updateEditing();
            }
        });
        layOut();
        load(null);
    }

    public void load(final Tile tile) {
        linked = tile != null && tile.getLevelObjectId() != null;
        worldMapObjectCombo.removeAllItems();
        worldMapObjectCombo.addItem(new Choice(null));
        if (tile != null) {
            for (final WorldMapObjectRecord record : worldMapObjectService.getWorldMapObjects()) {
                final Choice choice = new Choice(record);
                worldMapObjectCombo.addItem(choice);
                if (Objects.equals(tile.getLevelObjectId(), record.getId())) {
                    worldMapObjectCombo.setSelectedItem(choice);
                }
            }
        }
        updateEditing();
    }

    public void setActive(final boolean active) {
        this.active = active;
        updateEditing();
    }

    public void onSave(final Runnable action) {
        saveButton.addActionListener(event -> action.run());
    }

    /** @return the map object chosen, {@code null} for None */
    public WorldMapObjectRecord association() {
        final Choice choice = (Choice) worldMapObjectCombo.getSelectedItem();
        return choice == null ? null : choice.record();
    }

    private void updateEditing() {
        final boolean none = association() == null;
        worldMapObjectCombo.setEnabled(active);
        saveButton.setEnabled(active && (!none || linked));
        saveButton.setText(none ? UNLINK_LABEL : LINK_LABEL);
    }

    private void layOut() {
        setLayout(new BorderLayout(4, 4));
        setBorder(createCompoundBorder(createEtchedBorder(), createEmptyBorder(4, 4, 4, 4)));
        radio.setFont(radio.getFont().deriveFont(BOLD));
        add(radio, NORTH);

        final JPanel fields = new JPanel(new GridBagLayout());
        final GridBagConstraints label = new GridBagConstraints();
        label.anchor = WEST;
        label.insets = new Insets(5, 8, 5, 6);
        final GridBagConstraints field = new GridBagConstraints();
        field.anchor = WEST;
        field.fill = HORIZONTAL;
        field.weightx = 1.0;
        field.insets = new Insets(5, 0, 5, 8);
        field.gridx = 1;
        fields.add(new JLabel("Map object:"), label);
        worldMapObjectCombo.setPreferredSize(new Dimension(340, worldMapObjectCombo.getPreferredSize().height));
        fields.add(worldMapObjectCombo, field);
        add(fields, CENTER);

        final JPanel footer = new JPanel(new FlowLayout(FlowLayout.CENTER));
        saveButton.setPreferredSize(new Dimension(170, 28));
        footer.add(saveButton);
        add(footer, SOUTH);
    }

    /** An entry of the map object dropdown: {@code record}, or None when it is {@code null}. */
    record Choice(WorldMapObjectRecord record) {
        @Nonnull
        @Override
        public String toString() {
            if (record == null) {
                return NONE_LABEL;
            }
            final String type = record.findWorldMapObjectType()
                .map(WorldMapObjectTypeSingleTiled::getLabel)
                .orElse(record.getType());
            final String description = record.getDescription() == null ? "" : " - " + record.getDescription();
            return type + " #" + record.getId() + description;
        }
    }
}
