package house.x1337.app.smb3.ui.editor.map.level;

import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.game.map.Level;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.service.LevelService;
import house.x1337.app.smb3.ui.editor.map.tab.WorldMapEditorTab;
import jakarta.annotation.Nonnull;
import jakarta.annotation.PostConstruct;
import lombok.AccessLevel;
import lombok.Getter;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.GridLayout;
import java.util.Comparator;
import java.util.Set;
import java.util.Optional;

import static house.x1337.app.smb3.enumeration.LevelType.FORTRESS;
import static java.awt.BorderLayout.CENTER;
import static java.awt.BorderLayout.SOUTH;
import static javax.swing.BorderFactory.createEmptyBorder;

/**
 * Chooses the fortress of the map whose clear opens the lock NPC on {@link #lockCell}, or none. It offers the map's
 * stored fortress Levels that open no other lock. The choice changes the tab's Levels; Save Map stores it.
 * See kb/world-map-editor.md, "Locks".
 */
@Prototype
@Getter(AccessLevel.PACKAGE)
public final class LockWindow extends JDialog {
    static final String NONE = "None";

    private final WorldMapEditorTab tab;
    private final Coordinates lockCell;
    private final LevelService levelService;
    private final JComboBox<FortressChoice> fortressCombo = new JComboBox<>();

    public LockWindow(
        final Frame owner,
        final WorldMapEditorTab tab,
        final Coordinates lockCell,
        final LevelService levelService
    ) {
        super(owner, "Lock / Gate", true);
        this.tab = tab;
        this.lockCell = lockCell;
        this.levelService = levelService;
    }

    @PostConstruct
    void init() {
        fortressCombo.addItem(new FortressChoice(null, NONE));
        final Set<String> storedFortressIds = Set.copyOf(levelService.findByWorldMapIdAndType(tab.getMapId(), FORTRESS)
            .stream()
            .map(Level::getId)
            .toList());
        tab.findFortressesFreeFor(lockCell, storedFortressIds).stream()
            .map(level -> new FortressChoice(level, describe(level)))
            .sorted(Comparator.comparing(FortressChoice::title, String.CASE_INSENSITIVE_ORDER))
            .forEach(fortressCombo::addItem);
        final Optional<Level> current = tab.findFortressOpening(lockCell);
        for (int index = 0; index < fortressCombo.getItemCount(); index++) {
            final Level level = fortressCombo.getItemAt(index).level();
            if (current.map(value -> value.equals(level)).orElseGet(() -> level == null)) {
                fortressCombo.setSelectedIndex(index);
            }
        }

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setContentPane(buildContent());
        pack();
        setMinimumSize(getSize());
        setLocationRelativeTo(getOwner());
    }

    void save() {
        final FortressChoice choice = (FortressChoice) fortressCombo.getSelectedItem();
        tab.openLockWith(lockCell, Optional.ofNullable(choice).map(FortressChoice::level).orElse(null));
        dispose();
    }

    private String describe(final Level level) {
        return tab.describeLevel(level) + " (col=" + level.getCell().x() + " row=" + level.getCell().y() + ")";
    }

    private JPanel buildContent() {
        final JPanel form = new JPanel(new GridLayout(0, 2, 8, 6));
        form.add(new JLabel("On:"));
        form.add(new JLabel("Lock at col=" + lockCell.x() + " row=" + lockCell.y()));
        form.add(new JLabel("Opened by fortress:"));
        form.add(fortressCombo);

        final JButton saveButton = new JButton("Save");
        final JButton cancelButton = new JButton("Cancel");
        saveButton.addActionListener(event -> save());
        cancelButton.addActionListener(event -> dispose());
        getRootPane().setDefaultButton(saveButton);
        final JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        buttons.add(saveButton);
        buttons.add(cancelButton);

        final JPanel root = new JPanel(new BorderLayout(8, 8));
        root.setBorder(createEmptyBorder(12, 12, 12, 12));
        root.add(form, CENTER);
        root.add(buttons, SOUTH);
        return root;
    }

    record FortressChoice(Level level, String title) {
        @Nonnull
        @Override
        public String toString() {
            return title;
        }
    }
}
