package house.x1337.app.smb3.ui.editor.map.menu.file;

import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.enumeration.MusicTrack;
import house.x1337.app.smb3.ui.editor.level.menu.file.MusicTrackCellRenderer;
import house.x1337.app.smb3.ui.editor.map.tab.WorldMapEditorTab;
import house.x1337.app.smb3.ui.editor.map.tab.WorldMapTabs;
import jakarta.annotation.PostConstruct;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

import static house.x1337.app.smb3.enumeration.GameContext.WORLD_MAP;
import static house.x1337.app.smb3.ui.model.MusicChoicesComboBoxModel.forContext;
import static java.awt.BorderLayout.CENTER;
import static java.awt.BorderLayout.SOUTH;
import static java.awt.GridBagConstraints.BOTH;
import static java.awt.GridBagConstraints.HORIZONTAL;
import static java.awt.GridBagConstraints.NONE;
import static java.awt.GridBagConstraints.NORTHWEST;
import static java.awt.GridBagConstraints.WEST;
import static java.lang.Math.clamp;
import static javax.swing.BorderFactory.createEmptyBorder;
import static javax.swing.JOptionPane.WARNING_MESSAGE;
import static javax.swing.JOptionPane.showMessageDialog;

/**
 * Asks for the map's world number ({@value #FIRST_WORLD} to {@value #LAST_WORLD}), title (required), description and
 * background music, then stores it. A map without a number yet starts at {@value #FIRST_WORLD}.
 */
@Prototype
public final class SaveWorldMapWindow extends JDialog {
    static final int FIRST_WORLD = 1;
    static final int LAST_WORLD = 9;

    private final WorldMapTabs worldMapTabs;
    private final WorldMapEditorTab tab;
    private final JTextField titleField = new JTextField(28);
    private final JTextArea descriptionArea = new JTextArea(4, 28);
    private final JComboBox<MusicTrack> musicCombo = new JComboBox<>(forContext(WORLD_MAP));
    private final SpinnerNumberModel numberModel = new SpinnerNumberModel(FIRST_WORLD, FIRST_WORLD, LAST_WORLD, 1);
    private final JSpinner numberSpinner = new JSpinner(numberModel);

    public SaveWorldMapWindow(
        final Frame owner,
        final WorldMapTabs worldMapTabs
    ) {
        super(owner);
        this.worldMapTabs = worldMapTabs;
        this.tab = worldMapTabs.getActiveTab();
    }

    @PostConstruct
    void init() {
        setModal(true);
        setTitle("Save Map");
        numberModel.setValue(clamp(tab.getMapNumber(), FIRST_WORLD, LAST_WORLD));
        titleField.setText(tab.getMapTitle() != null ? tab.getMapTitle() : "");
        descriptionArea.setText(tab.getMapDescription() != null ? tab.getMapDescription() : "");
        descriptionArea.setLineWrap(true);
        descriptionArea.setWrapStyleWord(true);
        musicCombo.setRenderer(new MusicTrackCellRenderer());
        musicCombo.setSelectedItem(tab.getBackgroundMusic());

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setResizable(false);
        setContentPane(buildContent());
        pack();
        setMinimumSize(getSize());
        setLocationRelativeTo(getOwner());
    }

    private JPanel buildContent() {
        final JPanel form = new JPanel(new GridBagLayout());
        final GridBagConstraints label = new GridBagConstraints();
        label.anchor = WEST;
        label.insets = new Insets(6, 8, 5, 6);
        label.gridx = 0;
        final GridBagConstraints field = new GridBagConstraints();
        field.anchor = WEST;
        field.fill = HORIZONTAL;
        field.weightx = 1.0;
        field.insets = new Insets(6, 0, 5, 8);
        field.gridx = 1;

        label.gridy = 0;
        field.gridy = 0;
        form.add(new JLabel("World:"), label);
        field.fill = NONE;
        form.add(numberSpinner, field);

        label.gridy = 1;
        field.gridy = 1;
        field.fill = HORIZONTAL;
        form.add(new JLabel("<html>Title: <font color='red'>*</font></html>"), label);
        form.add(titleField, field);

        label.gridy = 2;
        field.gridy = 2;
        label.anchor = NORTHWEST;
        form.add(new JLabel("Description:"), label);
        final JScrollPane descriptionScroll = new JScrollPane(descriptionArea);
        descriptionScroll.setPreferredSize(new Dimension(260, 80));
        field.fill = BOTH;
        field.weighty = 1.0;
        form.add(descriptionScroll, field);

        label.gridy = 3;
        field.gridy = 3;
        field.fill = HORIZONTAL;
        field.weighty = 0.0;
        label.anchor = WEST;
        form.add(new JLabel("Background music:"), label);
        form.add(musicCombo, field);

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
        root.add(form, CENTER);
        root.add(buttons, SOUTH);
        return root;
    }

    private void save() {
        final String title = titleField.getText().trim();
        if (title.isEmpty()) {
            showMessageDialog(this, "Please enter a title for the map.", "Title Required", WARNING_MESSAGE);
            titleField.requestFocusInWindow();
            return;
        }
        final String description = descriptionArea.getText().trim();
        worldMapTabs.save(
            tab,
            numberModel.getNumber().intValue(),
            title,
            description.isEmpty() ? null : description,
            (MusicTrack) musicCombo.getSelectedItem()
        );
        dispose();
    }
}
