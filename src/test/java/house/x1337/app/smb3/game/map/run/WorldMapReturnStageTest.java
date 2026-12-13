package house.x1337.app.smb3.game.map.run;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;

import static house.x1337.app.smb3.game.map.run.WorldMapReturnStage.BONUSES;
import static house.x1337.app.smb3.game.map.run.WorldMapReturnStage.CLEAR_EFFECT;
import static house.x1337.app.smb3.game.map.run.WorldMapReturnStage.LAST_WAIT;
import static house.x1337.app.smb3.game.map.run.WorldMapReturnStage.LOCKS;
import static house.x1337.app.smb3.game.map.run.WorldMapReturnStage.MARCH;
import static house.x1337.app.smb3.game.map.run.WorldMapReturnStage.OVER;
import static house.x1337.app.smb3.game.map.run.WorldMapReturnStage.WAIT_BEFORE_THE_CLEAR_EFFECT;
import static house.x1337.app.smb3.game.map.run.WorldMapReturnStage.WAIT_BEFORE_THE_MARCH;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class WorldMapReturnStageTest {

    @Test
    @DisplayName("The stage orders are unique and run from 0 without gaps")
    void theOrdersAreContiguous() {
        // Execute
        final List<Integer> orders = Arrays.stream(WorldMapReturnStage.values())
            .map(WorldMapReturnStage::getOrder)
            .sorted()
            .toList();

        // Verify
        assertThat(orders).isEqualTo(IntStream.range(0, WorldMapReturnStage.values().length).boxed().toList());
    }

    @Test
    @DisplayName("Next walks the stages from the first wait to the end")
    void nextWalksTheSequence() {
        // Prepare
        final List<WorldMapReturnStage> walked = new ArrayList<>(List.of(WAIT_BEFORE_THE_CLEAR_EFFECT));

        // Execute
        while (walked.getLast() != OVER) {
            walked.add(walked.getLast().next());
        }

        // Verify
        assertThat(walked).containsExactly(
            WAIT_BEFORE_THE_CLEAR_EFFECT, CLEAR_EFFECT, LOCKS, BONUSES, WAIT_BEFORE_THE_MARCH, MARCH, LAST_WAIT, OVER
        );
    }

    @Test
    @DisplayName("There is no stage after the last one")
    void nothingFollowsTheLastStage() {
        // Execute & Verify
        assertThatThrownBy(OVER::next).isInstanceOf(IllegalStateException.class);
    }
}
