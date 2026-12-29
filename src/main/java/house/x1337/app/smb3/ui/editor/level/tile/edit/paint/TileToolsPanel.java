package house.x1337.app.smb3.ui.editor.level.tile.edit.paint;

import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JPanel;
import javax.swing.JToggleButton;
import java.awt.Component;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Consumer;

import static java.util.Comparator.comparingInt;
import static javax.swing.BorderFactory.createEtchedBorder;
import static javax.swing.BorderFactory.createTitledBorder;

/** The pixel tools of the tile editor, one button each, of which exactly one is pressed. */
public final class TileToolsPanel extends JPanel {
    private final Map<PixelTool, JToggleButton> buttons = new EnumMap<>(PixelTool.class);
    private Consumer<PixelTool> onTool = tool -> { };

    public TileToolsPanel() {
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBorder(createTitledBorder(createEtchedBorder(), "Tools"));
        final ButtonGroup group = new ButtonGroup();
        Arrays.stream(PixelTool.values()).sorted(comparingInt(PixelTool::getPosition)).forEach(tool -> {
            final JToggleButton button = new JToggleButton(tool.getLabel());
            button.setToolTipText(tool.getToolTip());
            button.setAlignmentX(Component.LEFT_ALIGNMENT);
            button.addActionListener(event -> onTool.accept(tool));
            group.add(button);
            buttons.put(tool, button);
            add(button);
        });
    }

    public void onTool(final Consumer<PixelTool> listener) {
        onTool = listener;
    }

    /** Presses the tool's button, without telling the listener. */
    public void select(final PixelTool tool) {
        buttons.get(tool).setSelected(true);
    }

    /** @return the tool pressed */
    public PixelTool selected() {
        return buttons.entrySet().stream()
            .filter(entry -> entry.getValue().isSelected())
            .map(Map.Entry::getKey)
            .findFirst()
            .orElseThrow();
    }

    public JToggleButton buttonOf(final PixelTool tool) {
        return buttons.get(tool);
    }
}
