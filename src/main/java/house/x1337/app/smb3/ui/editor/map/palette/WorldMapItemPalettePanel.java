package house.x1337.app.smb3.ui.editor.map.palette;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.enumeration.ItemType;
import house.x1337.app.smb3.file.importer.PngFileImporter;
import house.x1337.app.smb3.service.InventoryItemService;
import house.x1337.app.smb3.ui.editor.map.item.InventoryItemWindow;
import jakarta.annotation.PostConstruct;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Image;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.LinkedHashMap;
import java.util.Map;

import static house.x1337.app.smb3.GameConstants.TILE_SCALE;
import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static house.x1337.app.smb3.service.InventoryItemService.ITEM_SIZE;
import static java.awt.Font.ITALIC;
import static java.awt.image.BufferedImage.TYPE_INT_ARGB;
import static javax.swing.BorderFactory.createEmptyBorder;
import static javax.swing.JOptionPane.getFrameForComponent;
import static javax.swing.SwingUtilities.isRightMouseButton;

/**
 * The world map's Objects palette: the onboarded inventory items, each with its picture. They are not placed on the
 * map; a right click opens Edit. See kb/inventory.md, "Onboarding an item".
 */
@Singleton
@RequiredArgsConstructor
@Getter(AccessLevel.PACKAGE)
public class WorldMapItemPalettePanel extends JPanel {
    static final String EDIT_LABEL = "Edit...";

    private final InventoryItemService inventoryItemService;
    private final PngFileImporter pngFileImporter;
    private final JPanel itemsPanel = new JPanel();
    private final Map<ItemType, JButton> buttonsByItem = new LinkedHashMap<>();

    @PostConstruct
    void init() {
        setLayout(new BorderLayout());
        itemsPanel.setLayout(new BoxLayout(itemsPanel, BoxLayout.Y_AXIS));
        itemsPanel.setBorder(createEmptyBorder(4, 4, 4, 4));
        add(new JScrollPane(itemsPanel), BorderLayout.CENTER);
        reload();
    }

    /** Lists the onboarded items again, after one was imported or edited. */
    public void reload() {
        itemsPanel.removeAll();
        buttonsByItem.clear();
        if (inventoryItemService.getOnboarded().isEmpty()) {
            final JLabel hint = new JLabel("<html>No items yet.<br>Map &gt; Import Item from PNG... adds one.</html>");
            hint.setFont(hint.getFont().deriveFont(ITALIC, 11f));
            itemsPanel.add(hint);
        }
        for (final ItemType item : inventoryItemService.getOnboarded()) {
            final JButton button = new JButton(item.getLabel(), icon(item));
            button.setAlignmentX(Component.LEFT_ALIGNMENT);
            button.setToolTipText(item.getLabel() + ", an inventory item - right click to edit");
            button.addMouseListener(new MouseAdapter() {
                @Override
                public void mousePressed(final MouseEvent event) {
                    if (isRightMouseButton(event)) {
                        menuFor(item).show(button, event.getX(), event.getY());
                    }
                }
            });
            buttonsByItem.put(item, button);
            itemsPanel.add(button);
        }
        itemsPanel.revalidate();
        itemsPanel.repaint();
    }

    JPopupMenu menuFor(final ItemType item) {
        final JPopupMenu menu = new JPopupMenu();
        final JMenuItem edit = new JMenuItem(EDIT_LABEL);
        edit.addActionListener(event -> getBean(
            InventoryItemWindow.class,
            getFrameForComponent(this),
            inventoryItemService,
            pngFileImporter,
            null,
            item,
            (Runnable) this::reload
        ).setVisible(true));
        menu.add(edit);
        return menu;
    }

    private ImageIcon icon(final ItemType item) {
        final BufferedImage image = new BufferedImage(ITEM_SIZE, ITEM_SIZE, TYPE_INT_ARGB);
        inventoryItemService.findPicture(item)
            .ifPresent(argb -> image.setRGB(0, 0, ITEM_SIZE, ITEM_SIZE, argb, 0, ITEM_SIZE));
        final int size = ITEM_SIZE * TILE_SCALE / 2;
        return new ImageIcon(image.getScaledInstance(size, size, Image.SCALE_FAST));
    }
}
