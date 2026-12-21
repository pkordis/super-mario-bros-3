package house.x1337.app.smb3.game.level.area;

import house.x1337.app.smb3.model.game.LevelSceneDimensions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static house.x1337.app.smb3.game.level.area.MovingAreaRules.ABOVE_LOWER;
import static house.x1337.app.smb3.game.level.area.MovingAreaRules.LEFT_COLUMN;
import static house.x1337.app.smb3.game.level.area.MovingAreaRules.LEFT_OF_RIGHT;
import static house.x1337.app.smb3.game.level.area.MovingAreaRules.LOWER_ROW;
import static house.x1337.app.smb3.game.level.area.MovingAreaRules.MISSING_CORNER;
import static house.x1337.app.smb3.game.level.area.MovingAreaRules.OUTSIDE;
import static house.x1337.app.smb3.game.level.area.MovingAreaRules.RIGHT_COLUMN;
import static house.x1337.app.smb3.game.level.area.MovingAreaRules.UPPER_ROW;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;

/** Four corners make a moving area only when they make a rectangle inside the scene. */
class MovingAreaRulesTest {
    private static final LevelSceneDimensions DIMENSIONS = new LevelSceneDimensions(20, 12);

    private final MovingAreaRules rules = new MovingAreaRules() { };

    @Test
    @DisplayName("A rectangle inside the scene is accepted, one cell wide or high included")
    void aRectangleIsAccepted() {
        // Execute & Verify
        assertThat(rules.validate(of(2, 1), of(9, 1), of(2, 4), of(9, 4), DIMENSIONS)).isEmpty();
        assertThat(rules.validate(of(2, 1), of(2, 1), of(2, 1), of(2, 1), DIMENSIONS)).isEmpty();
        assertThat(rules.validate(of(0, 0), of(19, 0), of(0, 11), of(19, 11), DIMENSIONS)).isEmpty();
    }

    @Test
    @DisplayName("Each broken rule is named: a missing corner, rows, columns, swapped sides, or outside the scene")
    void eachBrokenRuleIsNamed() {
        // Execute & Verify
        assertThat(rules.validate(null, of(9, 1), of(2, 4), of(9, 4), DIMENSIONS)).contains(MISSING_CORNER);
        assertThat(rules.validate(of(2, 1), of(9, 2), of(2, 4), of(9, 4), DIMENSIONS)).contains(UPPER_ROW);
        assertThat(rules.validate(of(2, 1), of(9, 1), of(2, 4), of(9, 5), DIMENSIONS)).contains(LOWER_ROW);
        assertThat(rules.validate(of(2, 1), of(9, 1), of(3, 4), of(9, 4), DIMENSIONS)).contains(LEFT_COLUMN);
        assertThat(rules.validate(of(2, 1), of(9, 1), of(2, 4), of(8, 4), DIMENSIONS)).contains(RIGHT_COLUMN);
        assertThat(rules.validate(of(9, 1), of(2, 1), of(9, 4), of(2, 4), DIMENSIONS)).contains(LEFT_OF_RIGHT);
        assertThat(rules.validate(of(2, 4), of(9, 4), of(2, 1), of(9, 1), DIMENSIONS)).contains(ABOVE_LOWER);
        assertThat(rules.validate(of(2, 1), of(20, 1), of(2, 4), of(20, 4), DIMENSIONS)).contains(OUTSIDE);
    }
}
