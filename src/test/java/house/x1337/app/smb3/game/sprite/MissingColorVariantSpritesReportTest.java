package house.x1337.app.smb3.game.sprite;

import house.x1337.app.smb3.model.game.ColorVariant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.concurrent.ExecutionException;

import static org.assertj.core.api.Assertions.assertThat;

/** A run that stops on missing color variant sprites is explained by object type and variant. */
class MissingColorVariantSpritesReportTest {
    private final MissingColorVariantSpritesReport report = new MissingColorVariantSpritesReport();
    private final MissingColorVariantSpritesException missing = new MissingColorVariantSpritesException(
        "Coin (flipping)",
        new ColorVariant(1),
        new IllegalStateException("Missing sprite: classpath:/sprites/object/coin/flipping/1/frame_0.png")
    );

    @Test
    @DisplayName("The missing sprites are found among an error's causes; another error has none")
    void theMissingSpritesAreFoundAmongTheCauses() {
        // Execute & Verify
        assertThat(report.findIn(new IllegalStateException("Level build failed", new ExecutionException(missing))))
            .containsSame(missing);
        assertThat(report.findIn(new IllegalStateException("Something else"))).isEmpty();
        assertThat(report.findIn(null)).isEmpty();
    }

    @Test
    @DisplayName("The dialog names the object type, the variant, the missing file and the folder the sprites go into")
    void theDialogExplainsWhatIsMissing() {
        // Execute
        final String message = missing.dialogMessage();

        // Verify
        assertThat(message)
            .startsWith("The sprites of object type: Coin (flipping), variant 1 are missing.")
            .contains("sprites/object/coin/flipping/1/frame_0.png")
            .contains("1/ subfolder");
    }

    @Test
    @DisplayName("For variant 0 the dialog points to the 0/ subfolder, as for any other variant")
    void theDefaultVariantHasItsOwnFolder() {
        // Prepare
        final MissingColorVariantSpritesException missingDefault = new MissingColorVariantSpritesException(
            "Goomba (normal)",
            ColorVariant.DEFAULT,
            new IllegalStateException("Missing sprite: sprites/enemy/goomba/normal/0/goomba_left.png")
        );

        // Execute & Verify
        assertThat(missingDefault.dialogMessage()).contains("0/ subfolder");
    }
}
