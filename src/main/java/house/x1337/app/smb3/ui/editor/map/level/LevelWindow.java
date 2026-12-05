package house.x1337.app.smb3.ui.editor.map.level;

import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.game.map.Level;
import house.x1337.app.smb3.game.map.LevelSpot;
import house.x1337.app.smb3.ui.editor.map.tab.WorldMapEditorTab;
import jakarta.annotation.Nonnull;
import jakarta.annotation.PostConstruct;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import static house.x1337.app.smb3.game.map.LevelNumberOverlay.HIGHEST_NUMBER;
import static house.x1337.app.smb3.game.map.LevelNumberOverlay.LOWEST_NUMBER;
import static java.awt.BorderLayout.CENTER;
import static java.awt.BorderLayout.SOUTH;
import static java.awt.GridBagConstraints.HORIZONTAL;
import static java.awt.GridBagConstraints.WEST;
import static javax.swing.BorderFactory.createEmptyBorder;
import static javax.swing.JOptionPane.WARNING_MESSAGE;
import static javax.swing.JOptionPane.showMessageDialog;

/** Creates, changes or deletes the Level on a level tile or an NPC of a world map: its level scene and number. */
@Prototype
public final class LevelWindow extends JDialog {
    private final WorldMapEditorTab tab;
    private final LevelSpot spot;
    private final WorldMapLevelEditing editing;
    private final Level existing;
    private final JComboBox<SceneChoice> sceneCombo = new JComboBox<>();
    private final JSpinner numberSpinner = new JSpinner();

    public LevelWindow(
        final Frame owner,
        final WorldMapEditorTab tab,
        final LevelSpot spot,
        final WorldMapLevelEditing editing
    ) {
        super(owner, "Level", true);
        this.tab = tab;
        this.spot = spot;
        this.editing = editing;
        this.existing = tab.findLevelAt(spot).orElse(null);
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
        final int number = existing != null && existing.getNumber() != 0 ? existing.getNumber() : tab.nextFreeNumber();
        numberSpinner.setModel(new SpinnerNumberModel(number, LOWEST_NUMBER, HIGHEST_NUMBER, 1));

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setContentPane(buildContent());
        pack();
        setMinimumSize(getSize());
        setLocationRelativeTo(getOwner());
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
        addRow(form, 0, "On:", new JLabel(spot.describe()));
        addRow(form, 1, "Level scene:", sceneCombo);
        addRow(form, 2, "Number:", spot.numbered() ? numberSpinner : readOnlyZero());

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

    private JTextField readOnlyZero() {
        final JTextField zero = new JTextField("0", 4);
        zero.setEditable(false);
        return zero;
    }

    private void save() {
        final Level level = (existing == null ? Level.builder().build() : existing.toBuilder().build());
        level.setWorldMapId(tab.getMapId());
        level.setAnchor(spot.anchor());
        level.setCell(spot.cell());
        level.setLevelSceneId(Optional.ofNullable((SceneChoice) sceneCombo.getSelectedItem())
            .map(SceneChoice::id)
            .orElse(null));
        level.setNumber(spot.numbered() ? (Integer) numberSpinner.getValue() : 0);
        final Optional<String> problem = tab.findLevelProblem(level, spot);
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
}
