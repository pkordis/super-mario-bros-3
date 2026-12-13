package house.x1337.app.smb3.model.game.camera;

/**
 * Where the camera's top-left corner goes, in level pixels with row 0 at the top, once the run reaches {@code tick}.
 */
public record CameraTimelineEntry(
    int tick,
    int x,
    int y
) {
}
