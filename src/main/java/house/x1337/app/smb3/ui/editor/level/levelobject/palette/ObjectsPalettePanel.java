package house.x1337.app.smb3.ui.editor.level.levelobject.palette;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.game.level.scene.LevelScene.LevelSceneLayer;
import house.x1337.app.smb3.model.game.levelobject.ObjectStamp;
import house.x1337.app.smb3.service.ObjectStampService;
import house.x1337.app.smb3.ui.editor.level.palette.LayerGatedToggleButton;
import house.x1337.app.smb3.ui.editor.level.service.PaletteSelectionService;
import house.x1337.app.smb3.ui.editor.level.tab.LevelSceneEditorTab;
import house.x1337.app.smb3.ui.editor.level.tab.LevelSceneTabs;
import house.x1337.app.smb3.ui.editor.level.tile.palette.core.ComponentsBuilder;
import house.x1337.app.smb3.ui.editor.level.variant.ColorVariantSource.ObjectStampSource;
import house.x1337.app.smb3.ui.editor.level.variant.ColorVariantWindows;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;

import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.util.LinkedHashMap;
import java.util.Map;

import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.NON_PLAYABLE_CHARACTERS;
import static java.awt.BorderLayout.CENTER;
import static java.awt.Font.ITALIC;
import static java.lang.Integer.MAX_VALUE;
import static javax.swing.BorderFactory.createEmptyBorder;
import static javax.swing.UIManager.getColor;

/**
 * The level scene Objects palette: one section per object stamp, headed by its name. Its stamps belong on the NPC
 * layer, and are gated on it as the Enemies palette's are.
 */
@Slf4j
@Singleton
public class ObjectsPalettePanel extends JPanel implements ComponentsBuilder {
    static final String CREATE_VARIANT = "Create Variant...";
    static final String EDIT = "Edit";

    private final ObjectStampService objectStampService;
    private final PaletteSelectionService paletteSelectionService;
    private final LevelSceneTabs levelSceneTabs;

    private final JPanel objectsPanel = buildTilesPanel();
    private final JScrollPane scrollPane = buildScrollPane(objectsPanel);
    private final JLabel hintLabel = new JLabel();
    private final Map<String, ObjectButton> buttonsByStampId = new LinkedHashMap<>();

    public ObjectsPalettePanel(
        final ObjectStampService objectStampService,
        final PaletteSelectionService paletteSelectionService,
        final LevelSceneTabs levelSceneTabs
    ) {
        this.objectStampService = objectStampService;
        this.paletteSelectionService = paletteSelectionService;
        this.levelSceneTabs = levelSceneTabs;
    }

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
        objectsPanel.add(hintLabel);

        objectStampService.findAll().forEach(this::addStamp);

        levelSceneTabs.addActiveTabListener(event -> syncEnabledState());
        syncEnabledState();
    }

    /** Adds a stamp's section, or shows the newer copy of it if it is already listed. */
    public void addStamp(final ObjectStamp stamp) {
        if (!stamp.isWellFormed()) {
            log.warn("Skipping object stamp {} in the palette: it is not well formed ({}).", stamp.getId(), stamp);
            return;
        }
        final ObjectButton existing = buttonsByStampId.get(stamp.getId());
        if (existing != null) {
            existing.show(stamp);
            return;
        }
        final ObjectButton button = ObjectButton.fromStamp(stamp);
        button.setComponentPopupMenu(menuOf(button));
        buttonsByStampId.put(stamp.getId(), button);

        final JPanel grid = buildGridPanel();
        grid.add(button);
        objectsPanel.add(buildGroupHeader(stamp.getName()));
        objectsPanel.add(grid);
        syncEnabledState();
    }

    /** An entry's right-click menu: Edit and Create Variant... of the stamp the entry shows when the menu is used. */
    JPopupMenu menuOf(final ObjectButton button) {
        final JMenuItem edit = new JMenuItem(EDIT);
        edit.addActionListener(event -> getBean(ColorVariantWindows.class)
            .openEdit(new ObjectStampSource(button.getStamp())));
        final JMenuItem createVariant = new JMenuItem(CREATE_VARIANT);
        createVariant.addActionListener(event -> getBean(ColorVariantWindows.class)
            .openCreation(new ObjectStampSource(button.getStamp())));
        final JPopupMenu menu = new JPopupMenu();
        menu.add(edit);
        menu.add(createVariant);
        return menu;
    }

    /** Re-gates every entry against the active tab's layers, as the Enemies palette does. */
    public void syncEnabledState() {
        final LevelSceneEditorTab tab = levelSceneTabs.getActiveTab();
        final boolean layerExists = tab != null
            && tab.getLayers() != null
            && tab.getLayers().stream().anyMatch(layer -> layer.getType() == NON_PLAYABLE_CHARACTERS);
        final LevelSceneLayer activeLayer = tab == null ? null : tab.getActiveLayer();
        final boolean placeable = activeLayer != null && activeLayer.getType() == NON_PLAYABLE_CHARACTERS;
        for (final ObjectButton button : buttonsByStampId.values()) {
            button.setEnabled(layerExists);
            button.markOutOfActiveLayer(layerExists && !placeable);
        }
        final LayerGatedToggleButton selectedButton = paletteSelectionService.getSelectedButton();
        if (!placeable && selectedButton instanceof ObjectButton ob && buttonsByStampId.containsValue(ob)) {
            paletteSelectionService.clearSelection();
        }
        hintLabel.setText(resolveHint(tab != null, layerExists, placeable));
        hintLabel.setVisible(!placeable || buttonsByStampId.isEmpty());
        objectsPanel.revalidate();
        objectsPanel.repaint();
    }

    private String resolveHint(final boolean tabOpen, final boolean layerExists, final boolean placeable) {
        if (!tabOpen) {
            return "<html>Open a level scene to place objects.</html>";
        }
        if (!layerExists) {
            return "<html>This scene has no<br><b>" + NON_PLAYABLE_CHARACTERS.getLabel()
                + "</b> layer,<br>so objects cannot be placed in it.</html>";
        }
        if (!placeable) {
            return "<html>Objects are placed on the<br><b>" + NON_PLAYABLE_CHARACTERS.getLabel()
                + "</b> layer.<br>Clicking one switches to it.</html>";
        }
        if (buttonsByStampId.isEmpty()) {
            return "<html>No objects yet. Build one from<br>"
                + "Create Custom Level Object, Multi-Tiled.</html>";
        }
        return " ";
    }
}
