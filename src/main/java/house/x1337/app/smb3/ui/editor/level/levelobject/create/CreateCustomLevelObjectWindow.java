package house.x1337.app.smb3.ui.editor.level.levelobject.create;

import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.enumeration.LevelObjectTypeSingleTiled;
import house.x1337.app.smb3.model.game.ColorVariant;
import house.x1337.app.smb3.model.game.ColorVariantKey;
import house.x1337.app.smb3.model.repository.LevelObjectRecord;
import house.x1337.app.smb3.ui.editor.component.ColorVariantComboBox;
import house.x1337.app.smb3.ui.editor.component.ColorVariantGuard;
import house.x1337.app.smb3.ui.editor.component.CustomDataTablePanel;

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
import java.util.Map;

import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static house.x1337.app.smb3.enumeration.LevelObjectTypeSingleTiled.values;
import static house.x1337.app.smb3.model.game.ColorVariantKey.Kind.LEVEL_OBJECT;
import static java.awt.BorderLayout.CENTER;
import static java.awt.BorderLayout.SOUTH;
import static java.awt.GridBagConstraints.HORIZONTAL;
import static java.awt.GridBagConstraints.WEST;
import static java.util.Arrays.stream;
import static java.util.Comparator.comparing;
import static javax.swing.BorderFactory.createEmptyBorder;
import static javax.swing.BorderFactory.createTitledBorder;

@Prototype
public final class CreateCustomLevelObjectWindow extends JDialog {
    private static final String NO_TYPE_LABEL = "- Select Type -";

    private final LevelObjectCreation levelObjectCreation = getBean(LevelObjectCreation.class);
    private final ColorVariantGuard colorVariantGuard = getBean(ColorVariantGuard.class);
    private final ColorVariantComboBox variantCombo = new ColorVariantComboBox();
    private final JComboBox<String> objectTypeCombo = buildObjectTypeCombo();
    private final JTextField descriptionField = new JTextField(20);
    private int[] originalArgbData;
    private CustomLevelObjectTileEditorPanel tileEditorPanel;
    private CustomDataTablePanel customDataPanel;

    // Actions
    private final JButton createButton = new JButton("Create");
    private final JButton cancelButton = new JButton("Cancel");

    public CreateCustomLevelObjectWindow(final JFrame parent) {
        super(parent);
    }

    public void render(final int[] originalArgbData) {
        this.originalArgbData = originalArgbData;
        this.tileEditorPanel = getBean(CustomLevelObjectTileEditorPanel.class);
        this.tileEditorPanel.render(originalArgbData);
        this.customDataPanel = getBean(CustomDataTablePanel.class);
        this.customDataPanel.render("Custom Data");
        setTitle("Create Custom Level Object – Single Tiled");
        setModal(true);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setResizable(true);

        final JPanel content = new JPanel(new BorderLayout(10, 10));
        content.setBorder(createEmptyBorder(10, 10, 10, 10));

        // Main content with three sections
        final JSplitPane mainSplit = new JSplitPane(
            JSplitPane.HORIZONTAL_SPLIT,
            buildLeftPanel(),
            customDataPanel
        );
        mainSplit.setDividerLocation(380);
        mainSplit.setResizeWeight(0.5);

        content.add(mainSplit, CENTER);
        content.add(buildFooter(), SOUTH);

        setContentPane(content);
        setMinimumSize(new Dimension(750, 520));
        pack();
        setLocationRelativeTo(getParent());

        updateCreateButtonState();
    }

    private JPanel buildLeftPanel() {
        final JPanel panel = new JPanel(new BorderLayout(8, 8));

        // Object properties section
        final JPanel propertiesPanel = buildPropertiesPanel();

        // Tile editor section
        final JPanel editorContainer = new JPanel(new BorderLayout());
        editorContainer.setBorder(createTitledBorder("Tile Editor (click to set transparency)"));
        editorContainer.add(tileEditorPanel, CENTER);

        panel.add(propertiesPanel, BorderLayout.NORTH);
        panel.add(editorContainer, CENTER);

        return panel;
    }

