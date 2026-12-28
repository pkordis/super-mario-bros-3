package house.x1337.app.smb3.ui.editor.level.menu.file;

import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.enumeration.LevelType;
import house.x1337.app.smb3.enumeration.MusicTrack;
import house.x1337.app.smb3.enumeration.ScrollMode;
import house.x1337.app.smb3.enumeration.VerticalScrollMode;
import house.x1337.app.smb3.game.level.scene.LevelScene;
import house.x1337.app.smb3.service.LevelSceneService;
import house.x1337.app.smb3.ui.editor.GameEditorWindow;
import house.x1337.app.smb3.ui.editor.level.tab.LevelSceneEditorTab;
import house.x1337.app.smb3.ui.editor.level.tab.LevelSceneTabs;
import house.x1337.app.smb3.util.factory.LevelSceneEditorTabFactory;

import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.border.TitledBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Frame;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static house.x1337.app.smb3.enumeration.LevelType.DEFAULT;
import static house.x1337.app.smb3.enumeration.LevelType.TOAD_HOUSE;
import static house.x1337.app.smb3.enumeration.VerticalScrollMode.FREE;
import static java.awt.BorderLayout.CENTER;
import static java.awt.BorderLayout.SOUTH;
import static java.awt.GridBagConstraints.HORIZONTAL;
import static java.awt.GridBagConstraints.NORTHWEST;
import static java.awt.GridBagConstraints.WEST;
import static javax.swing.BorderFactory.createEmptyBorder;
import static javax.swing.BorderFactory.createEtchedBorder;
import static javax.swing.BorderFactory.createTitledBorder;
import static javax.swing.JFileChooser.APPROVE_OPTION;
import static javax.swing.JOptionPane.WARNING_MESSAGE;
import static javax.swing.JOptionPane.showMessageDialog;

@Prototype
public final class SaveLevelSceneWindow extends JDialog {
    private final LevelSceneService levelSceneService;
    private final LevelSceneEditorTab tab;

    private final JTextField titleField = new JTextField(28);
    private final JTextArea descriptionArea = new JTextArea(4, 28);
    private final BackgroundMusicComboBox backgroundMusicCombo;
    private final ScrollModeSelection scrollModeSelection;
    private final JComboBox<ScrollMode> scrollModeCombo = new JComboBox<>();
    private final JButton loadTimelineButton = new JButton("Load...");
    private final JLabel timelineStatusLabel = new JLabel();
    private final JComboBox<VerticalScrollMode> verticalScrollModeCombo = new JComboBox<>();
    private final JComboBox<LevelType> sceneTypeCombo = new JComboBox<>();

    public SaveLevelSceneWindow(
        final Frame owner,
        final LevelSceneService levelSceneService,
        final LevelSceneEditorTab tab
    ) {
        super(owner, "Save Scene", true);
        this.levelSceneService = levelSceneService;
        this.tab = tab;
        backgroundMusicCombo = getBean(
            BackgroundMusicComboBox.class,
            getBean(MusicTrackCellRenderer.class)
        );
        backgroundMusicCombo.setSelectedItem(tab.getBackgroundMusic());
        scrollModeSelection = new ScrollModeSelection(
            getBean(CameraTimelineReader.class),
            tab.getScrollMode(),
            tab.getCameraTimeline()
        );
        initScrollModeRow();
        initSceneTypeRow();
        initVerticalScrollModeRow();

        if (tab.getSceneTitle() != null) {
            titleField.setText(tab.getSceneTitle());
        }
        if (tab.getSceneDescription() != null) {
            descriptionArea.setText(tab.getSceneDescription());
        }

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setResizable(false);
        setContentPane(buildContent());
        pack();
        setLocationRelativeTo(owner);
    }

    public static SaveLevelSceneWindow launch(
        final GameEditorWindow owner,
        final LevelSceneEditorTab activeTab
    ) {
        return getBean(
            SaveLevelSceneWindow.class,
            owner,
            getBean(LevelSceneService.class),
            activeTab
        );
    }

    private JPanel buildContent() {
        final JPanel root = new JPanel(new BorderLayout(8, 8));
        root.setBorder(createEmptyBorder(12, 12, 12, 12));
        root.add(buildFormPanel(), CENTER);
        root.add(buildButtonPanel(), SOUTH);
        return root;
    }

