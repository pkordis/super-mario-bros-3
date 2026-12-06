package house.x1337.app.smb3.ui.editor.map.object;

import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.enumeration.WorldMapObjectTypeSingleTiled;
import house.x1337.app.smb3.model.repository.WorldMapObjectRecord;
import house.x1337.app.smb3.ui.editor.component.CustomDataTablePanel;
import house.x1337.app.smb3.ui.editor.level.levelobject.create.CustomLevelObjectTileEditorPanel;
import jakarta.annotation.Nonnull;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSplitPane;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static java.awt.BorderLayout.CENTER;
import static java.awt.BorderLayout.NORTH;
import static java.awt.BorderLayout.SOUTH;
import static java.awt.GridBagConstraints.HORIZONTAL;
import static java.awt.GridBagConstraints.WEST;
import static javax.swing.BorderFactory.createEmptyBorder;
import static javax.swing.BorderFactory.createTitledBorder;

/** Map > Create Custom Map Object...: the type, description and custom data of a new map object made from a PNG. */
@Prototype
public final class CreateCustomWorldMapObjectWindow extends JDialog {
    private static final String NO_TYPE_LABEL = "- Select Type -";

    private final WorldMapObjectCreation creation = getBean(WorldMapObjectCreation.class);
    private final JComboBox<TypeChoice> objectTypeCombo = new JComboBox<>();
    private final JTextField descriptionField = new JTextField(20);
    private final JButton createButton = new JButton("Create");
    private int[] originalArgbData;
    private CustomLevelObjectTileEditorPanel tileEditorPanel;
    private CustomDataTablePanel customDataPanel;

    public CreateCustomWorldMapObjectWindow(final JFrame parent) {
        super(parent);
    }

    public void render(final int[] originalArgbData) {
        this.originalArgbData = originalArgbData;
        tileEditorPanel = getBean(CustomLevelObjectTileEditorPanel.class);
        tileEditorPanel.render(originalArgbData);
        customDataPanel = getBean(CustomDataTablePanel.class);
        customDataPanel.render("Custom Data");
        objectTypeCombo.addItem(new TypeChoice(null));
        creation.getCreatableTypes().forEach(type -> objectTypeCombo.addItem(new TypeChoice(type)));
        objectTypeCombo.addItemListener(event -> updateCreateButton());

        setTitle("Create Custom Map Object - Single Tiled");
        setModal(true);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setResizable(true);

        final JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, buildLeftPanel(), customDataPanel);
        split.setDividerLocation(380);
        split.setResizeWeight(0.5);

        final JPanel content = new JPanel(new BorderLayout(10, 10));
        content.setBorder(createEmptyBorder(10, 10, 10, 10));
        content.add(split, CENTER);
        content.add(buildFooter(), SOUTH);
        setContentPane(content);
        setMinimumSize(new Dimension(750, 520));
        pack();
        setLocationRelativeTo(getParent());
        updateCreateButton();
    }

    private JPanel buildLeftPanel() {
        final JPanel properties = new JPanel(new GridBagLayout());
        properties.setBorder(createTitledBorder("Object Properties"));
        final GridBagConstraints label = new GridBagConstraints();
        label.anchor = WEST;
        label.insets = new Insets(5, 8, 5, 6);
        final GridBagConstraints field = new GridBagConstraints();
        field.anchor = WEST;
        field.fill = HORIZONTAL;
        field.weightx = 1.0;
        field.insets = new Insets(5, 0, 5, 8);
        field.gridx = 1;
        properties.add(new JLabel("Object Type:"), label);
        properties.add(objectTypeCombo, field);
        label.gridy = 1;
        field.gridy = 1;
        properties.add(new JLabel("Description:"), label);
        properties.add(descriptionField, field);

        final JPanel editor = new JPanel(new BorderLayout());
        editor.setBorder(createTitledBorder("Tile Editor (click to set transparency)"));
        editor.add(tileEditorPanel, CENTER);

        final JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.add(properties, NORTH);
        panel.add(editor, CENTER);
        return panel;
    }

    private JPanel buildFooter() {
        final JButton cancelButton = new JButton("Cancel");
        cancelButton.addActionListener(event -> dispose());
        createButton.addActionListener(event -> handleCreate());
        final JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        footer.add(createButton);
        footer.add(cancelButton);
        return footer;
    }

    private void handleCreate() {
        final WorldMapObjectTypeSingleTiled type = selectedType();
        if (type == null || customDataPanel.warnAboutDuplicateKeys(this)) {
            return;
        }
        final String description = descriptionField.getText().trim();
        final WorldMapObjectRecord record;
        try {
            record = creation.create(
                type,
                description.isEmpty() ? null : description,
                originalArgbData,
                tileEditorPanel.getWorkingPixels(),
                customDataPanel.getData()
            );
        } catch (final IllegalArgumentException exception) {
            JOptionPane.showMessageDialog(this, exception.getMessage(), "Invalid Type", JOptionPane.ERROR_MESSAGE);
            return;
        }
        JOptionPane.showMessageDialog(
            this,
            "Custom map object created successfully.\nTile ID: " + record.getId(),
            "Success",
            JOptionPane.INFORMATION_MESSAGE
        );
        dispose();
    }

    private WorldMapObjectTypeSingleTiled selectedType() {
        final TypeChoice choice = (TypeChoice) objectTypeCombo.getSelectedItem();
        return choice == null ? null : choice.type();
    }

    private void updateCreateButton() {
        createButton.setEnabled(selectedType() != null);
    }

    private record TypeChoice(WorldMapObjectTypeSingleTiled type) {
        @Nonnull
        @Override
        public String toString() {
            return type == null ? NO_TYPE_LABEL : type.getLabel();
        }
    }
}
