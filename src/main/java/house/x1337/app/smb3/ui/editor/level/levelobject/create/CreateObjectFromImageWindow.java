package house.x1337.app.smb3.ui.editor.level.levelobject.create;

import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.enumeration.LevelObjectTypeMultiTiled;
import house.x1337.app.smb3.model.game.ColorVariant;
import house.x1337.app.smb3.model.game.ColorVariantKey;
import house.x1337.app.smb3.model.game.levelobject.ObjectStamp;
import house.x1337.app.smb3.service.ObjectStampService;
import house.x1337.app.smb3.service.TileService;
import house.x1337.app.smb3.ui.editor.component.ColorVariantComboBox;
import house.x1337.app.smb3.ui.editor.component.ColorVariantGuard;
import house.x1337.app.smb3.ui.editor.component.CustomDataTablePanel;
import house.x1337.app.smb3.ui.editor.level.enemy.create.EnemyTilesGridPanel;
import house.x1337.app.smb3.ui.editor.level.levelobject.palette.ObjectsPalettePanel;
import house.x1337.app.smb3.ui.editor.level.tile.palette.TilePalettes;

import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static house.x1337.app.smb3.enumeration.GameContext.LEVEL_SCENE;
import static house.x1337.app.smb3.model.game.ColorVariantKey.Kind.OBJECT_STAMP;
import static java.awt.BorderLayout.CENTER;
import static java.awt.BorderLayout.NORTH;
import static java.awt.BorderLayout.SOUTH;
import static java.awt.GridBagConstraints.HORIZONTAL;
import static java.awt.GridBagConstraints.WEST;
import static java.lang.System.currentTimeMillis;
import static javax.swing.BorderFactory.createEmptyBorder;
import static javax.swing.BorderFactory.createTitledBorder;
import static javax.swing.JOptionPane.INFORMATION_MESSAGE;
import static javax.swing.JOptionPane.WARNING_MESSAGE;
import static javax.swing.JOptionPane.showMessageDialog;
import static javax.swing.JSplitPane.HORIZONTAL_SPLIT;

/**
 * Builds a multi-tiled object stamp of a neutral type from an image, the way an enemy is built: the author picks its
 * type, its rendering starter part, a description and custom data. A type with a fixed size refuses an image of
 * another size on Save.
 */
@Prototype
public final class CreateObjectFromImageWindow extends JDialog {
    private final TileService tileService = getBean(TileService.class);
    private final ObjectStampService objectStampService = getBean(ObjectStampService.class);
    private final ColorVariantGuard colorVariantGuard = getBean(ColorVariantGuard.class);
    private final ColorVariantComboBox variantCombo = new ColorVariantComboBox();
    private final JComboBox<LevelObjectTypeMultiTiled> typeCombo = new JComboBox<>(neutralTypes());
    private final JTextField descriptionField = new JTextField(24);
    private final JButton saveButton = new JButton("Save");
    private final JButton cancelButton = new JButton("Cancel");
    private Consumer<ObjectStamp> onCreated = stamp -> {
    };

    private int[][][] partPixels;
    private EnemyTilesGridPanel gridPanel;
    private CustomDataTablePanel dataPanel;

    public CreateObjectFromImageWindow(final JFrame parent) {
        super(parent);
    }

    /** Runs {@code action} with the stamp once it is saved. */
    public void whenCreated(final Consumer<ObjectStamp> action) {
        onCreated = action;
    }

    public void render(final BufferedImage image) {
        this.partPixels = splitIntoParts(image);
        this.gridPanel = getBean(EnemyTilesGridPanel.class);
        this.gridPanel.render(partPixels);
        this.dataPanel = getBean(CustomDataTablePanel.class);
        this.dataPanel.render("Custom Data");

        setTitle("Create Multi-Tiled Object from Image");
        setModal(true);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setResizable(true);

        final JSplitPane mainSplit = new JSplitPane(HORIZONTAL_SPLIT, buildGridPanel(), dataPanel);
        mainSplit.setResizeWeight(0.5);

        final JPanel content = new JPanel(new BorderLayout(10, 10));
        content.setBorder(createEmptyBorder(10, 10, 10, 10));
        content.add(buildPropertiesPanel(), NORTH);
        content.add(mainSplit, CENTER);
        content.add(buildFooter(), SOUTH);

        setContentPane(content);
        setMinimumSize(new Dimension(760, 480));
        pack();
        setLocationRelativeTo(getParent());
    }

    private LevelObjectTypeMultiTiled[] neutralTypes() {
        return Arrays.stream(LevelObjectTypeMultiTiled.values())
            .filter(LevelObjectTypeMultiTiled::isNeutral)
            .toArray(LevelObjectTypeMultiTiled[]::new);
    }

