package house.x1337.app.smb3.ui.editor.component;

import house.x1337.app.smb3.model.game.Coordinates;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.Component;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * A chosen size is applied only when it cuts nothing; otherwise the author is shown what is in the way and the grid
 * keeps its size. Level scenes and world maps share this.
 */
class GridResizerTest {
    private final GridResizer resizer = spy(new GridResizer());
    private final ResizableGrid grid = mock(ResizableGrid.class);
    private final Component parent = mock(Component.class);

    @BeforeEach
    void prepare() {
        doNothing().when(resizer).showRefusal(any(), anyString(), anyMap());
        when(grid.getGridSize()).thenReturn(new GridSize(64, 9));
    }

    @Test
    @DisplayName("A size that cuts nothing resizes the grid")
    void resizesWhenNothingIsCut() {
        // Prepare
        when(grid.findContentCutBy(64, 20)).thenReturn(Map.of());

        // Execute
        resizer.resize(parent, grid, new GridSize(64, 20), "Cannot Resize Map");

        // Verify
        verify(grid).resizeGrid(64, 20);
        verify(resizer, never()).showRefusal(any(), anyString(), anyMap());
    }

    @Test
    @DisplayName("A size that would cut content is refused, listing what is in the way, and the size stays")
    void refusesWhenContentIsCut() {
        // Prepare
        final Map<String, List<Coordinates>> cut = Map.of("Background", List.of(of(63, 3)));
        when(grid.findContentCutBy(60, 9)).thenReturn(cut);

        // Execute
        resizer.resize(parent, grid, new GridSize(60, 9), "Cannot Resize Map");

        // Verify
        verify(resizer).showRefusal(parent, "Cannot Resize Map", cut);
        verify(grid, never()).resizeGrid(anyInt(), anyInt());
    }

    @Test
    @DisplayName("A chosen edge is passed to the check and to the resize")
    void theEdgeIsPassedOn() {
        // Prepare
        when(grid.findContentCutBy(70, 12, GridResizeEdge.START)).thenReturn(Map.of());

        // Execute
        resizer.resize(parent, grid, new GridSize(70, 12), GridResizeEdge.START, "Cannot Resize Map");

        // Verify
        verify(grid).resizeGrid(70, 12, GridResizeEdge.START);
        verify(grid, never()).resizeGrid(70, 12);
    }

    @Test
    @DisplayName("Keeping the current size changes nothing")
    void sameSizeDoesNothing() {
        // Execute
        resizer.resize(parent, grid, new GridSize(64, 9), "Cannot Resize Map");

        // Verify
        verify(grid, never()).findContentCutBy(anyInt(), anyInt());
        verify(grid, never()).resizeGrid(anyInt(), anyInt());
    }

    @Test
    @DisplayName("The refusal lists each group under its heading, one cell per line as the status bar shows it")
    void listsCellsPerGroup() {
        // Prepare
        final Map<String, List<Coordinates>> cut = new LinkedHashMap<>();
        cut.put("Static Environment", List.of(of(3, 0), of(17, 4)));
        cut.put("Spawn Point", List.of(of(2, 1)));

        // Execute
        final String text = new GridResizer().describe(cut);

        // Verify
        assertThat(text).isEqualTo("""
            Static Environment
              col=3  row=0
              col=17  row=4

            Spawn Point
              col=2  row=1
            """);
    }

    @Test
    @DisplayName("A cell is cut when it sits above the rows kept at the bottom, or right of the columns kept")
    void theCutArea() {
        // Prepare
        final ResizableGrid tenByTen = new ResizableGrid() {
            @Override
            public GridSize getGridSize() {
                return new GridSize(10, 10);
            }

            @Override
            public Map<String, List<Coordinates>> findContentCutBy(final int newColumns, final int newRows) {
                return Map.of();
            }

            @Override
            public void resizeGrid(final int newColumns, final int newRows) {
            }
        };

        // Execute & Verify
        assertThat(tenByTen.isCutBy(of(0, 1), 8, 8)).as("Row 1 of 10 goes when 8 rows stay").isTrue();
        assertThat(tenByTen.isCutBy(of(0, 2), 8, 8)).isFalse();
        assertThat(tenByTen.isCutBy(of(8, 9), 8, 8)).as("Column 8 goes when 8 columns stay").isTrue();
        assertThat(tenByTen.isCutBy(of(7, 9), 8, 8)).isFalse();
    }
}
