package house.x1337.app.smb3.ui.editor.level.tile.edit.paint;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.Color;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

import static house.x1337.app.smb3.ui.editor.level.tile.edit.paint.MesenPalette.COLUMNS;
import static house.x1337.app.smb3.ui.editor.level.tile.edit.paint.MesenPalette.ROWS;
import static org.assertj.core.api.Assertions.assertThat;

/** Mesen's palette as the colour picker offers it, and the hex box's reading of a colour. */
class PaletteColoursTest {
    private final MesenPalette palette = new MesenPalette();
    private final HexColourParser parser = new HexColourParser();

    @Test
    @DisplayName("Every distinct colour of the palette is offered once, white as FFFFFF")
    void everyColourIsOfferedOnce() {
        // Prepare
        final Set<Color> offered = new HashSet<>();
        int cells = 0;

        // Execute
        for (int row = 0; row < ROWS; row++) {
            for (int column = 0; column < COLUMNS; column++) {
                final Optional<Color> colour = palette.colourAt(row, column);
                if (colour.isPresent()) {
                    cells++;
                    offered.add(colour.get());
                }
            }
        }

        // Verify
        assertThat(cells).isEqualTo(offered.size()).isEqualTo(54);
        assertThat(palette.colourAt(2, 0)).contains(Color.WHITE);
        assertThat(palette.colourAt(3, 0)).as("White again").isEmpty();
        assertThat(palette.colourAt(0, 13)).contains(Color.BLACK);
        assertThat(palette.colourAt(0, 14)).as("Black again").isEmpty();
        assertThat(palette.colourAt(3, 12)).contains(new Color(0xB5EBF2));
    }

    @Test
    @DisplayName("A hex colour is six digits, with or without a leading #, in either case")
    void readsHexColours() {
        // Execute & Verify
        assertThat(parser.parse("#B5EBF2")).contains(new Color(0xB5EBF2));
        assertThat(parser.parse(" b5ebf2 ")).contains(new Color(0xB5EBF2));
        assertThat(parser.parse("#B5EBF")).isEmpty();
        assertThat(parser.parse("#B5EBF2FF")).isEmpty();
        assertThat(parser.parse("GGGGGG")).isEmpty();
        assertThat(parser.parse(null)).isEmpty();
        assertThat(parser.format(new Color(0x0A0B0C))).isEqualTo("#0A0B0C");
    }
}
