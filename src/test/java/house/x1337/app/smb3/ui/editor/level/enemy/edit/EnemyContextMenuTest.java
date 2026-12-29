package house.x1337.app.smb3.ui.editor.level.enemy.edit;

import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.model.game.enemy.EnemyStamp;
import house.x1337.app.smb3.ui.editor.level.variant.ColorVariantSource.EnemySource;
import house.x1337.app.smb3.ui.editor.level.variant.ColorVariantWindows;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import java.util.concurrent.atomic.AtomicReference;

import static house.x1337.app.smb3.enumeration.enemy.EnemyType.GOOMBA_NORMAL;
import static house.x1337.app.smb3.enumeration.enemy.EnemyType.HAMMER_BRO;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;

class EnemyContextMenuTest {
    private final EnemyWindows enemyWindows = mock(EnemyWindows.class);
    private final EnemyContextMenu enemyContextMenu = new EnemyContextMenu(enemyWindows);

    @Test
    @DisplayName("A palette enemy's menu holds Edit only, which opens the edit window for the entry's current stamp")
    void editOpensTheEditWindow() {
        // Prepare - the entry shows a newer copy of the stamp by the time the menu is used
        final AtomicReference<EnemyStamp> shown = new AtomicReference<>(EnemyStamp.builder().id("goomba").build());
        final JPopupMenu menu = enemyContextMenu.forEnemy(shown::get);
        final EnemyStamp edited = EnemyStamp.builder().id("goomba").build();
        shown.set(edited);

        // Execute
        final JMenuItem edit = (JMenuItem) menu.getComponent(0);
        edit.doClick();

        // Verify
        assertThat(menu.getComponentCount()).isEqualTo(1);
        assertThat(edit.getText()).isEqualTo("Edit");
        verify(enemyWindows).openEditor(edited);
    }

    @Test
    @DisplayName("A level scene enemy's menu also holds Create Variant..., opened for the entry's current stamp")
    void createVariantOpensForTheStamp() {
        // Prepare
        final EnemyStamp goomba = EnemyStamp.builder().id("goomba").enemyType(GOOMBA_NORMAL).build();
        final JPopupMenu menu = enemyContextMenu.forEnemy(() -> goomba);
        final ColorVariantWindows windows = mock(ColorVariantWindows.class);

        // Execute
        final JMenuItem createVariant = (JMenuItem) menu.getComponent(1);
        try (MockedStatic<StaticBeanFactory> beans = mockStatic(StaticBeanFactory.class)) {
            beans.when(() -> StaticBeanFactory.getBean(ColorVariantWindows.class)).thenReturn(windows);
            createVariant.doClick();
        }

        // Verify
        assertThat(createVariant.getText()).isEqualTo(EnemyContextMenu.CREATE_VARIANT);
        verify(windows).openCreation(new EnemySource(goomba));
    }

    @Test
    @DisplayName("A world map NPC has no color variants, so no Create Variant...")
    void aMapNpcHasNoCreateVariant() {
        // Execute
        final JPopupMenu menu = enemyContextMenu.forEnemy(() -> EnemyStamp.builder().enemyType(HAMMER_BRO).build());

        // Verify
        assertThat(menu.getComponentCount()).isEqualTo(1);
    }
}