    private JPanel buildPropertiesPanel() {
        final JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(createTitledBorder("Object Properties"));

        final GridBagConstraints labelGbc = new GridBagConstraints();
        labelGbc.anchor = WEST;
        labelGbc.insets = new Insets(5, 8, 5, 6);
        labelGbc.gridx = 0;
        labelGbc.gridy = 0;

        final GridBagConstraints fieldGbc = new GridBagConstraints();
        fieldGbc.anchor = WEST;
        fieldGbc.fill = HORIZONTAL;
        fieldGbc.weightx = 1.0;
        fieldGbc.insets = new Insets(5, 0, 5, 8);
        fieldGbc.gridx = 1;
        fieldGbc.gridy = 0;

        panel.add(new JLabel("Object Type:"), labelGbc);
        objectTypeCombo.addItemListener(e -> updateCreateButtonState());
        objectTypeCombo.addItemListener(e -> offerFreeVariants());
        panel.add(objectTypeCombo, fieldGbc);

        labelGbc.gridy++;
        fieldGbc.gridy++;
        panel.add(new JLabel("Description:"), labelGbc);
        panel.add(descriptionField, fieldGbc);

        labelGbc.gridy++;
        fieldGbc.gridy++;
        panel.add(new JLabel("Color variant:"), labelGbc);
        panel.add(variantCombo, fieldGbc);

        return panel;
    }

    private JPanel buildFooter() {
        final JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT));

        createButton.setEnabled(false);
        createButton.addActionListener(e -> handleCreate());

        cancelButton.addActionListener(e -> dispose());

        footer.add(createButton);
        footer.add(cancelButton);

        return footer;
    }

    private void handleCreate() {
        final String selectedLabel = (String) objectTypeCombo.getSelectedItem();
        if (NO_TYPE_LABEL.equals(selectedLabel)) {
            JOptionPane.showMessageDialog(
                this,
                "Please select an object type.",
                "Validation Error",
                JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        // Get the enum name from the label
        final String typeName = nameForLabel(selectedLabel);
        if (typeName == null) {
            JOptionPane.showMessageDialog(
                this,
                "Invalid object type selected.",
                "Error",
                JOptionPane.ERROR_MESSAGE
            );
            return;
        }

        // Read the custom data, committing a cell still being edited
        final Map<String, Object> data = customDataPanel.getData();
        final ColorVariant variant = variantCombo.getSelectedVariant();
        if (customDataPanel.warnAboutDuplicateKeys(this)
            || colorVariantGuard.refusesDataKey(this, data)
            || colorVariantGuard.refusesTaken(this, keyOf(typeName, data), variant, null)) {
            return;
        }

        // Get description
        final String description = descriptionField.getText().trim();

        final LevelObjectRecord levelObjectRecord;
        try {
            levelObjectRecord = levelObjectCreation.create(
                typeName,
                description.isEmpty() ? null : description,
                originalArgbData,
                tileEditorPanel.getWorkingPixels(),
                data,
                variant
            );
        } catch (final IllegalArgumentException exception) {
            JOptionPane.showMessageDialog(this, exception.getMessage(), "Invalid Type", JOptionPane.ERROR_MESSAGE);
            return;
        }

        JOptionPane.showMessageDialog(
            this,
            "Custom level object created successfully.\nTile ID: " + levelObjectRecord.getId(),
            "Success",
            JOptionPane.INFORMATION_MESSAGE
        );

        dispose();
    }

    private void offerFreeVariants() {
        final String typeName = nameForLabel((String) objectTypeCombo.getSelectedItem());
        if (typeName != null) {
            variantCombo.offer(colorVariantGuard.freeVariants(keyOf(typeName, Map.of())), ColorVariant.DEFAULT);
        }
    }

    private ColorVariantKey keyOf(
        final String typeName,
        final Map<String, Object> data
    ) {
        return new ColorVariantKey(LEVEL_OBJECT, typeName, data);
    }

    private void updateCreateButtonState() {
        final boolean typeSelected = !NO_TYPE_LABEL.equals(objectTypeCombo.getSelectedItem());
        createButton.setEnabled(typeSelected);
    }

    private static JComboBox<String> buildObjectTypeCombo() {
        final JComboBox<String> combo = new JComboBox<>();
        combo.addItem(NO_TYPE_LABEL);
        stream(values())
            .sorted(comparing(LevelObjectTypeSingleTiled::getLabel))
            .forEach(t -> combo.addItem(t.getLabel()));
        return combo;
    }

    private static String nameForLabel(final String label) {
        for (final LevelObjectTypeSingleTiled value : values()) {
            if (value.getLabel().equals(label)) {
                return value.name();
            }
        }
        return null;
    }
}
