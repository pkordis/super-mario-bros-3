package house.x1337.app.smb3.ui.editor.level.enemy.palette;

import house.x1337.app.smb3.enumeration.GameContext;
import house.x1337.app.smb3.enumeration.enemy.EnemyType;
import house.x1337.app.smb3.model.game.enemy.EnemyStamp;
import house.x1337.app.smb3.service.EnemyStampService;
import house.x1337.app.smb3.ui.editor.level.enemy.edit.EnemyContextMenu;
import house.x1337.app.smb3.ui.editor.level.palette.LayerGatedToggleButton;
import house.x1337.app.smb3.ui.editor.level.service.PaletteSelectionService;
import house.x1337.app.smb3.ui.editor.level.tile.palette.core.ComponentsBuilder;
import jakarta.annotation.PostConstruct;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.event.ChangeListener;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static java.awt.BorderLayout.CENTER;
import static java.awt.Font.ITALIC;
import static java.lang.Integer.MAX_VALUE;
import static javax.swing.BorderFactory.createEmptyBorder;
import static javax.swing.UIManager.getColor;

/**
 * A palette of enemy stamps, the ones whose type belongs to {@link #getContext()}: one section per enemy type, headed
 * by the type's label, holding all its stamps: its color variants from the lowest up, stamps without one in the
 * order they are added. Selecting one arms the active tab's grid to place it. While the layer the stamps belong on is
 * not the active one every entry is greyed, but still clickable, and a click switches to that layer before arming the
 * stamp (see {@link LayerGatedToggleButton}). An armed stamp is released as soon as that layer stops being the active
 * one.
 */
@Slf4j
public abstract class EnemyStampPalettePanel extends JPanel implements ComponentsBuilder {
    private final EnemyStampService enemyStampService;
    private final PaletteSelectionService paletteSelectionService;
    private final EnemyContextMenu enemyContextMenu;

    @Getter(AccessLevel.PACKAGE)
    private final JPanel enemiesPanel = buildTilesPanel();
    private final JScrollPane scrollPane = buildScrollPane(enemiesPanel);

    @Getter(AccessLevel.PACKAGE)
    private final JLabel hintLabel = new JLabel();
    private final Map<String, EnemyButton> buttonsByEnemyId = new LinkedHashMap<>();
    private final Map<EnemyType, JPanel> gridsByType = new LinkedHashMap<>();

    protected EnemyStampPalettePanel(
        final EnemyStampService enemyStampService,
        final PaletteSelectionService paletteSelectionService,
        final EnemyContextMenu enemyContextMenu
    ) {
        this.enemyStampService = enemyStampService;
        this.paletteSelectionService = paletteSelectionService;
        this.enemyContextMenu = enemyContextMenu;
    }

    public abstract GameContext getContext();
    protected abstract EnemyButton createButton(EnemyStamp enemy);
    protected abstract void addActiveTabListener(ChangeListener listener);

    /** Whether the active tab has the layer the stamps belong on, so a click has a layer to switch to. */
    protected abstract boolean hasOwningLayer();
    protected abstract boolean isOwningLayerActive();
    protected abstract String resolveHint(boolean layerExists, boolean placeable);

    @PostConstruct
    public void init() {
        setLayout(new BorderLayout());
        add(scrollPane, CENTER);
        setMinimumSize(new Dimension(200, 100));
        setPreferredSize(new Dimension(220, 400));

        hintLabel.setFont(hintLabel.getFont().deriveFont(ITALIC, 11f));
        hintLabel.setForeground(getColor("Label.disabledForeground"));
        hintLabel.setAlignmentX(LEFT_ALIGNMENT);
        hintLabel.setBorder(createEmptyBorder(4, 2, 8, 2));
        hintLabel.setMaximumSize(new Dimension(MAX_VALUE, 40));
        enemiesPanel.add(hintLabel);
        enemyStampService.findAllIn(getContext()).forEach(this::addEnemy);

        addActiveTabListener(event -> syncEnabledState());
        syncEnabledState();
    }

    /**
     * Adds a stamp to its type's section, opening the section for the type's first stamp, or shows the newer copy of
     * it if it is already listed, moved to its variant's place. A stamp of another context is ignored. Called when the
     * palette is first built, straight after a stamp is created, and after one is edited.
     */
    public void addEnemy(final EnemyStamp enemy) {
        if (!enemy.isWellFormed()) {
            // One unusable document must not stop the editor from opening.
            log.warn("Skipping enemy {} in the palette: it is not well formed ({}).", enemy.getId(), enemy);
            return;
        }
        if (!enemy.getEnemyType().belongsTo(getContext())) {
            return;
        }
        final EnemyButton existing = buttonsByEnemyId.get(enemy.getId());
        if (existing != null) {
            existing.show(enemy);
            place(gridsByType.get(enemy.getEnemyType()), existing);
            return;
        }

        final EnemyButton button = createButton(enemy);
        button.setComponentPopupMenu(enemyContextMenu.forEnemy(button::getEnemy));
        buttonsByEnemyId.put(enemy.getId(), button);

        place(gridsByType.computeIfAbsent(enemy.getEnemyType(), this::openSection), button);
        enemiesPanel.revalidate();
        enemiesPanel.repaint();
        syncEnabledState();
    }

    /** Puts {@code button} before the first entry of a higher variant, so the section runs from the lowest variant. */
    private void place(
        final JPanel grid,
        final EnemyButton button
    ) {
        grid.remove(button);
        final int variant = variantOf(button);
        int index = 0;
        while (index < grid.getComponentCount() && variantOf((EnemyButton) grid.getComponent(index)) <= variant) {
            index++;
        }
        grid.add(button, index);
        grid.revalidate();
        grid.repaint();
    }

    /** @return the entry's color variant number; -1 for a stamp with no variants, which keeps the order of adding */
    private int variantOf(final EnemyButton button) {
        final EnemyStamp enemy = button.getEnemy();
        return enemy.hasColorVariants() ? enemy.colorVariant().number() : -1;
    }

    private JPanel openSection(final EnemyType type) {
        final JPanel grid = buildGridPanel();
        enemiesPanel.add(buildGroupHeader(type.getLabel()));
        enemiesPanel.add(grid);
        return grid;
    }

    /**
     * Re-gates every entry against the active tab: placeable while the owning layer is active, greyed but clickable
     * while another layer is, and disabled when the tab has no owning layer to switch to.
     */
    public void syncEnabledState() {
        final boolean layerExists = hasOwningLayer();
        final boolean placeable = isOwningLayerActive();
        for (final EnemyButton button : buttonsByEnemyId.values()) {
            button.setEnabled(layerExists);
            button.markOutOfActiveLayer(layerExists && !placeable);
        }
        final LayerGatedToggleButton selectedButton = paletteSelectionService.getSelectedButton();
        if (!placeable && selectedButton instanceof EnemyButton eb && buttonsByEnemyId.containsValue(eb)) {
            paletteSelectionService.clearSelection();
        }
        hintLabel.setText(resolveHint(layerExists, placeable));
        hintLabel.setVisible(!placeable || buttonsByEnemyId.isEmpty());
        enemiesPanel.revalidate();
        enemiesPanel.repaint();
    }

    public List<EnemyButton> getButtons() {
        return List.copyOf(buttonsByEnemyId.values());
    }

    protected boolean isEmpty() {
        return buttonsByEnemyId.isEmpty();
    }
}
