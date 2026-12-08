package house.x1337.app.smb3.jme3.core;

/**
 * How far, in game units, the camera may look past a scene's left, right and top edges: the room a frame drawn over
 * the screen's edges takes. The bottom edge gets none.
 */
public record ViewMargins(float left, float right, float top) {
}
