package house.x1337.app.smb3.ui.editor.level.enemy.palette;

import house.x1337.app.smb3.enumeration.GameContext;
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
 * A palette of enemy stamps, the ones whose type belongs to {@link #getContext()}: one section per stamp, headed by its
 * name. Selecting one arms the active tab's grid to place it. While the layer the stamps belong on is not the active
 * one every entry is greyed, but still clickable, and a click switches to that layer before arming the stamp (see
 * {@link LayerGatedToggleButton}). An armed stamp is released as soon as that layer stops being the active one.
 */
@Slf4j
public abstract class EnemyStampPalettePanel extends JPanel implements ComponentsBuilder {
    private final EnemyStampService enemyStampService;
    private final PaletteSelectionService paletteSelectionService;
    private final EnemyContextMenu enemyContextMenu;

    private final JPanel enemiesPanel = buildTilesPanel();
    private final JScrollPane scrollPane = buildScrollPane(enemiesPanel);

    @Getter(AccessLevel.PACKAGE)
    private final JLabel hintLabel = new JLabel();
    private final Map<String, EnemyButton> buttonsByEnemyId = new LinkedHashMap<>();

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
     * Adds a stamp's section, or shows the newer copy of it if it is already listed. A stamp of another context is
     * ignored. Called when the palette is first built, straight after a stamp is created, and after one is edited.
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
            return;
        }

        final EnemyButton button = createButton(enemy);
        button.setComponentPopupMenu(enemyContextMenu.forEnemy(button::getEnemy));
        buttonsByEnemyId.put(enemy.getId(), button);

        final JPanel grid = buildGridPanel();
        grid.add(button);
        enemiesPanel.add(buildGroupHeader(enemy.getName()));
        enemiesPanel.add(grid);
        enemiesPanel.revalidate();
        enemiesPanel.repaint();
        syncEnabledState();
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
