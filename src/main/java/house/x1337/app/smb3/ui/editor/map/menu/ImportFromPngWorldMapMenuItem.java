package house.x1337.app.smb3.ui.editor.map.menu;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.file.importer.PngFileImporter;
import house.x1337.app.smb3.model.service.TileImportResult;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.ui.editor.level.tile.edit.ImportedTileChoice;
import house.x1337.app.smb3.ui.editor.map.tab.WorldMapTabs;
import house.x1337.app.smb3.ui.editor.menu.GameEditorWindowMenuItem;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;

import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.List;

import static house.x1337.app.smb3.util.factory.NewTilesReviewWindowFactory.fromTiles;
import static java.awt.event.InputEvent.ALT_DOWN_MASK;
import static java.awt.event.InputEvent.CTRL_DOWN_MASK;
import static java.awt.event.KeyEvent.VK_I;
import static javax.swing.JOptionPane.ERROR_MESSAGE;
import static javax.swing.JOptionPane.showMessageDialog;
import static javax.swing.KeyStroke.getKeyStroke;

@Singleton
@RequiredArgsConstructor
public class ImportFromPngWorldMapMenuItem extends GameEditorWindowMenuItem {
    private final PngFileImporter pngFileImporter;
    private final WorldMapImageImporter worldMapImageImporter;
    private final WorldMapTabs worldMapTabs;
    private final ImportedTileChoice importedTileChoice;

    @PostConstruct
    void init() {
        setText("Import from PNG...");
        setAccelerator(getKeyStroke(VK_I, CTRL_DOWN_MASK | ALT_DOWN_MASK));
        addActionListener(e -> pngFileImporter
            .importPngFile(getParentFrame())
            .ifPresent(this::importFromPng)
        );
    }

    private void importFromPng(final BufferedImage image) {
        final TileImportResult result;
        try {
            result = worldMapImageImporter.importImage(image);
        } catch (final IllegalArgumentException exception) {
            showMessageDialog(this, exception.getMessage(), "Import Error", ERROR_MESSAGE);
            return;
        }
        if (!importedTileChoice.settle(getParentFrame(), result)) {
            return;
        }
        worldMapTabs.openImport(result);
        final List<Tile> needReview = Arrays.stream(result.grid())
            .flatMap(Arrays::stream)
            .filter(tile -> tile != null && tile.isUnresolved())
            .distinct()
            .toList();
        if (!needReview.isEmpty()) {
            fromTiles(needReview).setVisible(true);
        }
    }
}
