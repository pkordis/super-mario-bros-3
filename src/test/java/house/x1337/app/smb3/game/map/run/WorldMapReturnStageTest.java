package house.x1337.app.smb3.game.map.run;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static house.x1337.app.smb3.game.map.run.WorldMapReturnStage.BONUSES;
import static house.x1337.app.smb3.game.map.run.WorldMapReturnStage.CLEAR_EFFECT;
import static house.x1337.app.smb3.game.map.run.WorldMapReturnStage.LAST_WAIT;
import static house.x1337.app.smb3.game.map.run.WorldMapReturnStage.LOCKS;
import static house.x1337.app.smb3.game.map.run.WorldMapReturnStage.MARCH;
import static house.x1337.app.smb3.game.map.run.WorldMapReturnStage.OVER;
import static house.x1337.app.smb3.game.map.run.WorldMapReturnStage.SKID_BACK;
import static house.x1337.app.smb3.game.map.run.WorldMapReturnStage.WAIT_BEFORE_THE_CLEAR_EFFECT;
import static house.x1337.app.smb3.game.map.run.WorldMapReturnStage.WAIT_BEFORE_THE_MARCH;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class WorldMapReturnStageTest {

    @Test
    @DisplayName("Next walks a clear's stages from the first wait to the end")
    void nextWalksTheClearSequence() {
        // Execute
        final List<WorldMapReturnStage> walked = walkFrom(WAIT_BEFORE_THE_CLEAR_EFFECT);

        // Verify
        assertThat(walked).containsExactly(
            WAIT_BEFORE_THE_CLEAR_EFFECT, CLEAR_EFFECT, LOCKS, BONUSES, WAIT_BEFORE_THE_MARCH, MARCH, LAST_WAIT, OVER
        );
    }

    @Test
    @DisplayName("Next walks a death's stages from the skid back to the end")
    void nextWalksTheDeathSequence() {
        // Execute
        final List<WorldMapReturnStage> walked = walkFrom(SKID_BACK);

        // Verify
        assertThat(walked).containsExactly(SKID_BACK, MARCH, LAST_WAIT, OVER);
    }

    @Test
    @DisplayName("There is no stage after the last one")
    void nothingFollowsTheLastStage() {
        // Execute & Verify
        assertThatThrownBy(OVER::next).isInstanceOf(IllegalStateException.class);
    }

    private List<WorldMapReturnStage> walkFrom(final WorldMapReturnStage first) {
        final List<WorldMapReturnStage> walked = new ArrayList<>(List.of(first));
        while (walked.getLast() != OVER) {
            walked.add(walked.getLast().next());
        }
        return walked;
    }
}
