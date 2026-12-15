package house.x1337.app.smb3.ui.editor.level.virtualobject;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.enumeration.WoodenPlatformBehaviour;
import org.jspecify.annotations.NonNull;

import javax.swing.DefaultListCellRenderer;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.util.Optional;

import static java.awt.BorderLayout.CENTER;
import static java.awt.BorderLayout.NORTH;
import static javax.swing.JOptionPane.OK_CANCEL_OPTION;
import static javax.swing.JOptionPane.OK_OPTION;
import static javax.swing.JOptionPane.PLAIN_MESSAGE;
import static javax.swing.JOptionPane.showConfirmDialog;

/**
 * The modal window that picks how a wooden platform moves, kept behind one bean so the placement logic in
 * {@code LevelSceneEditorTab} can be exercised without opening windows.
 */
@Singleton
public class PlatformBehaviourPrompt {
    /**
     * @param current the platform's behavior now, preselected; {@code null} for none
     * @return the behavior picked, or empty when the author canceled
     */
    public Optional<WoodenPlatformBehaviour> ask(final Component parent, final WoodenPlatformBehaviour current) {
        final JComboBox<WoodenPlatformBehaviour> behaviours = createBehaviours(current);
        final JPanel panel = new JPanel(new BorderLayout(0, 6));
        panel.add(new JLabel("How does this wooden platform move?"), NORTH);
        panel.add(behaviours, CENTER);
        final int answer = showConfirmDialog(
            parent,
            panel,
            "Wooden Platform Behaviour",
            OK_CANCEL_OPTION,
            PLAIN_MESSAGE
        );
        if (answer != OK_OPTION) {
            return Optional.empty();
        }
        return Optional.ofNullable((WoodenPlatformBehaviour) behaviours.getSelectedItem());
    }

    @NonNull
    private JComboBox<WoodenPlatformBehaviour> createBehaviours(WoodenPlatformBehaviour current) {
        final JComboBox<WoodenPlatformBehaviour> behaviours = new JComboBox<>(WoodenPlatformBehaviour.values());
        behaviours.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(
                final JList<?> list,
                final Object value,
                final int index,
                final boolean selected,
                final boolean focused
            ) {
                final Object label = value instanceof final WoodenPlatformBehaviour behaviour
                    ? behaviour.getLabel()
                    : value;
                return super.getListCellRendererComponent(list, label, index, selected, focused);
            }
        });
        if (current != null) {
            behaviours.setSelectedItem(current);
        }
        return behaviours;
    }
}
