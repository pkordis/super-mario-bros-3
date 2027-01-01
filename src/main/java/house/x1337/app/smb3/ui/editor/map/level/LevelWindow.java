package house.x1337.app.smb3.ui.editor.map.level;

import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.enumeration.ItemType;
import house.x1337.app.smb3.enumeration.LevelType;
import house.x1337.app.smb3.enumeration.ToadHouseTreasureMode;
import house.x1337.app.smb3.enumeration.ToadHouseType;
import house.x1337.app.smb3.game.map.Level;
import house.x1337.app.smb3.game.map.LevelSpot;
import house.x1337.app.smb3.game.map.ToadHouseTreasure;
import house.x1337.app.smb3.service.InventoryItemService;
import house.x1337.app.smb3.service.LevelSceneService;
import house.x1337.app.smb3.ui.editor.map.tab.WorldMapEditorTab;
import jakarta.annotation.Nonnull;
import jakarta.annotation.PostConstruct;
import lombok.AccessLevel;
import lombok.Getter;

import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import static house.x1337.app.smb3.game.map.Level.DEFAULT_TIME;
import static house.x1337.app.smb3.game.map.Level.HIGHEST_TIME;
import static house.x1337.app.smb3.game.map.LevelNumberOverlay.HIGHEST_NUMBER;
import static house.x1337.app.smb3.game.map.LevelNumberOverlay.LOWEST_NUMBER;
import static house.x1337.app.smb3.game.map.ToadHouseTreasure.CHESTS;
import static java.awt.BorderLayout.CENTER;
import static java.awt.BorderLayout.SOUTH;
import static java.awt.GridBagConstraints.HORIZONTAL;
import static java.awt.GridBagConstraints.WEST;
import static javax.swing.BorderFactory.createEmptyBorder;
import static javax.swing.JOptionPane.WARNING_MESSAGE;
import static javax.swing.JOptionPane.showMessageDialog;

/**
 * Creates, changes or deletes the Level on a level tile or an NPC of a world map: its level scene, number, time and
 * description.
 * On a Toad House it also sets what the chests give, an item per chest or by house type; the house has no time, and
 * its scene is the Toad House scene, not a choice.
 * See kb/world-map-editor.md, "Levels".
 */
@Prototype
@Getter(AccessLevel.PACKAGE)
public final class LevelWindow extends JDialog {
    static final String NO_ITEM = "(empty)";
    static final String NO_TOAD_HOUSE = "(none set)";
    static final String NO_TOAD_HOUSE_PROBLEM =
        "No level scene is the Toad House yet. Use Level > Scene > Set Toad House... to pick one.";

    private final WorldMapEditorTab tab;
    private final LevelSpot spot;
    private final WorldMapLevelEditing editing;
    private final InventoryItemService inventoryItemService;
    private final LevelSceneService levelSceneService;
    private final Level existing;
    private final JComboBox<SceneChoice> sceneCombo = new JComboBox<>();
    private final JSpinner numberSpinner = new JSpinner();
    private final JSpinner timeSpinner = new JSpinner();
    private final JTextField descriptionField = new JTextField(24);
    private final JComboBox<ToadHouseTreasureMode> modeCombo = new JComboBox<>(ToadHouseTreasureMode.values());
    private final JComboBox<ToadHouseType> typeCombo = new JComboBox<>();
    private final List<JComboBox<ItemChoice>> chestCombos = new ArrayList<>();
    private String toadHouseSceneId;

    public LevelWindow(
        final Frame owner,
        final WorldMapEditorTab tab,
        final LevelSpot spot,
        final WorldMapLevelEditing editing,
        final InventoryItemService inventoryItemService,
        final LevelSceneService levelSceneService
    ) {
        super(owner, "Level", true);
        this.tab = tab;
        this.spot = spot;
        this.editing = editing;
        this.inventoryItemService = inventoryItemService;
        this.levelSceneService = levelSceneService;
        this.existing = tab.findLevelAt(spot).orElse(null);
    }

