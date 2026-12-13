package house.x1337.app.smb3.ui.editor.level.menu.file;

import house.x1337.app.smb3.enumeration.ScrollMode;
import house.x1337.app.smb3.model.game.camera.CameraTimeline;
import house.x1337.app.smb3.model.game.camera.CameraTimelineEntry;
import lombok.Getter;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static house.x1337.app.smb3.enumeration.ScrollMode.PLAYER_DRIVEN;
import static house.x1337.app.smb3.enumeration.ScrollMode.XY_TO_TIME_FUNCTION;

/**
 * The Save Scene window's scroll mode and camera timeline, kept apart from Swing. A timeline can be loaded only while
 * {@code XY_TO_TIME_FUNCTION} is chosen, that mode cannot be saved without one, and the other modes save none.
 */
public final class ScrollModeSelection {
    static final String NO_TIMELINE = "None";
    static final String TIMELINE_REQUIRED =
        "A scene scrolled by a camera timeline needs one: load a camera timeline file first.";

    private final CameraTimelineReader reader;
    @Getter
    private ScrollMode scrollMode;
    @Getter
    private CameraTimeline cameraTimeline;

    public ScrollModeSelection(
        final CameraTimelineReader reader,
        final ScrollMode scrollMode,
        final CameraTimeline cameraTimeline
    ) {
        this.reader = reader;
        this.scrollMode = scrollMode == null ? PLAYER_DRIVEN : scrollMode;
        this.cameraTimeline = cameraTimeline;
    }

    public List<ScrollMode> choices() {
        return PLAYER_DRIVEN.inEditorOrder();
    }

    public void select(final ScrollMode mode) {
        scrollMode = mode == null ? PLAYER_DRIVEN : mode;
    }

    public boolean isTimelineLoadable() {
        return scrollMode == XY_TO_TIME_FUNCTION;
    }

    /** @return the reason the file was rejected, in which case the current timeline stays; empty once loaded */
    public Optional<String> load(final Path file) {
        try {
            cameraTimeline = reader.read(file);
            return Optional.empty();
        } catch (final CameraTimelineRejectedException exception) {
            return Optional.of(exception.getMessage());
        }
    }

    public String describeTimeline() {
        if (cameraTimeline == null || cameraTimeline.entries().isEmpty()) {
            return NO_TIMELINE;
        }
        final List<CameraTimelineEntry> entries = cameraTimeline.entries();
        return "%d %s, ticks %d to %d".formatted(
            entries.size(),
            entries.size() == 1 ? "entry" : "entries",
            entries.getFirst().tick(),
            entries.getLast().tick()
        );
    }

    /** @return why the scene cannot be saved with this choice; empty when it can */
    public Optional<String> refusalToSave() {
        return scrollMode == XY_TO_TIME_FUNCTION && cameraTimeline == null
            ? Optional.of(TIMELINE_REQUIRED)
            : Optional.empty();
    }

    public CameraTimeline timelineToSave() {
        return scrollMode == XY_TO_TIME_FUNCTION ? cameraTimeline : null;
    }
}
