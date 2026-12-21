package house.x1337.app.smb3.ui.editor.level.tile.palette;

import house.x1337.app.smb3.enumeration.GameContext;
import house.x1337.app.smb3.enumeration.TileType;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.model.ui.tile.TileGroup;
import house.x1337.app.smb3.service.TileService;
import house.x1337.app.smb3.ui.editor.level.palette.LayerGatedToggleButton;
import house.x1337.app.smb3.ui.editor.level.service.PaletteSelectionService;
import house.x1337.app.smb3.ui.editor.level.tile.edit.TileContextMenu;
import house.x1337.app.smb3.ui.editor.level.tile.palette.core.ComponentsBuilder;
import jakarta.annotation.PostConstruct;
import lombok.AccessLevel;
import lombok.Getter;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.event.ChangeListener;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeMap;

import static house.x1337.app.smb3.model.ui.tile.Tile.THUMB_SIZE;
import static java.awt.BorderLayout.CENTER;

/**
 * A Tiles palette: the typed tiles of one {@link GameContext}, grouped by tile type, each greyed while the active
 * layer of the active tab cannot take it. Clicking a greyed tile switches to its layer (see
 * {@link LayerGatedToggleButton}). The level scene one is {@link TilePalettePanel}; the world map one follows the
 * same rules on world map layers.
 */
public abstract class TileTypePalettePanel extends JPanel implements ComponentsBuilder {
    private static final int TILES_PER_ROW = 4;
    private static final int TILE_BUTTON_SIZE = THUMB_SIZE + 2;
    private static final int GAP = 2;
    private static final int PADDING = 4;
    private static final int MIN_WIDTH =
        TILES_PER_ROW * TILE_BUTTON_SIZE + (TILES_PER_ROW - 1) * GAP + PADDING * 2 + 20;

    private final TileService tileService;
    private final PaletteSelectionService paletteSelectionService;
    private final TileContextMenu tileContextMenu;
    private final JPanel tilesPanel = buildTilesPanel();
    private final JScrollPane scrollPane = buildScrollPane(tilesPanel);

    @Getter(AccessLevel.PROTECTED)
    private final TreeMap<TileType, TileGroup> groups = new TreeMap<>();
    private final Set<Integer> addedTileIds = new HashSet<>();
    private final List<TileButton> buttons = new ArrayList<>();

    protected TileTypePalettePanel(
        final TileService tileService,
        final PaletteSelectionService paletteSelectionService,
        final TileContextMenu tileContextMenu
    ) {
        this.tileService = tileService;
        this.paletteSelectionService = paletteSelectionService;
        this.tileContextMenu = tileContextMenu;
    }

    protected abstract TileButton createButton(Tile tile);
    protected abstract boolean isOutOfActiveLayer(TileType type);
    protected abstract void addActiveTabListener(ChangeListener listener);
    public abstract GameContext getContext();

    @PostConstruct
    public void init() {
        setLayout(new BorderLayout());
        add(scrollPane, CENTER);
        setMinimumSize(new Dimension(MIN_WIDTH, 100));
        setPreferredSize(new Dimension(MIN_WIDTH, 400));

        // Wrap the tile grids again when the viewport is resized
        scrollPane.getViewport().addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(final ComponentEvent e) {
                tilesPanel.revalidate();
            }
        });

        tileService.getClassifiedTiles(getContext()).forEach(this::addTile);

        // The active layer moves with the tab
        addActiveTabListener(event -> syncEnabledState());
        syncEnabledState();
    }

    /**
     * Adds a typed tile of this palette's context; any other tile, or one merged into or replaced by another tile or by
     * a stamp, is ignored.
     */
    public void addTile(final Tile tile) {
        if (tile.getType() == null || tile.getContext() != getContext() || tile.isReplacedByAStamp()
            || tileService.findMergeTarget(tile).isPresent() || tileService.findReplacement(tile).isPresent()) {
            return;
        }
        if (addedTileIds.contains(tile.getId())) {
            return;
        }
        addedTileIds.add(tile.getId());

        final TileGroup group = getOrCreateGroup(tile.getType());
        final TileButton button = createButton(tile);
        button.setComponentPopupMenu(tileContextMenu.forTile(tile));
        buttons.add(button);
        group.gridPanel().add(button);
        group.gridPanel().revalidate();
        group.gridPanel().repaint();
        syncEnabledState();
    }

    /**
     * Shows the tile as it is now: a tile already in the palette is taken out of its old type group, dropping the
     * group if it empties, and put back with a fresh thumbnail under its current type, when it is of this palette's
     * context.
     */
    public void showTile(final Tile tile) {
        buttons.removeIf(button -> {
            if (button.getTile().getId() != tile.getId()) {
                return false;
            }
            if (paletteSelectionService.getSelectedButton() == button) {
                paletteSelectionService.clearSelection();
            }
            groups.values().forEach(group -> group.gridPanel().remove(button));
            return true;
        });
        addedTileIds.remove(tile.getId());
        groups.values().removeIf(group -> group.gridPanel().getComponentCount() == 0);
        rebuildGroupLayout();
        addTile(tile);
    }

    /**
     * Greys every tile the active layer cannot take, and releases the armed tile if it has just become unpaintable,
     * so a selection made on one layer does not keep painting after switching.
     */
    public void syncEnabledState() {
        for (final TileButton button : buttons) {
            button.markOutOfActiveLayer(isOutOfActiveLayer(button));
        }
        if (paletteSelectionService.getSelectedButton() instanceof TileButton selected
            && buttons.contains(selected)
            && isOutOfActiveLayer(selected)) {
            paletteSelectionService.clearSelection();
        }
        tilesPanel.revalidate();
        tilesPanel.repaint();
    }

    public List<TileButton> getButtons() {
        return List.copyOf(buttons);
    }

    private boolean isOutOfActiveLayer(final TileButton button) {
        final TileType type = button.getTile().getType();
        return type != null && isOutOfActiveLayer(type);
    }

    private TileGroup getOrCreateGroup(final TileType type) {
        final TileGroup group = groups.get(type);
        if (group == null) {
            final JLabel header = buildGroupHeader(type);
            final JPanel gridPanel = buildGridPanel();
            final TileGroup newGroup = new TileGroup(header, gridPanel);
            groups.put(type, newGroup);
            rebuildGroupLayout();
            return newGroup;
        }
        return group;
    }

    private void rebuildGroupLayout() {
        tilesPanel.removeAll();
        for (final TileGroup group : groups.values()) {
            tilesPanel.add(group.header());
            tilesPanel.add(group.gridPanel());
        }
        tilesPanel.revalidate();
        tilesPanel.repaint();
    }
}
