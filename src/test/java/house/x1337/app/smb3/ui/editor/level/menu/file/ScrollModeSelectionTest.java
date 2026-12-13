package house.x1337.app.smb3.ui.editor.level.menu.file;

import house.x1337.app.smb3.enumeration.ScrollMode;
import house.x1337.app.smb3.model.game.camera.CameraTimeline;
import house.x1337.app.smb3.model.game.camera.CameraTimelineEntry;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

import static house.x1337.app.smb3.enumeration.ScrollMode.PLAYER_DRIVEN;
import static house.x1337.app.smb3.enumeration.ScrollMode.XY_TO_TIME_FUNCTION;
import static house.x1337.app.smb3.enumeration.ScrollMode.X_AXIS_AUTO_FAST;
import static house.x1337.app.smb3.enumeration.ScrollMode.X_AXIS_AUTO_NORMAL;
import static house.x1337.app.smb3.enumeration.ScrollMode.X_AXIS_AUTO_SLOW;
import static house.x1337.app.smb3.ui.editor.level.menu.file.ScrollModeSelection.NO_TIMELINE;
import static house.x1337.app.smb3.ui.editor.level.menu.file.ScrollModeSelection.TIMELINE_REQUIRED;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * The Save Scene window's scroll mode and camera timeline choice, without the window: the modes offered, when a
 * timeline can be loaded, what a rejected file does, and what is saved.
 */
class ScrollModeSelectionTest {
    private static final Path FILE = Path.of("timeline.json");

    private final CameraTimelineReader reader = mock(CameraTimelineReader.class);

    @Test
    @DisplayName("Every mode is offered in the editor's order, player driven first")
    void offersEveryModeInEditorOrder() {
        // Prepare
        final ScrollModeSelection selection = new ScrollModeSelection(reader, null, null);

        // Execute
        final List<ScrollMode> choices = selection.choices();

        // Verify
        assertThat(choices).containsExactly(
            PLAYER_DRIVEN,
            X_AXIS_AUTO_SLOW,
            X_AXIS_AUTO_NORMAL,
            X_AXIS_AUTO_FAST,
            XY_TO_TIME_FUNCTION
        );
    }

    @Test
    @DisplayName("A new scene starts player driven, with no timeline and the timeline row disabled")
    void aNewSceneStartsPlayerDriven() {
        // Prepare
        final ScrollModeSelection selection = new ScrollModeSelection(reader, null, null);

        // Execute & Verify
        assertThat(selection.getScrollMode()).isEqualTo(PLAYER_DRIVEN);
        assertThat(selection.isTimelineLoadable()).isFalse();
        assertThat(selection.describeTimeline()).isEqualTo(NO_TIMELINE);
        assertThat(selection.refusalToSave()).isEmpty();
    }

    @Test
    @DisplayName("A stored scene opens on its mode and timeline, and the timeline can be loaded only for that mode")
    void aStoredSceneOpensOnItsMode() {
        // Prepare
        final ScrollModeSelection selection = new ScrollModeSelection(reader, XY_TO_TIME_FUNCTION, timeline(0, 1468));

        // Execute & Verify
        assertThat(selection.getScrollMode()).isEqualTo(XY_TO_TIME_FUNCTION);
        assertThat(selection.isTimelineLoadable()).isTrue();
        assertThat(selection.describeTimeline()).isEqualTo("1469 entries, ticks 0 to 1468");
        selection.select(X_AXIS_AUTO_SLOW);
        assertThat(selection.isTimelineLoadable()).isFalse();
    }

    @Test
    @DisplayName("A loaded file becomes the timeline")
    void aLoadedFileBecomesTheTimeline() {
        // Prepare
        final ScrollModeSelection selection = new ScrollModeSelection(reader, XY_TO_TIME_FUNCTION, null);
        final CameraTimeline loaded = timeline(0, 0);
        when(reader.read(FILE)).thenReturn(loaded);

        // Execute
        final Optional<String> refusal = selection.load(FILE);

        // Verify
        assertThat(refusal).isEmpty();
        assertThat(selection.getCameraTimeline()).isSameAs(loaded);
        assertThat(selection.describeTimeline()).isEqualTo("1 entry, ticks 0 to 0");
    }

    @Test
    @DisplayName("A rejected file gives the reason and keeps the current timeline")
    void aRejectedFileKeepsTheCurrentTimeline() {
        // Prepare
        final CameraTimeline current = timeline(0, 9);
        final ScrollModeSelection selection = new ScrollModeSelection(reader, XY_TO_TIME_FUNCTION, current);
        when(reader.read(FILE)).thenThrow(new CameraTimelineRejectedException("The timeline has no entries."));

        // Execute
        final Optional<String> refusal = selection.load(FILE);

        // Verify
        assertThat(refusal).contains("The timeline has no entries.");
        assertThat(selection.getCameraTimeline()).isSameAs(current);
    }

    @Test
    @DisplayName("The camera timeline mode cannot be saved without a timeline")
    void theTimelineModeNeedsATimeline() {
        // Prepare
        final ScrollModeSelection selection = new ScrollModeSelection(reader, PLAYER_DRIVEN, null);

        // Execute
        selection.select(XY_TO_TIME_FUNCTION);

        // Verify
        assertThat(selection.refusalToSave()).contains(TIMELINE_REQUIRED);
    }

    @Test
    @DisplayName("The camera timeline mode saves its timeline")
    void theTimelineModeSavesItsTimeline() {
        // Prepare
        final CameraTimeline current = timeline(0, 3);
        final ScrollModeSelection selection = new ScrollModeSelection(reader, XY_TO_TIME_FUNCTION, current);

        // Execute
        final CameraTimeline saved = selection.timelineToSave();

        // Verify
        assertThat(selection.refusalToSave()).isEmpty();
        assertThat(saved).isSameAs(current);
    }

    @Test
    @DisplayName("Any other mode saves no timeline, even one loaded before")
    void otherModesDropTheTimeline() {
        // Prepare
        final ScrollModeSelection selection = new ScrollModeSelection(reader, XY_TO_TIME_FUNCTION, timeline(0, 3));

        // Execute
        selection.select(X_AXIS_AUTO_NORMAL);

        // Verify
        assertThat(selection.refusalToSave()).isEmpty();
        assertThat(selection.timelineToSave()).isNull();
    }

    private CameraTimeline timeline(final int firstTick, final int lastTick) {
        return new CameraTimeline(IntStream.rangeClosed(firstTick, lastTick)
            .mapToObj(tick -> new CameraTimelineEntry(tick, tick, 239))
            .toList());
    }
}