    @PostConstruct
    void init() {
        toadHouseSceneId = levelSceneService.findToadHouseId().orElse(null);
        sceneChoices().forEach(sceneCombo::addItem);
        sceneCombo.setSelectedItem(null);
        if (existing != null) {
            sceneChoices().stream()
                .filter(choice -> choice.id().equals(existing.getLevelSceneId()))
                .findFirst()
                .ifPresent(sceneCombo::setSelectedItem);
        }
        final int number = existing != null && existing.getNumber() != 0 ? existing.getNumber() : tab.nextFreeNumber();
        numberSpinner.setModel(new SpinnerNumberModel(number, LOWEST_NUMBER, HIGHEST_NUMBER, 1));
        final int time = existing != null ? existing.getTime() : DEFAULT_TIME;
        timeSpinner.setModel(new SpinnerNumberModel(Math.clamp(time, 0, HIGHEST_TIME), 0, HIGHEST_TIME, 1));
        timeSpinner.setToolTipText("In seconds, or game seconds with the standard level timer; 0 is no limit.");
        descriptionField.setText(
            existing == null || existing.getDescription() == null ? "" : existing.getDescription()
        );
        descriptionField.setToolTipText("What the level is about; optional.");
        initTreasure();

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setContentPane(buildContent());
        pack();
        setMinimumSize(getSize());
        setLocationRelativeTo(getOwner());
    }

