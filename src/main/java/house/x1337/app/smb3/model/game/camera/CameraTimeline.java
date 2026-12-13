package house.x1337.app.smb3.model.game.camera;

import java.util.List;

/**
 * The camera positions of a scene scrolled by {@code ScrollMode.XY_TO_TIME_FUNCTION}, by gameplay tick. The first
 * entry is at tick 0 and the ticks rise strictly; after the last entry the camera stays where it is.
 */
public record CameraTimeline(List<CameraTimelineEntry> entries) {
    public CameraTimeline {
        entries = entries == null ? List.of() : List.copyOf(entries);
    }
}
