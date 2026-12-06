package house.x1337.app.smb3.ui.editor.map.menu;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.file.importer.PngFileImporter;
import house.x1337.app.smb3.service.TileService;
import house.x1337.app.smb3.ui.editor.map.object.CreateCustomWorldMapObjectWindow;
import house.x1337.app.smb3.ui.editor.menu.GameEditorWindowMenuItem;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;

import java.awt.image.BufferedImage;

import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static javax.swing.JOptionPane.ERROR_MESSAGE;
import static javax.swing.JOptionPane.showMessageDialog;

/** {@code Map > Create Custom Map Object...}: a map object is one tile, so the PNG must be exactly that size. */
@Singleton
@RequiredArgsConstructor
public class CreateCustomWorldMapObjectMenuItem extends GameEditorWindowMenuItem {
    private final PngFileImporter pngFileImporter;
    private final TileService tileService;

    @PostConstruct
    void init() {
        setText("Create Custom Map Object...");
        addActionListener(event -> pngFileImporter
            .importPngFile(getParentFrame())
            .ifPresent(this::openWindowFor)
        );
    }

    void openWindowFor(final BufferedImage image) {
        try {
            tileService.assertSingleTile(image);
        } catch (final IllegalArgumentException exception) {
            showMessageDialog(
                getParentFrame(),
                exception.getMessage(),
                "Invalid Tile Size",
                ERROR_MESSAGE
            );
            return;
        }
        final int[] argbData = image.getRGB(0, 0, TILE_SPRITE_SIZE, TILE_SPRITE_SIZE, null, 0, TILE_SPRITE_SIZE);
        final CreateCustomWorldMapObjectWindow window = getBean(
            CreateCustomWorldMapObjectWindow.class,
            getParentFrame()
        );
        window.render(argbData);
        window.setVisible(true);
    }
}
