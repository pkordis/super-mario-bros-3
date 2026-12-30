package house.x1337.app.smb3.ui.editor.level.variant;

import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.model.game.ColorVariant;
import house.x1337.app.smb3.ui.editor.GameEditorWindow;
import house.x1337.app.smb3.ui.editor.component.ColorVariantComboBox;
import house.x1337.app.smb3.ui.editor.component.ColorVariantGuard;
import house.x1337.app.smb3.ui.editor.level.tile.edit.TileProcessingPanel;
import house.x1337.app.smb3.ui.editor.level.variant.ColorVariantSource.ObjectStampSource;
import jakarta.annotation.PostConstruct;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.awt.FlowLayout;

import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static house.x1337.app.smb3.ui.editor.level.variant.ColorVariantWindowMode.EDIT;
import static java.awt.BorderLayout.CENTER;
import static java.awt.BorderLayout.NORTH;
import static java.awt.BorderLayout.SOUTH;
import static javax.swing.BorderFactory.createEmptyBorder;
import static javax.swing.JOptionPane.ERROR_MESSAGE;
import static javax.swing.JOptionPane.INFORMATION_MESSAGE;
import static javax.swing.JOptionPane.showMessageDialog;

/**
 * The whole stamp's pixels, with the Edit Tile pixel tools, and a color variant drop-down. Creating, it offers the
 * variants still free for the stamp's type and mode, and Save makes the edited stamp a new stamp of the variant picked.
 * Editing an object stamp, it offers the stamp's own variant and the free ones, and Save stores the edits on the stamp
 * itself. Cancel saves nothing.
 */
@Prototype
public final class ColorVariantWindow extends JDialog {
    private final ColorVariantCreation colorVariantCreation = getBean(ColorVariantCreation.class);
    private final ColorVariantGuard colorVariantGuard = getBean(ColorVariantGuard.class);
    private final TileProcessingPanel processingPanel = getBean(TileProcessingPanel.class);
    private final ColorVariantComboBox variantCombo = new ColorVariantComboBox();
    private final ColorVariantSource source;
    private final ColorVariantWindowMode mode;

    public ColorVariantWindow(
        final GameEditorWindow parent,
        final ColorVariantSource source,
        final ColorVariantWindowMode mode
    ) {
        super(parent);
        if (mode == EDIT && !(source instanceof ObjectStampSource)) {
            throw new IllegalArgumentException("Only an object stamp is edited here, not " + source.name());
        }
        this.source = source;
        this.mode = mode;
    }

    @PostConstruct
    void init() {
        setTitle(mode.getTitle() + " - " + source.name());
        setModal(true);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        processingPanel.loadStamp(
            colorVariantCreation.pixelsOf(source),
            source.tiles()[0].length * TILE_SPRITE_SIZE,
            source.tiles().length * TILE_SPRITE_SIZE
        );

        final JPanel header = new JPanel(new FlowLayout(FlowLayout.LEFT));
        if (mode == EDIT) {
            final ColorVariant own = source.colorVariant();
            variantCombo.offer(colorVariantGuard.variantsFor(source.key(), own), own);
            header.add(new JLabel("Color variant:"));
        } else {
            variantCombo.offer(colorVariantGuard.freeVariants(source.key()), ColorVariant.DEFAULT);
            header.add(new JLabel("Made from color variant %s. New variant:".formatted(source.colorVariant())));
        }
        header.add(variantCombo);

        final JPanel root = new JPanel(new BorderLayout(8, 8));
        root.setBorder(createEmptyBorder(10, 10, 10, 10));
        root.add(header, NORTH);
        root.add(new JScrollPane(processingPanel), CENTER);
        root.add(buildFooter(), SOUTH);
        setContentPane(root);
        pack();
        setLocationRelativeTo(getParent());
    }

    private JPanel buildFooter() {
        final JButton save = new JButton("Save");
        save.addActionListener(event -> save());
        final JButton cancel = new JButton("Cancel");
        cancel.addActionListener(event -> dispose());
        final JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        footer.add(save);
        footer.add(cancel);
        return footer;
    }

    private void save() {
        if (mode == EDIT) {
            saveEdits((ObjectStampSource) source);
        } else {
            saveNewVariant();
        }
    }

    private void saveEdits(final ObjectStampSource object) {
        final ColorVariant variant = variantCombo.getSelectedVariant();
        if (colorVariantGuard.refusesTaken(this, object.key(), variant, object.stamp().getId())) {
            return;
        }
        colorVariantCreation.edit(object, processingPanel.getWorkingPixels(), variant);
        dispose();
    }

    private void saveNewVariant() {
        final ColorVariant variant = variantCombo.getSelectedVariant();
        if (colorVariantGuard.refusesTaken(this, source.key(), variant, null)) {
            return;
        }
        try {
            final String created = colorVariantCreation.create(source, processingPanel.getWorkingPixels(), variant);
            showMessageDialog(
                this,
                "Color variant %s saved as a new stamp:%n  %s".formatted(variant, created),
                "Variant Created",
                INFORMATION_MESSAGE
            );
            dispose();
        } catch (final IllegalArgumentException exception) {
            showMessageDialog(this, exception.getMessage(), "Variant Not Created", ERROR_MESSAGE);
        }
    }
}
