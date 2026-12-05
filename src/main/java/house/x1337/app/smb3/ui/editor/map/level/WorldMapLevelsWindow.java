package house.x1337.app.smb3.ui.editor.map.level;

import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.game.map.Level;
import house.x1337.app.smb3.service.LevelSceneService;
import house.x1337.app.smb3.ui.editor.level.tab.LevelSceneTabs;
import house.x1337.app.smb3.ui.editor.map.tab.WorldMapEditorTab;
import jakarta.annotation.PostConstruct;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.util.List;

import static java.awt.BorderLayout.CENTER;
import static java.awt.BorderLayout.SOUTH;
import static javax.swing.BorderFactory.createEmptyBorder;
import static javax.swing.JOptionPane.WARNING_MESSAGE;
import static javax.swing.JOptionPane.showMessageDialog;
import static javax.swing.ListSelectionModel.SINGLE_SELECTION;

/** Map &gt; Levels...: the active map's Levels, to open the scene a Level starts or to delete the Level. */
@Prototype
public final class WorldMapLevelsWindow extends JDialog {
    private final WorldMapEditorTab tab;
    private final WorldMapLevelEditing editing;
    private final LevelSceneService levelSceneService;
    private final LevelSceneTabs levelSceneTabs;
    private final WorldMapLevelsTableModel model;
    private final JTable table;

    public WorldMapLevelsWindow(
        final Frame owner,
        final WorldMapEditorTab tab,
        final WorldMapLevelEditing editing,
        final LevelSceneService levelSceneService,
        final LevelSceneTabs levelSceneTabs
    ) {
        super(owner, "Levels", true);
        this.tab = tab;
        this.editing = editing;
        this.levelSceneService = levelSceneService;
        this.levelSceneTabs = levelSceneTabs;
        editing.refreshSceneTitles(tab);
        this.model = new WorldMapLevelsTableModel(tab);
        this.table = new JTable(model);
    }

    @PostConstruct
    void init() {
        table.setSelectionMode(SINGLE_SELECTION);
        table.setFillsViewportHeight(true);
        final JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setPreferredSize(new Dimension(560, 260));

        final JButton openButton = new JButton("Open Scene");
        final JButton deleteButton = new JButton("Delete");
        final JButton closeButton = new JButton("Close");
        openButton.addActionListener(e -> openScene());
        deleteButton.addActionListener(e -> deleteSelected());
        closeButton.addActionListener(e -> dispose());
        final JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        buttons.add(openButton);
        buttons.add(deleteButton);
        buttons.add(closeButton);

        final JPanel root = new JPanel(new BorderLayout(8, 8));
        root.setBorder(createEmptyBorder(12, 12, 12, 12));
        root.add(scrollPane, CENTER);
        root.add(buttons, SOUTH);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setContentPane(root);
        pack();
        setMinimumSize(getSize());
        setLocationRelativeTo(getOwner());
    }

    private Level selectedLevel() {
        final int row = table.getSelectedRow();
        return row < 0 ? null : model.getLevelAt(table.convertRowIndexToModel(row));
    }

    private void openScene() {
        final Level level = selectedLevel();
        if (level == null) {
            return;
        }
        levelSceneService.findById(level.getLevelSceneId()).ifPresentOrElse(
            scene -> {
                dispose();
                levelSceneTabs.open(scene);
            },
            () -> showMessageDialog(this, "The level scene no longer exists.", "Missing Scene", WARNING_MESSAGE)
        );
    }

    private void deleteSelected() {
        final Level level = selectedLevel();
        if (level != null && editing.confirmAndDelete(tab, List.of(level))) {
            tab.dropLevel(level);
            model.reload();
        }
    }
}
