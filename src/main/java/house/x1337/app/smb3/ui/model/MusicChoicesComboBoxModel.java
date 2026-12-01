package house.x1337.app.smb3.ui.model;

import house.x1337.app.smb3.enumeration.GameContext;
import house.x1337.app.smb3.enumeration.MusicTrack;
import lombok.RequiredArgsConstructor;

import javax.swing.DefaultComboBoxModel;

@RequiredArgsConstructor
public class MusicChoicesComboBoxModel extends DefaultComboBoxModel<MusicTrack> {
    private final GameContext gameContext;

    private void init() {
        addElement(null);
        for (final MusicTrack track : MusicTrack.values()) {
            if (track.isLooping() && track.getContext() == gameContext) {
                addElement(track);
            }
        }
    }

    public static MusicChoicesComboBoxModel forContext(final GameContext gameContext) {
        final MusicChoicesComboBoxModel model = new MusicChoicesComboBoxModel(gameContext);
        model.init();
        return model;
    }
}
