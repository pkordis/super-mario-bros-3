package house.x1337.app.smb3.ui.editor.map.level;

import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.game.map.Level;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.service.LevelSceneService;
import house.x1337.app.smb3.ui.editor.map.tab.WorldMapEditorTab;
import jakarta.annotation.Nonnull;
import jakarta.annotation.PostConstruct;
import lombok.AccessLevel;
import lombok.Getter;

import javax.swing.BoxLayout;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import static house.x1337.app.smb3.enumeration.LevelAnchor.NPC;
import static house.x1337.app.smb3.game.map.Level.DEFAULT_TIME;
import static house.x1337.app.smb3.game.map.Level.HIGHEST_TIME;
import static java.awt.BorderLayout.CENTER;
import static java.awt.BorderLayout.NORTH;
import static java.awt.BorderLayout.SOUTH;
import static java.awt.GridBagConstraints.HORIZONTAL;
import static java.awt.GridBagConstraints.WEST;
import static javax.swing.BorderFactory.createEmptyBorder;
import static javax.swing.BorderFactory.createTitledBorder;
import static javax.swing.JOptionPane.WARNING_MESSAGE;
import static javax.swing.JOptionPane.showMessageDialog;

/**
 * The Level of a Hammer Bro variant: the level scene it runs instead of the brothers' own, its time and description,
 * and the brothers it is for, moved between the map's brothers and the associated ones. See kb/world-map-editor.md,
 * "Hammer Bro variants".
 */
@Prototype
@Getter(AccessLevel.PACKAGE)
public final class HammerBroVariantWindow extends JDialog {
    static final String NO_BROTHER_PROBLEM = "Associate at least one brother with the variant.";
    static final String NO_SCENE_PROBLEM = "Choose the level scene the variant starts.";
    private static final int LIST_WIDTH = 300;
    private static final int LIST_HEIGHT = 160;

    private final WorldMapEditorTab tab;
    private final Coordinates cell;
    private final WorldMapLevelEditing editing;
    private final LevelSceneService levelSceneService;
    private final Level existing;
    private final HammerBroVariantAssociations associations;
    private final JComboBox<SceneChoice> sceneCombo = new JComboBox<>();
    private final JSpinner timeSpinner = new JSpinner();
    private final JTextField descriptionField = new JTextField(24);
    private final DefaultListModel<BrotherChoice> availableModel = new DefaultListModel<>();
    private final DefaultListModel<BrotherChoice> associatedModel = new DefaultListModel<>();
    private final JList<BrotherChoice> availableList = new JList<>(availableModel);
    private final JList<BrotherChoice> associatedList = new JList<>(associatedModel);
    private boolean saved;

    public HammerBroVariantWindow(
        final Frame owner,
        final WorldMapEditorTab tab,
        final Coordinates cell,
        final WorldMapLevelEditing editing,
        final LevelSceneService levelSceneService
    ) {
        super(owner, "Hammer Bro Variant", true);
        this.tab = tab;
        this.cell = cell;
        this.editing = editing;
        this.levelSceneService = levelSceneService;
        this.existing = tab.findLevel(NPC, cell).orElse(null);
        this.associations = new HammerBroVariantAssociations(
            tab.findBrotherLevels(),
            existing == null ? List.of() : existing.getBrotherLevelIds()
        );
    }

    @PostConstruct
    void init() {
        sceneChoices().forEach(sceneCombo::addItem);
        sceneCombo.setSelectedItem(null);
        if (existing != null) {
            sceneChoices().stream()
                .filter(choice -> choice.id().equals(existing.getLevelSceneId()))
                .findFirst()
                .ifPresent(sceneCombo::setSelectedItem);
        }
        final int time = existing != null ? existing.getTime() : DEFAULT_TIME;
        timeSpinner.setModel(new SpinnerNumberModel(Math.clamp(time, 0, HIGHEST_TIME), 0, HIGHEST_TIME, 1));
        timeSpinner.setToolTipText("In seconds, or game seconds with the standard level timer; 0 is no limit.");
        descriptionField.setText(
            existing == null || existing.getDescription() == null ? "" : existing.getDescription()
        );
        refreshLists();

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setContentPane(buildContent());
        pack();
        setMinimumSize(getSize());
        setLocationRelativeTo(getOwner());
    }

    /** Moves the brothers selected among the map's to the associated ones. */
    void addSelected() {
        associations.associate(availableList.getSelectedValuesList().stream().map(BrotherChoice::level).toList());
        refreshLists();
    }

    /** Moves the associated brothers selected back among the map's. */
    void removeSelected() {
        associations.dissociate(associatedList.getSelectedValuesList().stream().map(BrotherChoice::level).toList());
        refreshLists();
    }