    private JPanel buildFormPanel() {
        final JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(createTitledBorder(
            createEtchedBorder(),
            "Scene Properties",
            TitledBorder.LEADING,
            TitledBorder.TOP
        ));

        final GridBagConstraints labelGbc = new GridBagConstraints();
        labelGbc.anchor = NORTHWEST;
        labelGbc.insets = new Insets(6, 8, 5, 6);
        labelGbc.gridx = 0;
        labelGbc.gridy = 0;

        final GridBagConstraints fieldGbc = new GridBagConstraints();
        fieldGbc.anchor = WEST;
        fieldGbc.fill = HORIZONTAL;
        fieldGbc.weightx = 1.0;
        fieldGbc.insets = new Insets(6, 0, 5, 8);
        fieldGbc.gridx = 1;
        fieldGbc.gridy = 0;

        // ID row (read-only)
        form.add(new JLabel("ID:"), labelGbc);
        final String sceneIdText = tab.getSceneId();
        final JLabel idLabel = new JLabel(abbreviate(sceneIdText, 28));
        idLabel.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 11));
        idLabel.setToolTipText(sceneIdText);
        form.add(idLabel, fieldGbc);

        // Title row (required)
        labelGbc.gridy++;
        fieldGbc.gridy++;
        labelGbc.anchor = WEST;
        form.add(new JLabel("<html>Title: <font color='red'>*</font></html>"), labelGbc);
        form.add(titleField, fieldGbc);

        // ── Description row (optional, multi-line) ────────────────────────────
        labelGbc.gridy++;
        fieldGbc.gridy++;
        labelGbc.anchor = NORTHWEST;
        form.add(new JLabel("Description:"), labelGbc);
        descriptionArea.setLineWrap(true);
        descriptionArea.setWrapStyleWord(true);
        final JScrollPane descScroll = new JScrollPane(descriptionArea);
        descScroll.setPreferredSize(new Dimension(260, 80));
        form.add(descScroll, fieldGbc);

        // ── Background music row (optional, none by default) ──────────────────
        labelGbc.gridy++;
        fieldGbc.gridy++;
        labelGbc.anchor = WEST;
        form.add(new JLabel("Background music:"), labelGbc);
        form.add(backgroundMusicCombo, fieldGbc);

        labelGbc.gridy++;
        fieldGbc.gridy++;
        form.add(new JLabel("<html>Scroll mode: <font color='red'>*</font></html>"), labelGbc);
        form.add(scrollModeCombo, fieldGbc);

        labelGbc.gridy++;
        fieldGbc.gridy++;
        form.add(new JLabel("Camera timeline:"), labelGbc);
        final JPanel timelineRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        timelineRow.add(loadTimelineButton);
        timelineRow.add(timelineStatusLabel);
        form.add(timelineRow, fieldGbc);

        labelGbc.gridy++;
        fieldGbc.gridy++;
        form.add(new JLabel("Vertical scroll:"), labelGbc);
        form.add(verticalScrollModeCombo, fieldGbc);

        labelGbc.gridy++;
        fieldGbc.gridy++;
        form.add(new JLabel("Scene type:"), labelGbc);
        sceneTypeCombo.setToolTipText("A fortress scene, and the scenes it leads to, use the fortress sprites");
        form.add(sceneTypeCombo, fieldGbc);

        // ── Required-field legend ─────────────────────────────────────────────
        labelGbc.gridy++;
        labelGbc.anchor = WEST;
        labelGbc.gridwidth = 2;
        labelGbc.insets = new Insets(2, 8, 4, 8);
        final JLabel legend = new JLabel("<html><font color='red'>*</font> required field</html>");
        legend.setFont(legend.getFont().deriveFont(Font.ITALIC, 11f));
        form.add(legend, labelGbc);

        return form;
    }

    private JPanel buildButtonPanel() {
        final JButton saveButton = new JButton("Save");
        final JButton cancelButton = new JButton("Cancel");

        saveButton.addActionListener(e -> save());
        cancelButton.addActionListener(e -> dispose());

        saveButton.setPreferredSize(new Dimension(90, 28));
        cancelButton.setPreferredSize(new Dimension(90, 28));

        final JPanel panel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        panel.add(saveButton);
        panel.add(cancelButton);
        return panel;
    }

    // -------------------------------------------------------------------------
    // Actions
    // -------------------------------------------------------------------------

    private void save() {
        final String title = titleField.getText().trim();
        if (title.isEmpty()) {
            showMessageDialog(
                this,
                "Please enter a title for the scene.",
                "Title Required",
                WARNING_MESSAGE
            );
            titleField.requestFocusInWindow();
            return;
        }

        final String description = descriptionArea.getText().trim();
        final MusicTrack backgroundMusic = backgroundMusicCombo.getSelectedTrack();
        final Optional<String> scrollModeRefusal = scrollModeSelection.refusalToSave();
        if (scrollModeRefusal.isPresent()) {
            showMessageDialog(this, scrollModeRefusal.get(), "Camera Timeline Required", WARNING_MESSAGE);
            loadTimelineButton.requestFocusInWindow();
            return;
        }

        // Apply the entered metadata to the tab before building the LevelScene
        tab.setSceneTitle(title);
        tab.setSceneDescription(description.isEmpty() ? null : description);
        tab.setBackgroundMusic(backgroundMusic);
        tab.setScrollMode(scrollModeSelection.getScrollMode());
        tab.setCameraTimeline(scrollModeSelection.timelineToSave());
        tab.setVerticalScrollMode((VerticalScrollMode) verticalScrollModeCombo.getSelectedItem());
        tab.setSceneType((LevelType) sceneTypeCombo.getSelectedItem());
        // A fortress scene shows its level objects in the fortress colours
        tab.getLevelSceneEditorGrid().repaint();

        final LevelScene levelScene = LevelSceneEditorTabFactory.fromLevelSceneEditor(tab);
        levelScene.setTitle(title);
        levelScene.setDescription(description.isEmpty() ? null : description);
        levelScene.setBackgroundMusic(backgroundMusic);

        levelSceneService.save(levelScene);

        // The tab now holds the stored scene: opening that scene again focuses it, and it shows the new title.
        tab.setSceneId(levelScene.getId());
        getBean(LevelSceneTabs.class).track(tab);

        dispose();
    }

    private void initScrollModeRow() {
        scrollModeSelection.choices().forEach(scrollModeCombo::addItem);
        scrollModeCombo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(
                final JList<?> list,
                final Object value,
                final int index,
                final boolean isSelected,
                final boolean cellHasFocus
            ) {
                final Object label = value instanceof final ScrollMode mode ? mode.getLabel() : value;
                return super.getListCellRendererComponent(list, label, index, isSelected, cellHasFocus);
            }
        });
        scrollModeCombo.setSelectedItem(scrollModeSelection.getScrollMode());
        scrollModeCombo.addActionListener(event -> {
            scrollModeSelection.select((ScrollMode) scrollModeCombo.getSelectedItem());
            refreshTimelineRow();
        });
        loadTimelineButton.addActionListener(event -> loadTimeline());
        timelineStatusLabel.setBorder(createEmptyBorder(0, 8, 0, 0));
        refreshTimelineRow();
    }

    private void initVerticalScrollModeRow() {
        FREE.inEditorOrder().forEach(verticalScrollModeCombo::addItem);
        verticalScrollModeCombo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(
                final JList<?> list,
                final Object value,
                final int index,
                final boolean isSelected,
                final boolean cellHasFocus
            ) {
                final Object label = value instanceof final VerticalScrollMode mode ? mode.getLabel() : value;
                return super.getListCellRendererComponent(list, label, index, isSelected, cellHasFocus);
            }
        });
        verticalScrollModeCombo.setSelectedItem(
            tab.getVerticalScrollMode() == null ? FREE : tab.getVerticalScrollMode()
        );
    }

    /** Offers every scene type but the Toad House, which only the Toad House settings assign. */
    private void initSceneTypeRow() {
        Arrays.stream(LevelType.values())
            .filter(type -> type != TOAD_HOUSE)
            .forEach(sceneTypeCombo::addItem);
        sceneTypeCombo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(
                final JList<?> list,
                final Object value,
                final int index,
                final boolean isSelected,
                final boolean cellHasFocus
            ) {
                final Object label = value instanceof final LevelType type ? labelOf(type) : value;
                return super.getListCellRendererComponent(list, label, index, isSelected, cellHasFocus);
            }
        });
        final LevelType current = tab.getSceneType();
        sceneTypeCombo.setSelectedItem(current == null || current == TOAD_HOUSE ? DEFAULT : current);
    }

    private String labelOf(final LevelType type) {
        final String name = type.name().replace('_', ' ').toLowerCase(Locale.ROOT);
        return Character.toUpperCase(name.charAt(0)) + name.substring(1);
    }

    private void refreshTimelineRow() {
        final boolean loadable = scrollModeSelection.isTimelineLoadable();
        loadTimelineButton.setEnabled(loadable);
        timelineStatusLabel.setEnabled(loadable);
        timelineStatusLabel.setText(scrollModeSelection.describeTimeline());
    }

    private void loadTimeline() {
        final JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Load Camera Timeline");
        fileChooser.setFileFilter(new FileNameExtensionFilter("Camera timelines (*.json)", "json"));
        fileChooser.setAcceptAllFileFilterUsed(false);
        if (fileChooser.showOpenDialog(this) != APPROVE_OPTION) {
            return;
        }
        scrollModeSelection.load(fileChooser.getSelectedFile().toPath()).ifPresent(reason -> showMessageDialog(
            this,
            reason,
            "Cannot Load Camera Timeline",
            WARNING_MESSAGE
        ));
        refreshTimelineRow();
    }

    /**
     * Shortens {@code value} to at most {@code maxLength} characters by keeping
     * a prefix and suffix joined with an ellipsis. Returns the original string
     * unchanged when it already fits.
     */
    private static String abbreviate(
        final String value,
        final int maxLength
    ) {
        if (value == null || value.length() <= maxLength) {
            return value;
        }
        final int half = maxLength / 2;
        return value.substring(0, half) + "…" + value.substring(value.length() - half);
    }
}
