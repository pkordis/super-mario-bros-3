package house.x1337.app.smb3.ui.editor.map.tab;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;

/** A world map passes with exactly one Start tile; none or several are refused with the cells listed. */
class WorldMapStartTileCheckTest {
    private final WorldMapStartTileCheck check = new WorldMapStartTileCheck();

    @Test
    @DisplayName("A single Start tile passes")
    void aSingleStartTilePasses() {
        // Execute
        final Optional<String> problem = check.describeProblem(List.of(of(3, 4)));

        // Verify
        assertThat(problem).isEmpty();
    }

    @Test
    @DisplayName("A map without a Start tile is refused")
    void noStartTileIsRefused() {
        // Execute
        final Optional<String> problem = check.describeProblem(List.of());

        // Verify
        assertThat(problem).contains(
            "The map has no Start tile.\nA map needs exactly one Start tile to be saved or run."
        );
    }

    @Test
    @DisplayName("A map with several Start tiles is refused, listing their cells")
    void severalStartTilesAreRefused() {
        // Execute
        final Optional<String> problem = check.describeProblem(List.of(of(30, 1), of(2, 4)));

        // Verify
        assertThat(problem).contains("""
            The map has 2 Start tiles:
              col=30  row=1
              col=2  row=4
            A map needs exactly one Start tile to be saved or run.""");
    }
}
