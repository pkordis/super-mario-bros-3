package house.x1337.app.smb3.ui.editor.level.enemy.create;

import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.enumeration.GameContext;
import house.x1337.app.smb3.enumeration.enemy.EnemyType;
import house.x1337.app.smb3.model.game.ColorVariant;
import house.x1337.app.smb3.model.game.ColorVariantKey;
import house.x1337.app.smb3.model.game.enemy.EnemyStamp;
import house.x1337.app.smb3.service.EnemyStampService;
import house.x1337.app.smb3.service.TileService;
import house.x1337.app.smb3.ui.editor.component.ColorVariantComboBox;
import house.x1337.app.smb3.ui.editor.component.ColorVariantGuard;
import house.x1337.app.smb3.ui.editor.component.CustomDataTablePanel;
import house.x1337.app.smb3.ui.editor.level.enemy.palette.EnemyStampPalettes;
import house.x1337.app.smb3.ui.editor.level.tile.palette.TilePalettes;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTextField;
import java.awt.BorderLayout;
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
import static house.x1337.app.smb3.enumeration.GameContext.WORLD_MAP;
import static house.x1337.app.smb3.enumeration.enemy.EnemyMode.MODE_ATTRIBUTE;
import static house.x1337.app.smb3.model.game.ColorVariantKey.Kind.ENEMY;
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
 * Builds an enemy stamp of one {@link GameContext} from an image: a level scene enemy, whose rendering starter the
 * author picks, or a world map NPC, a single tile always anchored by itself.
 */
@Prototype
public final class CreateEnemyFromImageWindow extends JDialog {
    private final TileService tileService = getBean(TileService.class);
    private final EnemyStampService enemyStampService = getBean(EnemyStampService.class);
    private final ColorVariantGuard colorVariantGuard = getBean(ColorVariantGuard.class);
    private final ColorVariantComboBox variantCombo = new ColorVariantComboBox();
    private final GameContext context;

    private int[][][] partPixels;
    private EnemyTilesGridPanel gridPanel;
    private CustomDataTablePanel dataPanel;

    private final JComboBox<EnemyType> enemyTypeCombo;
    private final JTextField descriptionField = new JTextField(24);
    private final JButton saveButton = new JButton("Save");
    private final JButton cancelButton = new JButton("Cancel");
    private Consumer<EnemyStamp> onCreated = enemy -> {
    };

    public CreateEnemyFromImageWindow(
        final JFrame parent,
        final GameContext context
    ) {
        super(parent);
        this.context = context;
        enemyTypeCombo = new JComboBox<>(typesOf(context));
    }

    /** Runs {@code action} with the stamp once it is saved. */
    public void whenCreated(final Consumer<EnemyStamp> action) {
        onCreated = action;
    }

