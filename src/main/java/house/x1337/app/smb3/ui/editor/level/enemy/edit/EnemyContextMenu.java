package house.x1337.app.smb3.ui.editor.level.enemy.edit;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.model.game.enemy.EnemyStamp;
import house.x1337.app.smb3.ui.editor.level.variant.ColorVariantSource.EnemySource;
import house.x1337.app.smb3.ui.editor.level.variant.ColorVariantWindows;
import lombok.RequiredArgsConstructor;

import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import java.util.function.Supplier;

import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;

@Singleton
@RequiredArgsConstructor
public class EnemyContextMenu {
    static final String CREATE_VARIANT = "Create Variant...";

    private final EnemyWindows enemyWindows;

    /** The menu of a palette entry; {@code enemy} gives the entry's stamp as it is when the menu is used. */
    public JPopupMenu forEnemy(final Supplier<EnemyStamp> enemy) {
        final JMenuItem edit = new JMenuItem("Edit");
        edit.addActionListener(event -> enemyWindows.openEditor(enemy.get()));
        final JPopupMenu menu = new JPopupMenu();
        menu.add(edit);
        if (enemy.get().hasColorVariants()) {
            final JMenuItem createVariant = new JMenuItem(CREATE_VARIANT);
            // Looked up on use: the palettes build their menus with this class, and Create Variant needs the palettes
            createVariant.addActionListener(event -> getBean(ColorVariantWindows.class)
                .openCreation(new EnemySource(enemy.get())));
            menu.add(createVariant);
        }
        return menu;
    }
}
