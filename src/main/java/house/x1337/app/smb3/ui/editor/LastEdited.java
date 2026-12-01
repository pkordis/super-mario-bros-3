package house.x1337.app.smb3.ui.editor;

import house.x1337.app.smb3.ui.editor.tab.core.BaseEditorTab;

import java.util.function.Supplier;

/**
 * An item an editor reopens at start: when it was last saved, and how to open it in a tab.
 */
public record LastEdited(long updatedAt, Supplier<BaseEditorTab> opener) {
}
