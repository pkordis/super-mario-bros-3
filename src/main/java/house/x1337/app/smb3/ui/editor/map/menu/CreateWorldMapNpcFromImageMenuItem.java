package house.x1337.app.smb3.ui.editor.map.menu;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.file.importer.PngFileImporter;
import house.x1337.app.smb3.service.TileService;
import house.x1337.app.smb3.ui.editor.level.enemy.create.CreateEnemyFromImageWindow;
import house.x1337.app.smb3.ui.editor.menu.GameEditorWindowMenuItem;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;

import java.awt.image.BufferedImage;

import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static house.x1337.app.smb3.enumeration.GameContext.WORLD_MAP;
import static javax.swing.JOptionPane.ERROR_MESSAGE;
import static javax.swing.JOptionPane.showMessageDialog;

/** {@code Map > NPCs > Create from Image...}: a map NPC is one tile, so the PNG must be exactly that size. */
@Singleton
@RequiredArgsConstructor
public class CreateWorldMapNpcFromImageMenuItem extends GameEditorWindowMenuItem {
    private final PngFileImporter pngFileImporter;
    private final TileService tileService;

    @PostConstruct
    void init() {
        setText("Create from Image...");
        addActionListener(event -> pngFileImporter
            .importPngFile(getParentFrame())
            .ifPresent(this::openWindowFor)
        );
    }

    void openWindowFor(final BufferedImage image) {
        try {
            tileService.assertSingleTile(image);
        } catch (final IllegalArgumentException exception) {
            showMessageDialog(getParentFrame(), exception.getMessage(), "Invalid NPC Image", ERROR_MESSAGE);
            return;
        }
        final CreateEnemyFromImageWindow window = getBean(
            CreateEnemyFromImageWindow.class,
            getParentFrame(),
            WORLD_MAP
        );
        window.render(image);
        window.setVisible(true);
    }
}
