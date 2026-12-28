package house.x1337.app.smb3.ui.editor.component.browse;

import house.x1337.app.smb3.game.map.WorldMap;
import house.x1337.app.smb3.model.game.WorldMapDimensions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.GraphicsEnvironment;
import java.util.List;
import java.util.stream.IntStream;

import static house.x1337.app.smb3.ui.editor.component.browse.ButtonsBar.Button.COPY;
import static house.x1337.app.smb3.ui.editor.component.browse.ButtonsBar.Button.DELETE;
import static house.x1337.app.smb3.ui.editor.component.browse.ButtonsBar.Button.LOAD_MORE;
import static house.x1337.app.smb3.ui.editor.component.browse.ButtonsBar.Button.OPEN;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Builds the real window over a mocked catalog: the table lists the catalog's entries in its order, a selection
 * shows in the preview and enables Open and Delete, and Open hands the entry to the catalog. Skipped where there is
 * no display, since a {@code JDialog} cannot be created headless.
 */
@SuppressWarnings("unchecked")
class BrowseWindowTest {
    private final BrowseCatalog<WorldMap> catalog = mock(BrowseCatalog.class);
    private final RecordingPreview previewPanel = new RecordingPreview();
    private final WorldMap newest = entry("world-1", "World 1");
    private final WorldMap older = entry("world-2", "World 2");

    @BeforeEach
    void prepare() {
        assumeFalse(GraphicsEnvironment.isHeadless(), "A JDialog needs a display");
        when(catalog.getEntryName()).thenReturn("Map");
        when(catalog.createPreviewPanel()).thenReturn(previewPanel);
        when(catalog.describeSize(any())).thenReturn("64 × 9");
        when(catalog.findPage(0, 25)).thenReturn(List.of(newest, older));
    }

    @Test
    @DisplayName("The window is titled after the entries and lists them in the catalog's order")
    void listsTheEntries() {
        // Execute
        final BrowseWindow<WorldMap> window = new BrowseWindow<>(null, catalog);

        // Verify
        assertThat(window.getTitle()).isEqualTo("Browse Maps");
        assertThat(window.getTableModel().getRowCount()).isEqualTo(2);
        assertThat(window.getTableModel().getValueAt(0, 0)).isEqualTo("world-1");
        assertThat(window.getTableModel().getValueAt(1, 1)).isEqualTo("World 2");
        assertThat(window.getTableModel().getValueAt(0, 3)).isEqualTo("64 × 9");
        assertThat(window.getButtonsBar().getButton(OPEN).isEnabled()).isFalse();
        assertThat(window.getButtonsBar().getButton(LOAD_MORE).isEnabled()).as("A partial page is the last").isFalse();
        window.dispose();
    }

    @Test
    @DisplayName("Selecting a row previews it, and Open hands it to the catalog and closes the window")
    void openingTheSelection() {
        // Prepare
        final BrowseWindow<WorldMap> window = new BrowseWindow<>(null, catalog);

        // Execute
        window.getTable().setRowSelectionInterval(1, 1);
        final boolean deleteEnabled = window.getButtonsBar().getButton(DELETE).isEnabled();
        window.getButtonsBar().getButton(OPEN).doClick();

        // Verify
        assertThat(previewPanel.previewed).isSameAs(older);
        assertThat(deleteEnabled).isTrue();
        verify(catalog).open(older);
        assertThat(window.isDisplayable()).isFalse();
    }

    @Test
    @DisplayName("Load More asks for the next page while the last one was full")
    void loadMoreFetchesTheNextPage() {
        // Prepare
        final List<WorldMap> fullPage = IntStream.range(0, 25).mapToObj(i -> entry("world-" + i, null)).toList();
        when(catalog.findPage(0, 25)).thenReturn(fullPage);
        when(catalog.findPage(25, 25)).thenReturn(List.of(older));
        final BrowseWindow<WorldMap> window = new BrowseWindow<>(null, catalog);

        // Execute
        window.getButtonsBar().getButton(LOAD_MORE).doClick();

        // Verify
        verify(catalog).findPage(25, 25);
        assertThat(window.getLoadedEntries()).hasSize(26).endsWith(older);
        assertThat(window.getButtonsBar().getButton(LOAD_MORE).isEnabled()).isFalse();
        window.dispose();
    }

    @Test
    @DisplayName("A catalog that cannot copy gets no Copy button")
    void noCopyButtonWithoutCopying() {
        // Execute
        final BrowseWindow<WorldMap> window = new BrowseWindow<>(null, catalog);

        // Verify
        assertThat(window.getButtonsBar().getButton(COPY).isVisible()).isFalse();
        window.dispose();
    }

    @Test
    @DisplayName("A copyable catalog gets a Copy button, enabled only while a row is selected")
    void copyButtonFollowsTheSelection() {
        // Prepare
        final CopyableCatalog<WorldMap> copyable = copyableCatalog();
        final BrowseWindow<WorldMap> window = new BrowseWindow<>(null, copyable);
        final boolean enabledBefore = window.getButtonsBar().getButton(COPY).isEnabled();

        // Execute
        window.getTable().setRowSelectionInterval(0, 0);

        // Verify
        assertThat(window.getButtonsBar().getButton(COPY).isVisible()).isTrue();
        assertThat(enabledBefore).as("Nothing is selected yet").isFalse();
        assertThat(window.getButtonsBar().getButton(COPY).isEnabled()).isTrue();
        window.dispose();
    }

    @Test
    @DisplayName("Copy closes the window, then hands the selected entry to the catalog")
    void copyingTheSelection() {
        // Prepare
        final CopyableCatalog<WorldMap> copyable = copyableCatalog();
        final BrowseWindow<WorldMap> window = new BrowseWindow<>(null, copyable);
        final boolean[] displayableWhenCopied = {true};
        doAnswer(invocation -> {
            displayableWhenCopied[0] = window.isDisplayable();
            return null;
        }).when(copyable).copy(any());
        window.getTable().setRowSelectionInterval(1, 1);

        // Execute
        window.getButtonsBar().getButton(COPY).doClick();

        // Verify
        verify(copyable).copy(older);
        assertThat(displayableWhenCopied[0]).as("The window is closed before the copy opens anything").isFalse();
    }

    private CopyableCatalog<WorldMap> copyableCatalog() {
        final CopyableCatalog<WorldMap> copyable = mock(CopyableCatalog.class);
        when(copyable.getEntryName()).thenReturn("Map");
        when(copyable.createPreviewPanel()).thenReturn(previewPanel);
        when(copyable.describeSize(any())).thenReturn("64 × 9");
        when(copyable.findPage(0, 25)).thenReturn(List.of(newest, older));
        return copyable;
    }

    private WorldMap entry(final String id, final String title) {
        return WorldMap.builder().id(id).title(title).dimensions(new WorldMapDimensions(64, 9)).build();
    }

    private static final class RecordingPreview extends BrowsePreviewPanel<WorldMap> {
        private WorldMap previewed;

        @Override
        public void renderPreview(final WorldMap entry) {
            previewed = entry;
        }
    }
}