    private JPanel buildPropertiesPanel() {
        final JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(createTitledBorder("Object Properties"));

        final GridBagConstraints labelConstraints = new GridBagConstraints();
        labelConstraints.anchor = WEST;
        labelConstraints.insets = new Insets(5, 8, 5, 6);
        labelConstraints.gridx = 0;
        labelConstraints.gridy = 0;

        final GridBagConstraints fieldConstraints = new GridBagConstraints();
        fieldConstraints.anchor = WEST;
        fieldConstraints.fill = HORIZONTAL;
        fieldConstraints.weightx = 1.0;
        fieldConstraints.insets = new Insets(5, 0, 5, 8);
        fieldConstraints.gridx = 1;
        fieldConstraints.gridy = 0;

        panel.add(new JLabel("Object Type:"), labelConstraints);
        typeCombo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(
                final JList<?> list,
                final Object value,
                final int index,
                final boolean selected,
                final boolean focused
            ) {
                final Object label = value instanceof final LevelObjectTypeMultiTiled type ? type.getLabel() : value;
                return super.getListCellRendererComponent(list, label, index, selected, focused);
            }
        });
        panel.add(typeCombo, fieldConstraints);

        labelConstraints.gridy++;
        fieldConstraints.gridy++;
        panel.add(new JLabel("Description:"), labelConstraints);
        panel.add(descriptionField, fieldConstraints);

        labelConstraints.gridy++;
        fieldConstraints.gridy++;
        panel.add(new JLabel("Color variant:"), labelConstraints);
        panel.add(variantCombo, fieldConstraints);
        typeCombo.addActionListener(event -> offerFreeVariants());
        offerFreeVariants();
        return panel;
    }

    private JPanel buildGridPanel() {
        final JPanel container = new JPanel(new BorderLayout());
        container.setBorder(createTitledBorder("Tiles (click a tile to set the rendering starter)"));
        final JPanel centered = new JPanel(new FlowLayout(FlowLayout.CENTER));
        centered.add(gridPanel);
        container.add(new JScrollPane(centered), CENTER);
        return container;
    }

    private JPanel buildFooter() {
        final JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        saveButton.addActionListener(event -> handleSave());
        cancelButton.addActionListener(event -> dispose());
        footer.add(saveButton);
        footer.add(cancelButton);
        return footer;
    }

    private void offerFreeVariants() {
        final LevelObjectTypeMultiTiled type = (LevelObjectTypeMultiTiled) typeCombo.getSelectedItem();
        if (type != null) {
            variantCombo.offer(colorVariantGuard.freeVariants(keyOf(type)), ColorVariant.DEFAULT);
        }
    }

    private ColorVariantKey keyOf(final LevelObjectTypeMultiTiled type) {
        return new ColorVariantKey(OBJECT_STAMP, type.name());
    }

    private void handleSave() {
        final LevelObjectTypeMultiTiled type = (LevelObjectTypeMultiTiled) typeCombo.getSelectedItem();
        if (type == null || dataPanel.warnAboutDuplicateKeys(this) || warnAboutSize(type)) {
            return;
        }
        final ColorVariant variant = variantCombo.getSelectedVariant();
        if (colorVariantGuard.refusesDataKey(this, dataPanel.getData())
            || colorVariantGuard.refusesTaken(this, keyOf(type), variant, null)) {
            return;
        }
        final Map<String, Object> data = colorVariantGuard.withVariant(dataPanel.getData(), variant);
        final String typed = descriptionField.getText().trim();
        final String description = typed.isEmpty() ? null : typed;

        final int rows = partPixels.length;
        final int columns = partPixels[0].length;
        final int[] tileIds = tileService.createEnemyPartTiles(flattenParts(), description, LEVEL_SCENE);

        final ObjectStamp stamp = ObjectStamp
            .builder()
            .id(UUID.randomUUID().toString())
            .description(description)
            .objectType(type)
            .tiles(objectStampService.toTileGrid(tileIds, rows, columns))
            .renderingStarter(gridPanel.getRenderingStarter())
            .updatedAt(currentTimeMillis())
            .data(data)
            .build();

        objectStampService.upsert(stamp);
        publishPartsToPalette(tileIds);
        getBean(ObjectsPalettePanel.class).addStamp(stamp);
        onCreated.accept(stamp);

        showMessageDialog(
            this,
            "Object saved.\n\nType: %s\nTiles: %d x %d\nRendering starter: row %d, column %d".formatted(
                type.getLabel(),
                columns,
                rows,
                stamp.getRenderingStarter().y(),
                stamp.getRenderingStarter().x()
            ),
            "Object Created",
            INFORMATION_MESSAGE
        );
        dispose();
    }

    private boolean warnAboutSize(final LevelObjectTypeMultiTiled type) {
        final int rows = partPixels.length;
        final int columns = partPixels[0].length;
        if (type.fitsStampOf(rows, columns)) {
            return false;
        }
        showMessageDialog(
            this,
            "A %s must be %d x %d tiles (columns x rows); this image is %d x %d.".formatted(
                type.getLabel(),
                type.getStampColumns(),
                type.getStampRows(),
                columns,
                rows
            ),
            "Invalid Object Size",
            WARNING_MESSAGE
        );
        return true;
    }

    private void publishPartsToPalette(final int[] tileIds) {
        final TilePalettes palettes = getBean(TilePalettes.class);
        for (final int tileId : tileIds) {
            tileService.findById(tileId).ifPresent(palettes::addTile);
        }
    }

    private List<int[]> flattenParts() {
        final List<int[]> flattened = new ArrayList<>();
        for (final int[][] row : partPixels) {
            flattened.addAll(Arrays.asList(row));
        }
        return flattened;
    }

    private int[][][] splitIntoParts(final BufferedImage image) {
        final int size = TILE_SPRITE_SIZE;
        final int rows = image.getHeight() / size;
        final int columns = image.getWidth() / size;
        final int[][][] parts = new int[rows][columns][];
        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                parts[row][column] = image.getRGB(column * size, row * size, size, size, null, 0, size);
            }
        }
        return parts;
    }
}
