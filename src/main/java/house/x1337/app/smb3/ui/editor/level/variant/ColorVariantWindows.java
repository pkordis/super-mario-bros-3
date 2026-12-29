package house.x1337.app.smb3.ui.editor.level.variant;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.ui.editor.GameEditorWindow;

import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;

/** Opens Create Variant, kept behind one bean so the menus that open it can be exercised without opening windows. */
@Singleton
public class ColorVariantWindows {
    public void openCreation(final ColorVariantSource source) {
        getBean(CreateColorVariantWindow.class, getBean(GameEditorWindow.class), source).setVisible(true);
    }
}
