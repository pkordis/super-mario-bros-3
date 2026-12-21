package house.x1337.app.smb3.ui.editor.level.menu.scene;

import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.enumeration.SoundEffect;
import house.x1337.app.smb3.game.level.area.MovingAreaRules;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.MovingArea;
import house.x1337.app.smb3.ui.editor.level.tab.LevelSceneEditorTab;
import jakarta.annotation.PostConstruct;
import lombok.AccessLevel;
import lombok.Getter;

import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JToggleButton;
import javax.swing.SpinnerNumberModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import static house.x1337.app.smb3.enumeration.SoundEffect.CANNONBALL;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static java.awt.BorderLayout.CENTER;
import static java.awt.BorderLayout.NORTH;
import static java.awt.BorderLayout.SOUTH;
import static javax.swing.BorderFactory.createEmptyBorder;
import static javax.swing.BorderFactory.createEtchedBorder;
import static javax.swing.BorderFactory.createTitledBorder;
import static javax.swing.JOptionPane.WARNING_MESSAGE;
import static javax.swing.JOptionPane.showMessageDialog;

/**
 * Level &gt; Scene &gt; Configure Moving Area...: the scene's one moving area. The window stays open beside the grid:
 * with a corner's button selected, a click on a grid cell sets that corner, and the next corner without a cell is
 * selected. Set checks that the corners make a rectangle and stores the area on the tab; Remove takes it away. The
 * movement, the limit sound and the shake open on the values of the area already set, or on the defaults.
 */
@Prototype
@Getter(AccessLevel.PACKAGE)
public final class MovingAreaWindow extends JDialog implements MovingAreaRules {
    static final String TITLE = "Configure Moving Area";

    private final LevelSceneEditorTab tab;
    private final Map<Corner, Coordinates> corners = new EnumMap<>(Corner.class);
    private final Map<Corner, JToggleButton> cornerButtons = new EnumMap<>(Corner.class);
    private final JSpinner travelSpinner = spinner(MovingArea.DEFAULT_TRAVEL_PIXELS, 1, 4096);
    private final JSpinner topSpeedSpinner = spinner(MovingArea.DEFAULT_TOP_SPEED, 1, 255);
    private final JSpinner accelerationSpinner = spinner(MovingArea.DEFAULT_ACCELERATION, 1, 255);
    private final JSpinner accelerationFramesSpinner = spinner(MovingArea.DEFAULT_ACCELERATION_FRAMES, 1, 255);
    private final JSpinner pauseSpinner = spinner(MovingArea.DEFAULT_PAUSE_FRAMES, 0, 4096);
    private final JCheckBox soundBox = new JCheckBox("Play sound when limit reached");
    private final JComboBox<SoundEffect> soundCombo = new JComboBox<>(sortedSoundEffects());
    private final JCheckBox highestBox = new JCheckBox("At the highest point");
    private final JCheckBox lowestBox = new JCheckBox("At the lowest point");
    private final JCheckBox shakeBox = new JCheckBox("Shake at the highest and lowest points");
    private final JButton setButton = new JButton("Set");
    private final JButton removeButton = new JButton("Remove");

    enum Corner {
        LOWER_LEFT("Lower Left", 2),
        LOWER_RIGHT("Lower Right", 3),
        UPPER_LEFT("Upper Left", 0),
        UPPER_RIGHT("Upper Right", 1);

        private final String label;
        private final int pickingOrder;

        Corner(final String label, final int pickingOrder) {
            this.label = label;
            this.pickingOrder = pickingOrder;
        }
    }

    public MovingAreaWindow(final Frame owner, final LevelSceneEditorTab tab) {
        super(owner, TITLE, false);
        this.tab = tab;
    }