    private void initTreasure() {
        for (final ToadHouseType type : ToadHouseType.values()) {
            typeCombo.addItem(type);
        }
        typeCombo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(
                final JList<?> list,
                final Object value,
                final int index,
                final boolean isSelected,
                final boolean cellHasFocus
            ) {
                final ToadHouseType type = (ToadHouseType) value;
                final Component component = super.getListCellRendererComponent(
                    list, type == null ? "" : type.getLabel(), index, isSelected, cellHasFocus);
                component.setEnabled(type == null || isAvailable(type));
                return component;
            }
        });
        final List<ItemChoice> items = new ArrayList<>();
        items.add(new ItemChoice(null));
        inventoryItemService.getOnboarded().forEach(item -> items.add(new ItemChoice(item)));
        for (int chest = 0; chest < CHESTS; chest++) {
            final JComboBox<ItemChoice> combo = new JComboBox<>(items.toArray(ItemChoice[]::new));
            chestCombos.add(combo);
        }
        final ToadHouseTreasure treasure = existing != null && existing.getToadHouseTreasure() != null
            ? existing.getToadHouseTreasure()
            : ToadHouseTreasure.STANDARD;
        modeCombo.setSelectedItem(treasure.mode());
        typeCombo.setSelectedItem(treasure.type() == null ? ToadHouseTreasure.STANDARD.type() : treasure.type());
        for (int chest = 0; chest < CHESTS; chest++) {
            final ItemType item = treasure.chestItems() != null && chest < treasure.chestItems().size()
                ? treasure.chestItems().get(chest)
                : null;
            chestCombos.get(chest).setSelectedItem(new ItemChoice(item));
        }
        modeCombo.addActionListener(event -> showMode());
        showMode();
    }

    private boolean isAvailable(final ToadHouseType type) {
        return type.isAvailable(inventoryItemService::isOnboarded);
    }

    private void showMode() {
        final boolean byChest = modeCombo.getSelectedItem() == ToadHouseTreasureMode.BY_CHEST;
        typeCombo.setEnabled(!byChest);
        chestCombos.forEach(combo -> combo.setEnabled(byChest));
    }

    private List<SceneChoice> sceneChoices() {
        return tab.getLevelSceneTitles()
            .entrySet()
            .stream()
            .map(entry -> new SceneChoice(entry.getKey(), entry.getValue()))
            .sorted(Comparator.comparing(SceneChoice::title, String.CASE_INSENSITIVE_ORDER))
            .toList();
    }

    private JPanel buildContent() {
        final JPanel form = new JPanel(new GridBagLayout());
        int row = 0;
        addRow(form, row++, "On:", new JLabel(spot.describe()));
        addRow(form, row++, "Level scene:", spot.toadHouse() ? toadHouseScene() : sceneCombo);
        addRow(form, row++, "Number:", spot.numbered() ? numberSpinner : readOnlyZero());
        addRow(form, row++, "Time:", spot.toadHouse() ? readOnlyZero() : timeSpinner);
        addRow(form, row++, "Description:", descriptionField);
        if (spot.toadHouse()) {
            addRow(form, row++, "Chests:", modeCombo);
            addRow(form, row++, "House type:", typeCombo);
            for (int chest = 0; chest < CHESTS; chest++) {
                addRow(form, row++, "Chest " + (chest + 1) + ":", chestCombos.get(chest));
            }
        }

        final JButton saveButton = new JButton("Save");
        final JButton deleteButton = new JButton("Delete Level");
        final JButton cancelButton = new JButton("Cancel");
        saveButton.addActionListener(e -> save());
        deleteButton.addActionListener(e -> delete());
        deleteButton.setEnabled(existing != null);
        cancelButton.addActionListener(e -> dispose());
        getRootPane().setDefaultButton(saveButton);
        final JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        buttons.add(saveButton);
        buttons.add(deleteButton);
        buttons.add(cancelButton);

        final JPanel root = new JPanel(new BorderLayout(8, 8));
        root.setBorder(createEmptyBorder(12, 12, 12, 12));
        root.add(form, CENTER);
        root.add(buttons, SOUTH);
        return root;
    }

    private void addRow(final JPanel form, final int row, final String label, final JComponent field) {
        final GridBagConstraints labelConstraints = new GridBagConstraints();
        labelConstraints.anchor = WEST;
        labelConstraints.insets = new Insets(6, 8, 5, 6);
        labelConstraints.gridx = 0;
        labelConstraints.gridy = row;
        form.add(new JLabel(label), labelConstraints);
        final GridBagConstraints fieldConstraints = new GridBagConstraints();
        fieldConstraints.anchor = WEST;
        fieldConstraints.fill = HORIZONTAL;
        fieldConstraints.weightx = 1.0;
        fieldConstraints.insets = new Insets(6, 0, 5, 8);
        fieldConstraints.gridx = 1;
        fieldConstraints.gridy = row;
        form.add(field, fieldConstraints);
    }

    private JTextField toadHouseScene() {
        final String title = toadHouseSceneId == null
            ? NO_TOAD_HOUSE
            : tab.getLevelSceneTitles().getOrDefault(toadHouseSceneId, toadHouseSceneId);
        final JTextField scene = new JTextField(title);
        scene.setEditable(false);
        scene.setToolTipText("Every Toad House runs the Toad House scene.");
        return scene;
    }

    private JTextField readOnlyZero() {
        final JTextField zero = new JTextField("0", 4);
        zero.setEditable(false);
        return zero;
    }

    /** The Level as the window has it, not yet checked. */
    Level toLevel() {
        final Level level = (existing == null ? Level.builder().build() : existing.toBuilder().build());
        level.setWorldMapId(tab.getMapId());
        level.setAnchor(spot.anchor());
        level.setCell(spot.cell());
        level.setLevelSceneId(spot.toadHouse()
            ? toadHouseSceneId
            : Optional.ofNullable((SceneChoice) sceneCombo.getSelectedItem()).map(SceneChoice::id).orElse(null));
        level.setNumber(spot.numbered() ? (Integer) numberSpinner.getValue() : 0);
        level.setTime(spot.toadHouse() ? 0 : (Integer) timeSpinner.getValue());
        level.setToadHouseTreasure(spot.toadHouse() ? toTreasure() : null);
        level.setDescription(descriptionField.getText().isBlank() ? null : descriptionField.getText().trim());
        level.setType(spot.toadHouse() ? LevelType.TOAD_HOUSE : levelSceneService.findTypeOf(level.getLevelSceneId()));
        return level;
    }

    /** What keeps the chests' choice from being saved, or empty when nothing does. */
    Optional<String> findTreasureProblem() {
        if (!spot.toadHouse() || modeCombo.getSelectedItem() != ToadHouseTreasureMode.BY_TYPE) {
            return Optional.empty();
        }
        final ToadHouseType type = (ToadHouseType) typeCombo.getSelectedItem();
        return type == null || isAvailable(type)
            ? Optional.empty()
            : Optional.of("None of the items of a " + type.getLabel() + " house has been imported yet.");
    }

    private ToadHouseTreasure toTreasure() {
        final List<ItemType> chestItems = new ArrayList<>();
        chestCombos.forEach(combo -> chestItems.add(((ItemChoice) combo.getSelectedItem()).item()));
        return new ToadHouseTreasure(
            (ToadHouseTreasureMode) modeCombo.getSelectedItem(),
            chestItems,
            (ToadHouseType) typeCombo.getSelectedItem()
        );
    }

    private void save() {
        final Level level = toLevel();
        final Optional<String> problem = (spot.toadHouse() && level.getLevelSceneId() == null
            ? Optional.of(NO_TOAD_HOUSE_PROBLEM)
            : tab.findLevelProblem(level, spot)).or(this::findTreasureProblem);
        if (problem.isPresent()) {
            showMessageDialog(this, problem.get(), "Level Not Saved", WARNING_MESSAGE);
            return;
        }
        editing.save(tab, level);
        dispose();
    }

    private void delete() {
        if (editing.confirmAndDelete(tab, List.of(existing))) {
            tab.dropLevel(existing);
            dispose();
        }
    }

    private record SceneChoice(String id, String title) {
        @Nonnull
        @Override
        public String toString() {
            return title;
        }
    }

    record ItemChoice(ItemType item) {
        @Nonnull
        @Override
        public String toString() {
            return item == null ? NO_ITEM : item.getLabel();
        }
    }
}
