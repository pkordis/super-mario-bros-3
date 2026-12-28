package house.x1337.app.smb3.ui.editor.component.browse;

import javax.swing.JButton;
import javax.swing.JPanel;
import java.awt.FlowLayout;
import java.awt.event.ActionEvent;
import java.util.function.Consumer;

import static java.awt.FlowLayout.RIGHT;

/**
 * The buttons of a {@link BrowseWindow}. Copy is hidden until the window shows it for a {@link CopyableCatalog}.
 */
public class ButtonsBar extends JPanel {
    private final JButton openButton = new JButton("Open");
    private final JButton copyButton = new JButton("Copy");
    private final JButton deleteButton = new JButton("Delete");
    private final JButton loadMoreButton = new JButton("Load More");

    public ButtonsBar() {
        super(new FlowLayout(RIGHT, 6, 0));
        copyButton.setVisible(false);
        add(loadMoreButton);
        add(deleteButton);
        add(copyButton);
        add(openButton);
    }

    public JButton getButton(final Button button) {
        return switch (button) {
            case COPY -> copyButton;
            case DELETE -> deleteButton;
            case LOAD_MORE -> loadMoreButton;
            case OPEN -> openButton;
        };
    }

    public void enable(final Button... buttons) {
        enable(true, buttons);
    }

    public void enable(
        final boolean condition,
        final Button... buttons
    ) {
        for (final Button button : buttons) {
            getButton(button).setEnabled(condition);
        }
    }

    public void disable(final Button... buttons) {
        for (final Button button : buttons) {
            getButton(button).setEnabled(false);
        }
    }

    public void onActionEvent(final Button button, final Consumer<ActionEvent> actionEventConsumer) {
        getButton(button).addActionListener(actionEventConsumer::accept);
    }

    public void onActionEvent(final Button button, final Runnable runnable) {
        onActionEvent(button, e -> runnable.run());
    }

    public enum Button {
        COPY,
        DELETE,
        LOAD_MORE,
        OPEN
    }
}
