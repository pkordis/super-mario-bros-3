package house.x1337.app.smb3.ui.editor.level.virtualobject.linkage;

import house.x1337.app.smb3.model.game.portal.Portal;

public record PortalLinkagePair(
    Portal entrance,
    Portal exit
) {
    public boolean isDangling() {
        return exit == null;
    }
}
