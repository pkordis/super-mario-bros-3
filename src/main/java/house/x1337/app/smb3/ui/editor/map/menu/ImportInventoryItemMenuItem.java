package house.x1337.app.smb3.ui.editor.map.menu;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.file.importer.PngFileImporter;
import house.x1337.app.smb3.service.InventoryItemService;
import house.x1337.app.smb3.ui.editor.map.item.InventoryItemWindow;
import house.x1337.app.smb3.ui.editor.map.palette.WorldMapItemPalettePanel;
import house.x1337.app.smb3.ui.editor.menu.GameEditorWindowMenuItem;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;

import java.awt.image.BufferedImage;

import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static javax.swing.JOptionPane.ERROR_MESSAGE;
import static javax.swing.JOptionPane.showMessageDialog;

/** {@code Map > Import Item from PNG...}: onboards an inventory item from a picture of exactly one tile. */
@Singleton
@RequiredArgsConstructor
public class ImportInventoryItemMenuItem extends GameEditorWindowMenuItem {
    private final PngFileImporter pngFileImporter;
    private final InventoryItemService inventoryItemService;
    private final WorldMapItemPalettePanel itemPalettePanel;

    @PostConstruct
    void init() {
        setText("Import Item from PNG...");
        addActionListener(event -> pngFileImporter
            .importPngFile(getParentFrame())
            .ifPresent(this::openWindowFor)
        );
    }

    void openWindowFor(final BufferedImage picture) {
        try {
            inventoryItemService.assertItemPicture(picture);
        } catch (final IllegalArgumentException exception) {
            showMessageDialog(getParentFrame(), exception.getMessage(), "Import Error", ERROR_MESSAGE);
            return;
        }
        getBean(
            InventoryItemWindow.class,
            getParentFrame(),
            inventoryItemService,
            pngFileImporter,
            picture,
            null,
            (Runnable) itemPalettePanel::reload
        ).setVisible(true);
    }
}
