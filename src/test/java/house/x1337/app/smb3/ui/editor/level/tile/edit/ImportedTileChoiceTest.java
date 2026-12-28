package house.x1337.app.smb3.ui.editor.level.tile.edit;

import house.x1337.app.smb3.enumeration.enemy.EnemyType;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.enemy.EnemyStamp;
import house.x1337.app.smb3.model.service.TileAmbiguity;
import house.x1337.app.smb3.model.service.TileImportResult;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.service.EnemyStampService;
import house.x1337.app.smb3.service.ObjectStampService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static house.x1337.app.smb3.enumeration.TileType.BACKGROUND_COLOR;
import static house.x1337.app.smb3.enumeration.TileType.WATER;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** The author's pick of the tile each ambiguous pattern of an import is. */
class ImportedTileChoiceTest {
    private final TileWindows tileWindows = mock(TileWindows.class);
    private final EnemyStampService enemyStampService = mock(EnemyStampService.class);
    private final ImportedTileChoice choice = new ImportedTileChoice(
        tileWindows,
        enemyStampService,
        mock(ObjectStampService.class)
    );
    private final Tile sky = Tile.builder().id(1100).type(BACKGROUND_COLOR).description("Sky").build();
    private final Tile water = Tile.builder().id(1101).type(WATER).build();
    private final TileAmbiguity ambiguity = new TileAmbiguity(
        "abc",
        List.of(sky, water),
        List.of(Coordinates.of(0, 0), Coordinates.of(1, 0))
    );

    @Test
    @DisplayName("An import with no ambiguity goes on without asking")
    void nothingToAsk() {
        // Prepare
        final TileImportResult result = new TileImportResult(new Tile[][]{{sky}}, 1, 1, List.of());

        // Execute
        final boolean settled = choice.settle(null, result);

        // Verify
        assertThat(settled).isTrue();
        verifyNoInteractions(tileWindows);
    }

    @Test
    @DisplayName("The picked tile goes in every cell of its pattern")
    void thePickGoesInEveryCell() {
        // Prepare
        final TileImportResult result = resultWith(ambiguity);
        when(tileWindows.chooseImportedTiles(any(), any(), any())).thenReturn(Optional.of(Map.of(ambiguity, water)));

        // Execute
        final boolean settled = choice.settle(null, result);

        // Verify
        assertThat(settled).isTrue();
        assertThat(result.grid()[0]).containsExactly(water, water);
        verify(tileWindows).chooseImportedTiles(any(), any(), any());
    }

    @Test
    @DisplayName("Cancelling stops the import")
    void cancellingStopsTheImport() {
        // Prepare
        when(tileWindows.chooseImportedTiles(any(), any(), any())).thenReturn(Optional.empty());

        // Execute
        final boolean settled = choice.settle(null, resultWith(ambiguity));

        // Verify
        assertThat(settled).isFalse();
    }

    @Test
    @DisplayName("A candidate reads as its type or the stamp standing for it, then its id and description")
    void candidateLabels() {
        // Prepare
        final Tile stamped = Tile.builder().id(1102).type(BACKGROUND_COLOR).replacedByEnemyStampId("g").build();
        when(enemyStampService.findById("g"))
            .thenReturn(Optional.of(EnemyStamp.builder().enemyType(EnemyType.GOOMBA_NORMAL).build()));

        // Execute & Verify
        assertThat(choice.labelOf(sky)).isEqualTo(BACKGROUND_COLOR.getLabel() + " - #1100 Sky");
        assertThat(choice.labelOf(water)).isEqualTo(WATER.getLabel() + " - #1101");
        assertThat(choice.labelOf(stamped)).isEqualTo("Enemy: " + EnemyType.GOOMBA_NORMAL.getLabel() + " - #1102");
    }

    private TileImportResult resultWith(final TileAmbiguity ambiguity) {
        final Tile[][] grid = new Tile[1][2];
        Arrays.fill(grid[0], sky);
        return new TileImportResult(grid, 1, 2, List.of(), List.of(ambiguity));
    }
}
