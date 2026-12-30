package house.x1337.app.smb3.ui.editor.level.variant;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** What the color variant window saves: a new stamp made from the source, or the edits on the source itself. */
@Getter
@RequiredArgsConstructor
public enum ColorVariantWindowMode {
    CREATE("Create Variant"),
    EDIT("Edit Object");

    private final String title;
}
