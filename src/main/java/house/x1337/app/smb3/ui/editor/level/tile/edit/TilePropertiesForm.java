package house.x1337.app.smb3.ui.editor.level.tile.edit;

import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.enumeration.GameContext;
import house.x1337.app.smb3.enumeration.TileType;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.service.TileService;
import jakarta.annotation.PostConstruct;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import javax.swing.Box;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.Set;

import static house.x1337.app.smb3.enumeration.GameContext.LEVEL_SCENE;
import static house.x1337.app.smb3.enumeration.GameContext.WORLD_MAP;
import static house.x1337.app.smb3.enumeration.TileType.Category.ENEMY;
import static house.x1337.app.smb3.enumeration.TileType.Category.VIRTUAL;
import static house.x1337.app.smb3.enumeration.TileType.OBJECT_INTERACTIVE_SINGLE;
import static house.x1337.app.smb3.enumeration.TileType.fromLabel;
import static java.awt.BorderLayout.CENTER;
import static java.awt.BorderLayout.NORTH;
import static java.awt.BorderLayout.SOUTH;
import static java.awt.Font.BOLD;
import static java.awt.GridBagConstraints.BOTH;
import static java.awt.GridBagConstraints.HORIZONTAL;
import static java.awt.GridBagConstraints.NONE;
import static java.awt.GridBagConstraints.WEST;
import static java.awt.event.ItemEvent.SELECTED;
import static java.util.Comparator.comparing;
import static javax.swing.BorderFactory.createCompoundBorder;
import static javax.swing.BorderFactory.createEmptyBorder;
import static javax.swing.BorderFactory.createEtchedBorder;
import static javax.swing.BorderFactory.createTitledBorder;
import static javax.swing.border.TitledBorder.LEADING;
import static javax.swing.border.TitledBorder.TOP;

/**
 * The tile form shared by the tile windows: the tile's id and pixels, then two sections a radio button switches
 * between. Tile Properties sets the tile's type and description and clears any link; its Type dropdown lists the
 * types of the tile's context. For a level scene tile of type Interactive Object (Single-tiled) it also edits the data
 * and color variant of the tile's own level object (see {@link OwnLevelObjectPanel}). Associate with Existing Level Object links the tile to a level object (see
 * {@link LevelObjectAssociationPanel}); a linked tile opens on it. A world map tile shows Associate with Existing Map
 * Object instead (see {@link WorldMapObjectAssociationPanel}), and only when its type can be a map object. The review
 * window adds a third section, Replace an Existing Tile (see {@link TileReplacementPanel}).
 */
@Prototype
@RequiredArgsConstructor
@Getter(AccessLevel.PACKAGE)
public class TilePropertiesForm extends JPanel {
    static final String NO_TYPE_LABEL = "- (none)";

    private final TileProcessingPanel processingPanel;
    private final LevelObjectAssociationPanel associationPanel;
    private final OwnLevelObjectPanel ownLevelObjectPanel;
    private final WorldMapObjectAssociationPanel worldMapObjectAssociationPanel;
    private final TileReplacementPanel replacementPanel;
    private final TileEditing tileEditing;
    private final TileService tileService;
    private final JLabel idValueLabel = new JLabel();
    private final JRadioButton propertiesRadio = new JRadioButton("Tile properties");
    private final JComboBox<String> typeCombo = new JComboBox<>();
    private final JTextField descriptionField = new JTextField(22);
    private final JButton setButton = new JButton("Set");
    private final JLabel orLabel = new JLabel("or");
    private final JLabel replacementOrLabel = new JLabel("or");
    private GameContext typesContext;
    private Set<TileType> typesTaken = Set.of();
    private boolean showingTile;
    private boolean replacing;
    private boolean levelSceneTile;