    public void render(final BufferedImage image) {
        this.partPixels = splitIntoParts(image);
        this.gridPanel = getBean(EnemyTilesGridPanel.class);
        this.gridPanel.render(partPixels);
        if (isWorldMapNpc()) {
            this.gridPanel.hideRenderingStarter();
        }
        this.dataPanel = getBean(CustomDataTablePanel.class);
        this.dataPanel.render("Custom Data");

        setTitle(isWorldMapNpc() ? "Create Map NPC from Image" : "Create Enemy from Image");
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

    private EnemyType[] typesOf(final GameContext gameContext) {
        return Arrays.stream(EnemyType.values()).filter(type -> type.belongsTo(gameContext)).toArray(EnemyType[]::new);
    }

    private boolean isWorldMapNpc() {
        return context == WORLD_MAP;
    }

    private JPanel buildPropertiesPanel() {
        final JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(createTitledBorder(isWorldMapNpc() ? "NPC Properties" : "Enemy Properties"));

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

        panel.add(new JLabel(isWorldMapNpc() ? "NPC Type:" : "Enemy Type:"), labelConstraints);
        enemyTypeCombo.setRenderer(getBean(EnemyTypeCellRenderer.class));
        panel.add(enemyTypeCombo, fieldConstraints);

        labelConstraints.gridy++;
        fieldConstraints.gridy++;
        panel.add(new JLabel("Description:"), labelConstraints);
        panel.add(descriptionField, fieldConstraints);

        if (!isWorldMapNpc()) {
            labelConstraints.gridy++;
            fieldConstraints.gridy++;
            panel.add(new JLabel("Color variant:"), labelConstraints);
            panel.add(variantCombo, fieldConstraints);
            enemyTypeCombo.addActionListener(event -> offerFreeVariants());
            offerFreeVariants();
        }
        return panel;
    }

    private JPanel buildGridPanel() {
        final JPanel container = new JPanel(new BorderLayout());
        container.setBorder(createTitledBorder(isWorldMapNpc()
            ? "Tile"
            : "Tiles (click a tile to set the rendering starter)"));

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
        final EnemyType enemyType = (EnemyType) enemyTypeCombo.getSelectedItem();
        if (enemyType != null) {
            variantCombo.offer(colorVariantGuard.freeVariants(keyOf(enemyType)), ColorVariant.DEFAULT);
        }
    }

    private ColorVariantKey keyOf(final EnemyType enemyType) {
        return new ColorVariantKey(ENEMY, enemyType.name());
    }

    private void handleSave() {
        if (dataPanel.warnAboutDuplicateKeys(this) || warnAboutModeEntry()) {
            return;
        }
        final EnemyType enemyType = (EnemyType) enemyTypeCombo.getSelectedItem();
        final Map<String, Object> data = isWorldMapNpc() ? dataPanel.getData() : withColorVariant(enemyType);
        if (data == null) {
            return;
        }

        final String typed = descriptionField.getText().trim();
        final String description = typed.isEmpty() ? null : typed;

        final int rows = partPixels.length;
        final int columns = partPixels[0].length;
        final int[] tileIds = tileService.createEnemyPartTiles(flattenParts(), description, context);

        final EnemyStamp enemy = EnemyStamp
            .builder()
            .id(UUID.randomUUID().toString())
            .description(description)
            .enemyType(enemyType)
            .tiles(enemyStampService.toTileGrid(tileIds, rows, columns))
            .renderingStarter(gridPanel.getRenderingStarter())
            .updatedAt(currentTimeMillis())
            .data(data)
            .build();

        enemyStampService.upsert(enemy);
        if (context == LEVEL_SCENE) {
            publishPartsToPalette(tileIds);
        }
        getBean(EnemyStampPalettes.class).addEnemy(enemy);
        onCreated.accept(enemy);

        assert enemyType != null;
        showMessageDialog(
            this,
            summaryOf(enemy, data),
            isWorldMapNpc() ? "NPC Created" : "Enemy Created",
            INFORMATION_MESSAGE
        );

        dispose();
    }

    private String summaryOf(final EnemyStamp enemy, final Map<String, Object> data) {
        if (isWorldMapNpc()) {
            return "NPC saved.\n\nType: %s\n%s".formatted(enemy.getEnemyType().getLabel(), describe(data));
        }
        return "Enemy saved.\n\nType: %s\nTiles: %d x %d\nRendering starter: row %d, column %d (tile id %d)\n%s"
            .formatted(
                enemy.getEnemyType().getLabel(),
                enemy.getColumns(),
                enemy.getRows(),
                enemy.getRenderingStarter().y(),
                enemy.getRenderingStarter().x(),
                enemy.renderingStarterTileId(),
                describe(data)
            );
    }

    /** @return the data with the variant picked; {@code null} when the save is refused */
    private Map<String, Object> withColorVariant(final EnemyType enemyType) {
        final Map<String, Object> data = dataPanel.getData();
        final ColorVariant variant = variantCombo.getSelectedVariant();
        if (colorVariantGuard.refusesDataKey(this, data)
            || colorVariantGuard.refusesTaken(this, keyOf(enemyType), variant, null)) {
            return null;
        }
        return colorVariantGuard.withVariant(data, variant);
    }

    private boolean warnAboutModeEntry() {
        if (!dataPanel.getData().containsKey(MODE_ATTRIBUTE)) {
            return false;
        }
        showMessageDialog(
            this,
            "The \"%s\" key comes from the Enemy Type and is ignored in custom data.\n\nRemove that row to save."
                .formatted(MODE_ATTRIBUTE),
            "Reserved Custom Data Key",
            WARNING_MESSAGE
        );
        return true;
    }

    private static String describe(final Map<String, Object> data) {
        if (data.isEmpty()) {
            return "Custom data: none";
        }
        final StringBuilder summary = new StringBuilder("Custom data:");
        data.forEach((key, value) -> summary.append("\n  ").append(key).append(" = ").append(value));
        return summary.toString();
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

    private static int[][][] splitIntoParts(final BufferedImage image) {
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
