package house.x1337.app.smb3.ui.editor.map.item;

import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.enumeration.ItemType;
import house.x1337.app.smb3.file.importer.PngFileImporter;
import house.x1337.app.smb3.service.InventoryItemService;
import jakarta.annotation.Nonnull;
import jakarta.annotation.PostConstruct;
import lombok.AccessLevel;
import lombok.Getter;

import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.Image;
import java.awt.image.BufferedImage;

import static house.x1337.app.smb3.GameConstants.TILE_SCALE;
import static house.x1337.app.smb3.service.InventoryItemService.ITEM_SIZE;
import static java.awt.BorderLayout.CENTER;
import static java.awt.BorderLayout.SOUTH;
import static java.awt.image.BufferedImage.TYPE_INT_ARGB;
import static javax.swing.BorderFactory.createEmptyBorder;
import static javax.swing.JOptionPane.ERROR_MESSAGE;
import static javax.swing.JOptionPane.showMessageDialog;

/**
 * Gives an inventory item its picture: a new picture from Import Item from PNG, or an onboarded item opened with Edit,
 * whose item can be changed and whose picture can be replaced. See kb/inventory.md, "Onboarding an item".
 */
@Prototype
@Getter(AccessLevel.PACKAGE)
public final class InventoryItemWindow extends JDialog {
    private final InventoryItemService inventoryItemService;
    private final PngFileImporter pngFileImporter;
    private final ItemType editedItem;
    private final Runnable onSaved;
    private final JComboBox<ItemChoice> itemCombo = new JComboBox<>();
    private final JLabel pictureLabel = new JLabel();
    private BufferedImage picture;
    private boolean pictureReplaced;

    /**
     * @param picture    the picture to give an item, or {@code null} when an onboarded item is edited
     * @param editedItem the onboarded item edited, or {@code null} for a new picture
     * @param onSaved    run once the picture is stored
     */
    public InventoryItemWindow(
        final Frame owner,
        final InventoryItemService inventoryItemService,
        final PngFileImporter pngFileImporter,
        final BufferedImage picture,
        final ItemType editedItem,
        final Runnable onSaved
    ) {
        super(owner, editedItem == null ? "New Inventory Item" : "Edit Inventory Item", true);
        this.inventoryItemService = inventoryItemService;
        this.pngFileImporter = pngFileImporter;
        this.picture = picture;
        this.editedItem = editedItem;
        this.onSaved = onSaved;
    }

    @PostConstruct
    void init() {
        inventoryItemService.getOnboardable().forEach(item -> itemCombo.addItem(new ItemChoice(item)));
        if (editedItem != null) {
            itemCombo.setSelectedItem(new ItemChoice(editedItem));
            picture = inventoryItemService.findPicture(editedItem).map(this::toImage).orElse(picture);
        }
        showPicture();

        final JPanel form = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));
        form.add(pictureLabel);
        form.add(new JLabel("Item:"));
        form.add(itemCombo);

        final JButton replaceButton = new JButton("Replace Picture...");
        replaceButton.addActionListener(event -> replacePicture());
        replaceButton.setVisible(editedItem != null);
        final JButton saveButton = new JButton("Save");
        saveButton.addActionListener(event -> save());
        final JButton cancelButton = new JButton("Cancel");
        cancelButton.addActionListener(event -> dispose());
        final JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        buttons.add(replaceButton);
        buttons.add(saveButton);
        buttons.add(cancelButton);
        getRootPane().setDefaultButton(saveButton);

        final JPanel root = new JPanel(new BorderLayout(8, 8));
        root.setBorder(createEmptyBorder(12, 12, 12, 12));
        root.add(form, CENTER);
        root.add(buttons, SOUTH);
        setContentPane(root);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        pack();
        setLocationRelativeTo(getOwner());
    }

    /** Stores the picture under the chosen item; an edited item given another item hands its picture over. */
    void save() {
        final ItemType chosen = ((ItemChoice) itemCombo.getSelectedItem()).item();
        if (editedItem != null && chosen != editedItem) {
            inventoryItemService.reassign(editedItem, chosen);
        }
        if (editedItem == null || pictureReplaced) {
            inventoryItemService.save(chosen, picture);
        }
        onSaved.run();
        dispose();
    }

    private void replacePicture() {
        pngFileImporter.importPngFile(getOwner() instanceof final JFrame frame ? frame : null).ifPresent(replacement -> {
            try {
                inventoryItemService.assertItemPicture(replacement);
            } catch (final IllegalArgumentException exception) {
                showMessageDialog(this, exception.getMessage(), "Import Error", ERROR_MESSAGE);
                return;
            }
            picture = replacement;
            pictureReplaced = true;
            showPicture();
        });
    }

    private void showPicture() {
        if (picture != null) {
            final int size = ITEM_SIZE * TILE_SCALE;
            pictureLabel.setIcon(new ImageIcon(picture.getScaledInstance(size, size, Image.SCALE_FAST)));
        }
    }

    private BufferedImage toImage(final int[] argb) {
        final BufferedImage image = new BufferedImage(ITEM_SIZE, ITEM_SIZE, TYPE_INT_ARGB);
        image.setRGB(0, 0, ITEM_SIZE, ITEM_SIZE, argb, 0, ITEM_SIZE);
        return image;
    }

    record ItemChoice(ItemType item) {
        @Nonnull
        @Override
        public String toString() {
            return item.getLabel();
        }
    }
}
