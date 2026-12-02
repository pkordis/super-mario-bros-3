package house.x1337.app.smb3.ui.editor.pane;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.ui.editor.level.service.PaletteSelectionService;
import house.x1337.app.smb3.ui.editor.tab.EditorTabSystem;
import house.x1337.app.smb3.ui.editor.tab.core.BaseEditorTab;
import jakarta.annotation.PostConstruct;

import javax.swing.JPanel;
import javax.swing.JSplitPane;
import java.awt.Component;
import java.util.List;
import java.util.Optional;

/**
 * The palettes on the left, the editor tabs on the right. The palettes are the {@link PalettesPane} that applies to
 * the active tab; with none, the left side is hidden and the tabs take the whole width. Showing another pane disarms
 * the armed palette item, so nothing picked for one kind of tab is ever placed on another.
 */
@Singleton
public class EditorContentPane extends JSplitPane {
    private static final int DIVIDER_SIZE = 6;

    private final List<PalettesPane> palettesPanes;
    private final EditorTabSystem editorTabSystem;
    private final PaletteSelectionService paletteSelectionService;
    private final JPanel noPalettes = new JPanel();
    private int palettesWidth = -1;

    public EditorContentPane(
        final List<PalettesPane> palettesPanes,
        final MiddlePane middlePane,
        final EditorTabSystem editorTabSystem,
        final PaletteSelectionService paletteSelectionService
    ) {
        super(HORIZONTAL_SPLIT, null, middlePane);
        this.palettesPanes = palettesPanes;
        this.editorTabSystem = editorTabSystem;
        this.paletteSelectionService = paletteSelectionService;
    }

    @PostConstruct
    void init() {
        setResizeWeight(0.0); // extra space goes to the editor side
        noPalettes.setVisible(false);
        editorTabSystem.addChangeListener(event -> showPalettesFor(editorTabSystem.getActiveTab().orElse(null)));
        showPalettesFor(editorTabSystem.getActiveTab().orElse(null));
    }

    public Optional<PalettesPane> getShownPalettes() {
        return getLeftComponent() instanceof final PalettesPane shown ? Optional.of(shown) : Optional.empty();
    }

    void showPalettesFor(final BaseEditorTab activeTab) {
        final Optional<PalettesPane> wanted = palettesPanes.stream()
            .filter(pane -> activeTab != null && pane.appliesTo(activeTab))
            .findFirst();
        final Component next = wanted.map(Component.class::cast).orElse(noPalettes);
        if (next == getLeftComponent()) {
            return;
        }
        paletteSelectionService.clearSelection();
        if (getShownPalettes().isPresent()) {
            palettesWidth = getDividerLocation();
        }
        setLeftComponent(next);
        if (wanted.isEmpty()) {
            setDividerSize(0);
            setDividerLocation(0);
            return;
        }
        setDividerSize(DIVIDER_SIZE);
        if (palettesWidth > 0) {
            setDividerLocation(palettesWidth);
        } else {
            resetToPreferredSizes();
        }
    }
}