    @PostConstruct
    void init() {
        listLevelSceneTypesOf();
        typeCombo.addItemListener(event -> {
            if (event.getStateChange() == SELECTED) {
                updateSetButton();
                updateOwnLevelObject();
            }
        });
        final ButtonGroup sections = new ButtonGroup();
        sections.add(propertiesRadio);
        sections.add(associationPanel.getRadio());
        sections.add(worldMapObjectAssociationPanel.getRadio());
        sections.add(replacementPanel.getRadio());
        propertiesRadio.addActionListener(event -> updateSections());
        associationPanel.getRadio().addActionListener(event -> updateSections());
        worldMapObjectAssociationPanel.getRadio().addActionListener(event -> updateSections());
        replacementPanel.getRadio().addActionListener(event -> updateSections());
        layOut();
        worldMapObjectAssociationPanel.setVisible(false);
        replacementPanel.setVisible(false);
        replacementOrLabel.setVisible(false);
        load(null);
    }

    /** Adds the Replace an Existing Tile section, for a form that only ever shows tiles without a type. */
    public void showReplacement() {
        replacing = true;
        replacementPanel.setVisible(true);
        replacementOrLabel.setVisible(true);
    }

    /** Shows the tile, or clears and disables the form when {@code tile} is {@code null}. */
    public void load(final Tile tile) {
        showingTile = tile != null;
        levelSceneTile = tile != null && tile.getContext() != WORLD_MAP;
        ownLevelObjectPanel.load(levelSceneTile ? tile : null);
        associationPanel.load(tile);
        worldMapObjectAssociationPanel.load(tile);
        if (replacing) {
            replacementPanel.load(tile);
        }
        if (tile == null) {
            idValueLabel.setText("");
            idValueLabel.setToolTipText(null);
            typeCombo.setSelectedItem(NO_TYPE_LABEL);
            descriptionField.setText("");
            processingPanel.loadTile(null);
            propertiesRadio.setSelected(true);
            updateSections();
            return;
        }
        // The id shown is the sha256 hash, shortened, with the full value in the tooltip
        final String sha256 = tile.getSha256();
        final String id = sha256 != null ? sha256 : String.valueOf(tile.getId());
        idValueLabel.setText(id.length() > 28 ? id.substring(0, 12) + "..." + id.substring(id.length() - 8) : id);
        idValueLabel.setToolTipText(id);
        final boolean worldMapTile = tile.getContext() == WORLD_MAP;
        listTypesOf(worldMapTile ? WORLD_MAP : LEVEL_SCENE, tileService.getTypesTakenBySamePixels(tile));
        typeCombo.setSelectedItem(tile.getType() == null ? NO_TYPE_LABEL : tile.getType().getLabel());
        descriptionField.setText(tile.getDescription() != null ? tile.getDescription() : "");
        processingPanel.loadTile(tile);
        final boolean worldMapObjectTile = worldMapTile && tile.getType() != null
            && tile.getType().canBeWorldMapObject();
        // An enemy or NPC part is never linked to an object
        final boolean levelObjectTile = !worldMapTile
            && (tile.getType() == null || tile.getType().getCategory() != ENEMY);
        associationPanel.setVisible(levelObjectTile);
        worldMapObjectAssociationPanel.setVisible(worldMapObjectTile);
        orLabel.setVisible(levelObjectTile || worldMapObjectTile);
        final boolean linked = tile.getLevelObjectId() != null && (levelObjectTile || worldMapObjectTile);
        (linked ? visibleAssociationRadio(worldMapTile) : propertiesRadio).setSelected(true);
        updateSections();
    }

    private void listLevelSceneTypesOf() {
        listTypesOf(LEVEL_SCENE, Set.of());
    }

    /** Lists the types of {@code context} but {@code taken}, the ones another tile with the same pixels has. */
    private void listTypesOf(
        final GameContext context,
        final Set<TileType> taken
    ) {
        if (context == typesContext && taken.equals(typesTaken)) {
            return;
        }
        typesContext = context;
        typesTaken = taken;
        typeCombo.removeAllItems();
        typeCombo.addItem(NO_TYPE_LABEL);
        TileType.getByExcludedCategory(VIRTUAL)
            .stream()
            .filter(type -> type.belongsTo(context))
            // Map NPC parts are made by Map > NPCs > Create from Image..., never typed by hand.
            .filter(type -> context != WORLD_MAP || type.getCategory() != ENEMY)
            .filter(type -> !taken.contains(type))
            .sorted(comparing(TileType::getLabel))
            .forEach(type -> typeCombo.addItem(type.getLabel()));
    }