    /** The variant's Level as the window has it, not yet checked. */
    Level toLevel() {
        final Level level = existing == null ? Level.builder().build() : existing.toBuilder().build();
        level.setWorldMapId(tab.getMapId());
        level.setAnchor(NPC);
        level.setCell(cell);
        level.setNumber(0);
        level.setLevelSceneId(
            Optional.ofNullable((SceneChoice) sceneCombo.getSelectedItem()).map(SceneChoice::id).orElse(null)
        );
        level.setTime((Integer) timeSpinner.getValue());
        level.setDescription(descriptionField.getText().isBlank() ? null : descriptionField.getText().trim());
        level.setBrotherLevelIds(associations.getAssociatedIds());
        level.setType(levelSceneService.findTypeOf(level.getLevelSceneId()));
        return level;
    }

    Optional<String> findProblem(final Level level) {
        if (level.getLevelSceneId() == null) {
            return Optional.of(NO_SCENE_PROBLEM);
        }
        return level.getBrotherLevelIds().isEmpty() ? Optional.of(NO_BROTHER_PROBLEM) : Optional.empty();
    }

    private void refreshLists() {
        availableModel.clear();
        associations.getAvailable().forEach(level -> availableModel.addElement(choiceOf(level)));
        associatedModel.clear();
        associations.getAssociated().forEach(level -> associatedModel.addElement(choiceOf(level)));
    }

    private BrotherChoice choiceOf(final Level level) {
        return new BrotherChoice(level, tab.describeBrotherLevel(level));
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
        addRow(form, 0, "On:", new JLabel("Hammer Bro Variant at col=" + cell.x() + " row=" + cell.y()));
        addRow(form, 1, "Level scene:", sceneCombo);
        addRow(form, 2, "Time:", timeSpinner);
        addRow(form, 3, "Description:", descriptionField);

        final JButton saveButton = new JButton("Save");
        final JButton cancelButton = new JButton("Cancel");
        saveButton.addActionListener(e -> save());
        cancelButton.addActionListener(e -> dispose());
        getRootPane().setDefaultButton(saveButton);
        final JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        buttons.add(saveButton);
        buttons.add(cancelButton);

        final JPanel root = new JPanel(new BorderLayout(8, 8));
        root.setBorder(createEmptyBorder(12, 12, 12, 12));
        root.add(form, NORTH);
        root.add(buildLists(), CENTER);
        root.add(buttons, SOUTH);
        return root;
    }

    private JPanel buildLists() {
        moveOnDoubleClick(availableList, this::addSelected);
        moveOnDoubleClick(associatedList, this::removeSelected);
        final JButton addButton = new JButton("Add >");
        final JButton removeButton = new JButton("< Remove");
        addButton.addActionListener(e -> addSelected());
        removeButton.addActionListener(e -> removeSelected());
        final JPanel moves = new JPanel();
        moves.setLayout(new BoxLayout(moves, BoxLayout.Y_AXIS));
        moves.add(addButton);
        moves.add(removeButton);

        final JPanel lists = new JPanel(new BorderLayout(8, 0));
        final JPanel both = new JPanel(new GridLayout(1, 2, 8, 0));
        both.add(titled("Brothers on this map", availableList));
        both.add(titled("Associated", associatedList));
        lists.add(both, CENTER);
        final JPanel middle = new JPanel(new GridBagLayout());
        middle.add(moves);
        lists.add(middle, BorderLayout.EAST);
        return lists;
    }

    private JComponent titled(final String title, final JList<BrotherChoice> list) {
        final JScrollPane scroll = new JScrollPane(list);
        scroll.setPreferredSize(new Dimension(LIST_WIDTH, LIST_HEIGHT));
        scroll.setBorder(createTitledBorder(title));
        return scroll;
    }

    private void moveOnDoubleClick(final JList<BrotherChoice> list, final Runnable move) {
        list.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(final MouseEvent event) {
                if (event.getClickCount() == 2) {
                    move.run();
                }
            }
        });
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

    private void save() {
        final Level level = toLevel();
        final Optional<String> problem = findProblem(level);
        if (problem.isPresent()) {
            showMessageDialog(this, problem.get(), "Variant Not Saved", WARNING_MESSAGE);
            return;
        }
        editing.save(tab, level);
        saved = true;
        dispose();
    }

    private record SceneChoice(String id, String title) {
        @Nonnull
        @Override
        public String toString() {
            return title;
        }
    }

    record BrotherChoice(Level level, String text) {
        @Nonnull
        @Override
        public String toString() {
            return text;
        }
    }
}
