package house.x1337.app.smb3.ui.editor.level.variant;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.ui.editor.GameEditorWindow;
import house.x1337.app.smb3.ui.editor.level.variant.ColorVariantSource.ObjectStampSource;

import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static house.x1337.app.smb3.ui.editor.level.variant.ColorVariantWindowMode.CREATE;
import static house.x1337.app.smb3.ui.editor.level.variant.ColorVariantWindowMode.EDIT;

/**
 * Opens the color variant window, kept behind one bean so the menus that open it can be exercised without opening
 * windows.
 */
@Singleton
public class ColorVariantWindows {
    public void openCreation(final ColorVariantSource source) {
        open(source, CREATE);
    }

    public void openEdit(final ObjectStampSource source) {
        open(source, EDIT);
    }

    private void open(
        final ColorVariantSource source,
        final ColorVariantWindowMode mode
    ) {
        getBean(ColorVariantWindow.class, getBean(GameEditorWindow.class), source, mode).setVisible(true);
    }
}