    /** Runs {@code action} on Set, on Save and on Replace. */
    public void onSet(final Runnable action) {
        setButton.addActionListener(event -> action.run());
        associationPanel.onSave(action);
        worldMapObjectAssociationPanel.onSave(action);
        replacementPanel.onReplace(action);
    }

    public boolean isSettable() {
        return setButton.isEnabled();
    }

    public boolean isAssociating() {
        return associationPanel.getRadio().isSelected() || worldMapObjectAssociationPanel.getRadio().isSelected();
    }

    public TileChanges changes() {
        final String typeLabel = (String) typeCombo.getSelectedItem();
        final String description = descriptionField.getText().trim();
        return new TileChanges(
            NO_TYPE_LABEL.equals(typeLabel) ? null : fromLabel(typeLabel),
            description.isEmpty() ? null : description,
            processingPanel.getWorkingPixels()
        );
    }

    /**
     * Saves {@code tile} from the active section.
     *
     * @return {@code false} when nothing was saved
     */
    public boolean save(final Component parent, final Tile tile) {
        if (replacing && replacementPanel.getRadio().isSelected()) {
            return tileEditing.replace(
                parent,
                tile,
                replacementPanel.selectedTile(),
                processingPanel.getWorkingPixels()
            );
        }
        if (!isAssociating()) {
            if (!ownLevelObjectPanel.isVisible()) {
                return tileEditing.save(parent, tile, changes());
            }
            if (ownLevelObjectPanel.refuses(parent)) {
                return false;
            }
            return tileEditing.save(parent, tile, changes(), ownLevelObjectPanel.edited(tile).orElse(null));
        }
        if (worldMapObjectAssociationPanel.getRadio().isSelected()) {
            return tileEditing.associateWorldMapObject(
                parent,
                tile,
                processingPanel.getWorkingPixels(),
                worldMapObjectAssociationPanel.association()
            );
        }
        if (associationPanel.warnAboutDuplicateKeys(parent) || associationPanel.refusesColorVariant(parent)) {
            return false;
        }
        return tileEditing.associate(parent, tile, processingPanel.getWorkingPixels(), associationPanel.association());
    }

    private void updateSections() {
        final boolean properties = showingTile && propertiesRadio.isSelected();
        propertiesRadio.setEnabled(showingTile);
        associationPanel.getRadio().setEnabled(showingTile);
        worldMapObjectAssociationPanel.getRadio().setEnabled(showingTile);
        replacementPanel.getRadio().setEnabled(showingTile);
        typeCombo.setEnabled(properties);
        descriptionField.setEnabled(properties);
        ownLevelObjectPanel.setActive(properties);
        updateOwnLevelObject();
        processingPanel.setEnabled(showingTile);
        associationPanel.setActive(showingTile && associationPanel.getRadio().isSelected());
        worldMapObjectAssociationPanel.setActive(showingTile && worldMapObjectAssociationPanel.getRadio().isSelected());
        replacementPanel.setActive(showingTile && replacementPanel.getRadio().isSelected());
        updateSetButton();
    }

    private void updateOwnLevelObject() {
        ownLevelObjectPanel.setVisible(
            levelSceneTile && OBJECT_INTERACTIVE_SINGLE.getLabel().equals(typeCombo.getSelectedItem())
        );
    }

    private void updateSetButton() {
        setButton.setEnabled(typeCombo.isEnabled() && !NO_TYPE_LABEL.equals(typeCombo.getSelectedItem()));
    }