    @PostConstruct
    void init() {
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        load(tab.getMovingArea());

        final JPanel root = new JPanel(new BorderLayout(8, 8));
        root.setBorder(createEmptyBorder(10, 10, 10, 10));
        root.add(buildCornersPanel(), NORTH);
        final JPanel settings = new JPanel();
        settings.setLayout(new BoxLayout(settings, BoxLayout.Y_AXIS));
        settings.add(buildMovementPanel());
        settings.add(buildSoundPanel());
        settings.add(buildShakePanel());
        root.add(settings, CENTER);
        root.add(buildFooter(), SOUTH);
        setContentPane(root);

        tab.setCellPicker(this::pick);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(final WindowEvent event) {
                tab.setCellPicker(null);
                tab.setPickedCorners(List.of());
                tab.getLevelSceneEditorGrid().repaint();
            }
        });
        refresh();
        pack();
        setLocationRelativeTo(getOwner());
    }

    /** Sets the selected corner to the cell, then selects the next corner that has none. */
    void pick(final Coordinates cell) {
        selectedCorner().ifPresent(corner -> {
            corners.put(corner, cell);
            Arrays.stream(Corner.values())
                .filter(next -> !corners.containsKey(next))
                .min(Comparator.comparingInt(next -> next.pickingOrder))
                .ifPresent(next -> cornerButtons.get(next).setSelected(true));
            refresh();
        });
    }

    /** Checks the corners and stores the area on the tab when they make a rectangle, else says what is wrong. */
    void set() {
        final Optional<String> broken = validate(
            corners.get(Corner.UPPER_LEFT),
            corners.get(Corner.UPPER_RIGHT),
            corners.get(Corner.LOWER_LEFT),
            corners.get(Corner.LOWER_RIGHT),
            tab.getLevelSceneDimensions()
        );
        if (broken.isEmpty() && soundBox.isSelected() && !highestBox.isSelected() && !lowestBox.isSelected()) {
            showMessageDialog(this, "Choose when the sound plays: at the highest point, the lowest point or both.",
                TITLE, WARNING_MESSAGE);
            return;
        }
        if (broken.isPresent()) {
            showMessageDialog(this, broken.get(), TITLE, WARNING_MESSAGE);
            return;
        }
        tab.setMovingArea(toMovingArea());
        dispose();
    }

    void remove() {
        tab.setMovingArea(null);
        dispose();
    }

    MovingArea toMovingArea() {
        final boolean sound = soundBox.isSelected();
        return MovingArea.builder()
            .upperLeft(corners.get(Corner.UPPER_LEFT))
            .lowerRight(corners.get(Corner.LOWER_RIGHT))
            .travelPixels((Integer) travelSpinner.getValue())
            .topSpeed((Integer) topSpeedSpinner.getValue())
            .acceleration((Integer) accelerationSpinner.getValue())
            .accelerationFrames((Integer) accelerationFramesSpinner.getValue())
            .pauseFrames((Integer) pauseSpinner.getValue())
            .playLimitSound(sound)
            .limitSound((SoundEffect) soundCombo.getSelectedItem())
            .soundAtHighest(highestBox.isSelected())
            .soundAtLowest(lowestBox.isSelected())
            .shake(shakeBox.isSelected())
            .build();
    }

    private void load(final MovingArea area) {
        final MovingArea shown = area == null ? MovingArea.builder().build() : area;
        if (area != null) {
            final Coordinates upperLeft = area.getUpperLeft();
            final Coordinates lowerRight = area.getLowerRight();
            corners.put(Corner.UPPER_LEFT, upperLeft);
            corners.put(Corner.UPPER_RIGHT, of(lowerRight.x(), upperLeft.y()));
            corners.put(Corner.LOWER_LEFT, of(upperLeft.x(), lowerRight.y()));
            corners.put(Corner.LOWER_RIGHT, lowerRight);
        }
        travelSpinner.setValue(shown.getTravelPixels());
        topSpeedSpinner.setValue(shown.getTopSpeed());
        accelerationSpinner.setValue(shown.getAcceleration());
        accelerationFramesSpinner.setValue(shown.getAccelerationFrames());
        pauseSpinner.setValue(shown.getPauseFrames());
        soundBox.setSelected(shown.isPlayLimitSound());
        soundCombo.setSelectedItem(shown.getLimitSound() == null ? CANNONBALL : shown.getLimitSound());
        highestBox.setSelected(shown.isSoundAtHighest());
        lowestBox.setSelected(shown.isSoundAtLowest());
        shakeBox.setSelected(shown.isShake());
    }

    private JPanel buildCornersPanel() {
        final JPanel panel = new JPanel(new BorderLayout(4, 4));
        panel.setBorder(createTitledBorder(createEtchedBorder(), "Corners"));
        panel.add(new JLabel("Select a corner, then click its tile on the grid."), NORTH);
        final JPanel buttons = new JPanel(new GridLayout(2, 2, 4, 4));
        final ButtonGroup group = new ButtonGroup();
        for (final Corner corner : List.of(Corner.UPPER_LEFT, Corner.UPPER_RIGHT, Corner.LOWER_LEFT,
            Corner.LOWER_RIGHT)) {
            final JToggleButton button = new JToggleButton();
            group.add(button);
            cornerButtons.put(corner, button);
            buttons.add(button);
        }
        cornerButtons.get(Corner.UPPER_LEFT).setSelected(true);
        panel.add(buttons, CENTER);
        return panel;
    }

    private JPanel buildMovementPanel() {
        final JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(createTitledBorder(createEtchedBorder(), "Movement"));
        addRow(panel, 0, "Travel down (px):", travelSpinner);
        addRow(panel, 1, "Top speed (1/16 px per frame):", topSpeedSpinner);
        addRow(panel, 2, "Speed-up (1/16 px per frame):", accelerationSpinner);
        addRow(panel, 3, "Speed up every (frames):", accelerationFramesSpinner);
        addRow(panel, 4, "Pause at each end (frames):", pauseSpinner);
        return panel;
    }

    private JPanel buildSoundPanel() {
        final JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(createTitledBorder(createEtchedBorder(), "Sound"));
        soundCombo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(
                final JList<?> list,
                final Object value,
                final int index,
                final boolean isSelected,
                final boolean cellHasFocus
            ) {
                final Object label = value instanceof final SoundEffect effect && effect.getLabel() != null
                    ? effect.getLabel()
                    : value;
                return super.getListCellRendererComponent(list, label, index, isSelected, cellHasFocus);
            }
        });
        soundBox.addActionListener(event -> refresh());
        final GridBagConstraints cell = new GridBagConstraints();
        cell.anchor = GridBagConstraints.WEST;
        cell.insets = new Insets(2, 4, 2, 4);
        cell.gridx = 0;
        cell.gridy = 0;
        cell.gridwidth = 2;
        panel.add(soundBox, cell);
        cell.gridy = 1;
        panel.add(soundCombo, cell);
        cell.gridy = 2;
        cell.gridwidth = 1;
        panel.add(highestBox, cell);
        cell.gridx = 1;
        panel.add(lowestBox, cell);
        return panel;
    }

    private JPanel buildShakePanel() {
        final JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        panel.setBorder(createTitledBorder(createEtchedBorder(), "Shake"));
        panel.add(shakeBox);
        return panel;
    }

    private JPanel buildFooter() {
        setButton.addActionListener(event -> set());
        removeButton.addActionListener(event -> remove());
        final JButton cancelButton = new JButton("Cancel");
        cancelButton.addActionListener(event -> dispose());
        final JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        footer.add(setButton);
        footer.add(removeButton);
        footer.add(cancelButton);
        return footer;
    }

    private void refresh() {
        for (final Map.Entry<Corner, JToggleButton> entry : cornerButtons.entrySet()) {
            final Coordinates cell = corners.get(entry.getKey());
            entry.getValue().setText("<html><center>" + entry.getKey().label + "<br>"
                + (cell == null ? "-" : "(" + cell.x() + ", " + cell.y() + ")") + "</center></html>");
        }
        setButton.setEnabled(corners.size() == Corner.values().length);
        removeButton.setEnabled(tab.getMovingArea() != null);
        soundCombo.setEnabled(soundBox.isSelected());
        highestBox.setEnabled(soundBox.isSelected());
        lowestBox.setEnabled(soundBox.isSelected());
        tab.setPickedCorners(corners.values().stream().filter(Objects::nonNull).distinct().toList());
        tab.getLevelSceneEditorGrid().repaint();
    }

    private Optional<Corner> selectedCorner() {
        return cornerButtons.entrySet().stream()
            .filter(entry -> entry.getValue().isSelected())
            .map(Map.Entry::getKey)
            .findFirst();
    }

    private void addRow(final JPanel panel, final int row, final String label, final Component field) {
        final GridBagConstraints cell = new GridBagConstraints();
        cell.gridy = row;
        cell.insets = new Insets(2, 4, 2, 4);
        cell.anchor = GridBagConstraints.WEST;
        cell.gridx = 0;
        panel.add(new JLabel(label), cell);
        cell.gridx = 1;
        panel.add(field, cell);
    }

    private JSpinner spinner(final int value, final int minimum, final int maximum) {
        return new JSpinner(new SpinnerNumberModel(value, minimum, maximum, 1));
    }

    private SoundEffect[] sortedSoundEffects() {
        return Arrays.stream(SoundEffect.values())
            .sorted(Comparator.comparing(effect -> effect.getLabel() == null ? effect.name() : effect.getLabel()))
            .toArray(SoundEffect[]::new);
    }
}
