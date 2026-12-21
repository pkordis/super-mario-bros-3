package house.x1337.app.smb3.game.level.area;

import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.LevelSceneDimensions;

import java.util.Optional;

/** Whether four corner cells make a moving area: a rectangle inside the scene, possibly one cell wide or high. */
public interface MovingAreaRules {
    String MISSING_CORNER = "Set all four corners first.";
    String UPPER_ROW = "The upper left and upper right corners must be on the same row.";
    String LOWER_ROW = "The lower left and lower right corners must be on the same row.";
    String LEFT_COLUMN = "The upper left and lower left corners must be in the same column.";
    String RIGHT_COLUMN = "The upper right and lower right corners must be in the same column.";
    String LEFT_OF_RIGHT = "The left corners must not be to the right of the right corners.";
    String ABOVE_LOWER = "The upper corners must not be below the lower corners.";
    String OUTSIDE = "Every corner must be inside the scene.";

    /** @return the first rule the corners break, as a sentence for the author; empty when they make a rectangle */
    default Optional<String> validate(
        final Coordinates upperLeft,
        final Coordinates upperRight,
        final Coordinates lowerLeft,
        final Coordinates lowerRight,
        final LevelSceneDimensions dimensions
    ) {
        if (upperLeft == null || upperRight == null || lowerLeft == null || lowerRight == null) {
            return Optional.of(MISSING_CORNER);
        }
        if (upperLeft.y() != upperRight.y()) {
            return Optional.of(UPPER_ROW);
        }
        if (lowerLeft.y() != lowerRight.y()) {
            return Optional.of(LOWER_ROW);
        }
        if (upperLeft.x() != lowerLeft.x()) {
            return Optional.of(LEFT_COLUMN);
        }
        if (upperRight.x() != lowerRight.x()) {
            return Optional.of(RIGHT_COLUMN);
        }
        if (upperLeft.x() > upperRight.x()) {
            return Optional.of(LEFT_OF_RIGHT);
        }
        if (upperLeft.y() > lowerLeft.y()) {
            return Optional.of(ABOVE_LOWER);
        }
        if (upperLeft.x() < 0 || upperLeft.y() < 0
            || lowerRight.x() >= dimensions.columns() || lowerRight.y() >= dimensions.rows()) {
            return Optional.of(OUTSIDE);
        }
        return Optional.empty();
    }
}