    private void layOut() {
        setLayout(new GridBagLayout());
        setBorder(createTitledBorder(createEtchedBorder(), "Tile", LEADING, TOP));

        final GridBagConstraints cell = new GridBagConstraints();
        cell.gridx = 0;
        cell.gridy = 0;
        cell.gridwidth = 5;
        cell.anchor = WEST;
        cell.insets = new Insets(5, 8, 5, 8);
        final JPanel idRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        idRow.add(new JLabel("ID:  "));
        idValueLabel.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 11));
        idRow.add(idValueLabel);
        add(idRow, cell);

        cell.gridy++;
        cell.anchor = GridBagConstraints.CENTER;
        cell.fill = NONE;
        final JPanel processingWrapper = new JPanel(new BorderLayout());
        processingWrapper.setBorder(createTitledBorder(createEtchedBorder(), "Tile Processing", LEADING, TOP));
        processingWrapper.add(processingPanel, CENTER);
        add(processingWrapper, cell);

        // The sections take all the height left, so the association's data table can grow
        cell.gridy++;
        cell.gridwidth = 1;
        cell.anchor = GridBagConstraints.NORTH;
        cell.fill = BOTH;
        cell.weightx = 0.5;
        cell.weighty = 1.0;
        add(buildPropertiesSection(), cell);

        cell.gridx++;
        cell.fill = NONE;
        cell.weightx = 0;
        cell.anchor = GridBagConstraints.CENTER;
        orLabel.setFont(orLabel.getFont().deriveFont(BOLD));
        add(orLabel, cell);

        cell.gridx++;
        cell.fill = BOTH;
        cell.weightx = 0.5;
        cell.anchor = GridBagConstraints.NORTH;
        add(associationPanel, cell);
        add(worldMapObjectAssociationPanel, cell);

        cell.gridx++;
        cell.fill = NONE;
        cell.weightx = 0;
        cell.anchor = GridBagConstraints.CENTER;
        replacementOrLabel.setFont(replacementOrLabel.getFont().deriveFont(BOLD));
        add(replacementOrLabel, cell);

        cell.gridx++;
        cell.fill = BOTH;
        cell.weightx = 0.5;
        cell.anchor = GridBagConstraints.NORTH;
        add(replacementPanel, cell);
    }

    private JRadioButton visibleAssociationRadio(final boolean worldMapTile) {
        return worldMapTile ? worldMapObjectAssociationPanel.getRadio() : associationPanel.getRadio();
    }

    private JPanel buildPropertiesSection() {
        final JPanel section = new JPanel(new BorderLayout(4, 4));
        section.setBorder(createCompoundBorder(createEtchedBorder(), createEmptyBorder(4, 4, 4, 4)));
        propertiesRadio.setFont(propertiesRadio.getFont().deriveFont(BOLD));
        section.add(propertiesRadio, NORTH);

        final JPanel fields = new JPanel(new GridBagLayout());
        final GridBagConstraints label = new GridBagConstraints();
        label.anchor = WEST;
        label.insets = new Insets(5, 8, 5, 6);
        label.gridx = 0;
        label.gridy = 0;

        final GridBagConstraints field = new GridBagConstraints();
        field.anchor = WEST;
        field.fill = HORIZONTAL;
        field.weightx = 1.0;
        field.insets = new Insets(5, 0, 5, 8);
        field.gridx = 1;
        field.gridy = 0;

        fields.add(new JLabel("Type:"), label);
        fields.add(typeCombo, field);

        label.gridy++;
        field.gridy++;
        fields.add(new JLabel("Description:"), label);
        fields.add(descriptionField, field);

        label.gridy++;
        label.gridwidth = 2;
        label.fill = BOTH;
        label.weightx = 1.0;
        label.weighty = 1.0;
        label.insets = new Insets(5, 8, 5, 8);
        fields.add(ownLevelObjectPanel, label);

        label.gridy++;
        fields.add(Box.createGlue(), label);
        section.add(fields, CENTER);

        final JPanel footer = new JPanel(new FlowLayout(FlowLayout.CENTER));
        setButton.setPreferredSize(new Dimension(120, 28));
        footer.add(setButton);
        section.add(footer, SOUTH);
        return section;
    }
}
