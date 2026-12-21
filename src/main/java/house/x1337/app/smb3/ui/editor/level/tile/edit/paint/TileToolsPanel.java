package house.x1337.app.smb3.ui.editor.level.tile.edit.paint;

import lombok.Getter;

import javax.swing.BoxLayout;
import javax.swing.JPanel;
import javax.swing.JToggleButton;

import static javax.swing.BorderFactory.createEtchedBorder;
import static javax.swing.BorderFactory.createTitledBorder;

/** The pixel tools of the tile editor. For now only the color eraser. */
public final class TileToolsPanel extends JPanel {
    @Getter
    private final JToggleButton eraserButton = new JToggleButton("Colour Eraser");
    private Runnable onEraser = () -> { };

    public TileToolsPanel() {
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBorder(createTitledBorder(createEtchedBorder(), "Tools"));
        eraserButton.setToolTipText("Click a pixel to clear it and every touching pixel of its colour");
        eraserButton.addActionListener(event -> {
            // The eraser stays on until a color is picked: a second click does not turn it off
            eraserButton.setSelected(true);
            onEraser.run();
        });
        add(eraserButton);
    }

    public void onEraser(final Runnable listener) {
        onEraser = listener;
    }

    public void setEraserSelected(final boolean selected) {
        eraserButton.setSelected(selected);
    }

    public boolean isEraserSelected() {
        return eraserButton.isSelected();
    }

}
