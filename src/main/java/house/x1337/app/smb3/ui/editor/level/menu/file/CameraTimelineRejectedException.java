package house.x1337.app.smb3.ui.editor.level.menu.file;

/** A camera timeline file that cannot be used; the message says why, in words the author can act on. */
public final class CameraTimelineRejectedException extends RuntimeException {
    public CameraTimelineRejectedException(final String reason) {
        super(reason);
    }

    public CameraTimelineRejectedException(final String reason, final Throwable cause) {
        super(reason, cause);
    }
}
