package house.x1337.app.smb3.ui.editor.level.menu.scene;

import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.service.LevelSceneService;
import jakarta.annotation.Nonnull;
import jakarta.annotation.PostConstruct;
import lombok.AccessLevel;
import lombok.Getter;

import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.util.Comparator;

import static java.awt.BorderLayout.CENTER;
import static java.awt.BorderLayout.NORTH;
import static java.awt.BorderLayout.SOUTH;
import static javax.swing.BorderFactory.createEmptyBorder;
import static javax.swing.ListSelectionModel.SINGLE_SELECTION;

/**
 * Level &gt; Scene &gt; Set Toad House...: lists the stored scenes that are not the Toad House, and Set makes the
 * selected one the Toad House, in place of the one set before.
 */
@Prototype
@Getter(AccessLevel.PACKAGE)
public final class SetToadHouseWindow extends JDialog {
    static final String TITLE = "Set Toad House";

    private final LevelSceneService levelSceneService;
    private final DefaultListModel<SceneEntry> scenes = new DefaultListModel<>();
    private final JList<SceneEntry> sceneList = new JList<>(scenes);
    private final JButton setButton = new JButton("Set");
    private final JLabel currentLabel = new JLabel();

    record SceneEntry(
        String id,
        String title
    ) {
        @Nonnull
        @Override
        public String toString() {
            return title;
        }
    }

    public SetToadHouseWindow(
        final Frame owner,
        final LevelSceneService levelSceneService
    ) {
        super(owner, TITLE, true);
        this.levelSceneService = levelSceneService;
    }

    @PostConstruct
    void init() {
        currentLabel.setText(levelSceneService.findToadHouseId()
            .map(id -> "The Toad House now: " + levelSceneService.findTitlesById().getOrDefault(id, id))
            .orElse("No level scene is the Toad House yet."));
        levelSceneService.findDefaultTitlesById().entrySet().stream()
            .map(entry -> new SceneEntry(entry.getKey(), entry.getValue()))
            .sorted(Comparator.comparing(SceneEntry::title, String.CASE_INSENSITIVE_ORDER))
            .forEach(scenes::addElement);

        sceneList.setSelectionMode(SINGLE_SELECTION);
        sceneList.addListSelectionListener(e -> setButton.setEnabled(!sceneList.isSelectionEmpty()));
        final JScrollPane scrollPane = new JScrollPane(sceneList);
        scrollPane.setPreferredSize(new Dimension(360, 260));

        setButton.setEnabled(false);
        setButton.addActionListener(e -> setSelected());
        final JButton cancelButton = new JButton("Cancel");
        cancelButton.addActionListener(e -> dispose());
        final JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        buttons.add(setButton);
        buttons.add(cancelButton);

        final JPanel root = new JPanel(new BorderLayout(8, 8));
        root.setBorder(createEmptyBorder(12, 12, 12, 12));
        root.add(currentLabel, NORTH);
        root.add(scrollPane, CENTER);
        root.add(buttons, SOUTH);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setContentPane(root);
        getRootPane().setDefaultButton(setButton);
        pack();
        setMinimumSize(getSize());
        setLocationRelativeTo(getOwner());
    }

    void setSelected() {
        final SceneEntry selected = sceneList.getSelectedValue();
        if (selected == null) {
            return;
        }
        levelSceneService.setToadHouse(selected.id());
        dispose();
    }
}
