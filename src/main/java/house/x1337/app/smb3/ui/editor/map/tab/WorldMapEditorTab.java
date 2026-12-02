package house.x1337.app.smb3.ui.editor.map.tab;

import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.enumeration.MusicTrack;
import house.x1337.app.smb3.enumeration.WorldMapLayerType;
import house.x1337.app.smb3.game.map.WorldMap;
import house.x1337.app.smb3.game.map.WorldMap.WorldMapLayer;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.WorldMapDimensions;
import house.x1337.app.smb3.model.game.enemy.EnemyPlacement;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.ui.editor.component.GridSize;
import house.x1337.app.smb3.ui.editor.component.ResizableGrid;
import house.x1337.app.smb3.ui.editor.level.service.PaletteSelectionService;
import house.x1337.app.smb3.ui.editor.tab.core.BaseEditorTab;
import jakarta.annotation.PostConstruct;
import lombok.Getter;
import lombok.Setter;

import javax.swing.JLabel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import static house.x1337.app.smb3.GameConstants.NULL_TILE;
import static house.x1337.app.smb3.GameConstants.TILE_SIZE;
import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.BACKGROUND;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static java.awt.BorderLayout.CENTER;
import static java.awt.BorderLayout.SOUTH;
import static java.awt.Font.MONOSPACED;
import static java.awt.Font.PLAIN;
import static java.util.Comparator.comparingInt;
import static javax.swing.BorderFactory.createEmptyBorder;

/**
 * A world map being edited: its four layers, the active one, and what is known of the stored map. A blank map of
 * {@value #DEFAULT_COLUMNS} by {@value #DEFAULT_ROWS} tiles until {@link #newMap} or {@link #load} says otherwise.
 */
@Getter
@Prototype
public class WorldMapEditorTab extends BaseEditorTab implements ResizableGrid {
    static final int DEFAULT_COLUMNS = 64;
    static final int DEFAULT_ROWS = 9;
    private static final Comparator<Coordinates> TOP_TO_BOTTOM_LEFT_TO_RIGHT = comparingInt(Coordinates::y)
        .thenComparingInt(Coordinates::x);

    private final PaletteSelectionService paletteSelectionService;
    private final WorldMapEditorGrid grid = new WorldMapEditorGrid(this);
    private final JLabel statusLabel = new JLabel(" ");
    private final Runnable previewRefresher = grid::refreshPreview;

    private WorldMapDimensions dimensions;
    private Map<WorldMapLayerType, WorldMapLayer> layers;
    private WorldMapLayerType activeLayerType = BACKGROUND;
    @Setter
    private String mapId;
    @Setter
    private String mapTitle;
    @Setter
    private String mapDescription;
    @Setter
    private MusicTrack backgroundMusic;

    public WorldMapEditorTab(final PaletteSelectionService paletteSelectionService) {
        this.paletteSelectionService = paletteSelectionService;
        dimensions = new WorldMapDimensions(DEFAULT_COLUMNS, DEFAULT_ROWS);
        layers = emptyLayers();
    }

    @PostConstruct
    void init() {
        setLayout(new BorderLayout());
        final JScrollPane scrollPane = new JScrollPane(grid);
        scrollPane.getHorizontalScrollBar().setUnitIncrement(TILE_SIZE);
        scrollPane.getVerticalScrollBar().setUnitIncrement(TILE_SIZE);
        statusLabel.setBorder(createEmptyBorder(4, 8, 4, 8));
        statusLabel.setFont(new Font(MONOSPACED, PLAIN, 12));
        add(scrollPane, CENTER);
        add(statusLabel, SOUTH);
        paletteSelectionService.addSelectionListener(previewRefresher);
        refreshSize();
    }

    /** A blank map of the given size, with every layer empty and nothing stored yet. Background is active. */
    public void newMap(final int columns, final int rows) {
        dimensions = new WorldMapDimensions(columns, rows);
        layers = emptyLayers();
        activeLayerType = BACKGROUND;
        mapId = null;
        mapTitle = null;
        mapDescription = null;
        backgroundMusic = null;
        refreshSize();
    }

    /** Shows {@code worldMap}, which holds a full grid for every layer, as a stored map. */
    public void load(final WorldMap worldMap) {
        dimensions = worldMap.getDimensions();
        layers = new EnumMap<>(worldMap.getLayers());
        activeLayerType = BACKGROUND;
        mapId = worldMap.getId();
        mapTitle = worldMap.getTitle();
        mapDescription = worldMap.getDescription();
        backgroundMusic = worldMap.getBackgroundMusic();
        refreshSize();
    }

    /** The map as it stands, to be stored. Its id is the tab's, or a new one when the map is not stored yet. */
    public WorldMap toWorldMap() {
        final WorldMap.WorldMapBuilder builder = WorldMap.builder()
            .title(mapTitle)
            .description(mapDescription)
            .dimensions(dimensions)
            .backgroundMusic(backgroundMusic)
            .layers(new EnumMap<>(layers));
        if (mapId != null) {
            builder.id(mapId);
        }
        return builder.build();
    }

    public List<WorldMapLayer> getLayersBottomToTop() {
        return layers.values().stream().sorted(comparingInt(layer -> layer.getType().getOrder())).toList();
    }

    public WorldMapLayer getLayer(final WorldMapLayerType type) {
        return layers.get(type);
    }

    public WorldMapLayer getActiveLayer() {
        return layers.get(activeLayerType);
    }

    public void setActiveLayerType(final WorldMapLayerType type) {
        activeLayerType = type;
        grid.refreshPreview();
        updateStatus(null);
    }

    public void setLayerVisible(final WorldMapLayerType type, final boolean visible) {
        layers.get(type).setVisible(visible);
        grid.repaint();
    }

    /** Whether the armed tile may go on the active layer, which also has to be showing. */
    public boolean canPaintSelectedTile() {
        final Tile tile = paletteSelectionService.getSelectedTile();
        return tile != null
            && tile.getType() != null
            && tile.getType().isPaintableOnWorldMapLayer(activeLayerType)
            && getActiveLayer().isVisible();
    }

    /** Puts the armed tile on {@code cell} of the active layer, when it may go there. */
    public void paintAt(final Coordinates cell) {
        if (isOutsideTheMap(cell) || !canPaintSelectedTile()) {
            return;
        }
        getActiveLayer().getTiles()[cell.y()][cell.x()] = paletteSelectionService.getSelectedTile();
        grid.repaintCell(cell);
    }

    /** Empties {@code cell} of the active layer, when that layer is showing. */
    public void eraseAt(final Coordinates cell) {
        if (isOutsideTheMap(cell) || !getActiveLayer().isVisible()) {
            return;
        }
        getActiveLayer().getTiles()[cell.y()][cell.x()] = NULL_TILE;
        grid.repaintCell(cell);
    }

    /** Empties every layer, placements included. The map keeps its id, title, description, music and size. */
    public void clearMap() {
        for (final WorldMapLayer layer : layers.values()) {
            for (final Tile[] row : layer.getTiles()) {
                Arrays.fill(row, NULL_TILE);
            }
            layer.getEnemyPlacements().clear();
        }
        grid.repaint();
        updateStatus(null);
    }

    @Override
    public GridSize getGridSize() {
        return new GridSize(dimensions.columns(), dimensions.rows());
    }

    @Override
    public Map<String, List<Coordinates>> findContentCutBy(final int newColumns, final int newRows) {
        final Map<String, List<Coordinates>> cut = new LinkedHashMap<>();
        for (final WorldMapLayer layer : getLayersBottomToTop()) {
            final Set<Coordinates> cells = new TreeSet<>(TOP_TO_BOTTOM_LEFT_TO_RIGHT);
            final Tile[][] tiles = layer.getTiles();
            for (int row = 0; row < dimensions.rows(); row++) {
                for (int column = 0; column < dimensions.columns(); column++) {
                    final Tile tile = tiles[row][column];
                    if (tile != null && tile != NULL_TILE && isCutBy(of(column, row), newColumns, newRows)) {
                        cells.add(of(column, row));
                    }
                }
            }
            for (final EnemyPlacement placement : layer.getEnemyPlacements()) {
                if (isCutBy(placement.rendererCell(), newColumns, newRows)) {
                    cells.add(placement.rendererCell());
                }
            }
            if (!cells.isEmpty()) {
                cut.put(layer.getType().getLabel(), List.copyOf(cells));
            }
        }
        return cut;
    }

    /**
     * Resizes the map keeping its bottom-left corner in place, so everything on it moves down by the rows added at
     * the top, or up by the rows removed. Whatever ends up outside is dropped; {@link #findContentCutBy} says what.
     */
    @Override
    public void resizeGrid(final int newColumns, final int newRows) {
        final int rowShift = newRows - dimensions.rows();
        final WorldMapDimensions resized = new WorldMapDimensions(newColumns, newRows);
        for (final WorldMapLayer layer : layers.values()) {
            layer.setTiles(shiftedTiles(layer.getTiles(), newColumns, newRows, rowShift));
            layer.setEnemyPlacements(new ArrayList<>(layer.getEnemyPlacements()
                .stream()
                .map(placement -> placement.movedBy(0, rowShift * TILE_SPRITE_SIZE))
                .filter(placement -> isInside(placement.rendererCell(), resized))
                .toList()));
        }
        dimensions = resized;
        refreshSize();
    }

    public boolean isOutsideTheMap(final Coordinates cell) {
        return cell == null || !isInside(cell, dimensions);
    }

    private boolean isInside(final Coordinates cell, final WorldMapDimensions size) {
        return cell.x() >= 0 && cell.y() >= 0 && cell.x() < size.columns() && cell.y() < size.rows();
    }

    /**
     * @param cell the cell under the pointer, or {@code null} when there is none to report
     */
    public void updateStatus(final Coordinates cell) {
        final String position = isOutsideTheMap(cell) ? "" : "  |  col=" + cell.x() + "  row=" + cell.y();
        final Tile tile = paletteSelectionService.getSelectedTile();
        final String armed = tile == null || tile.getType() == null
            ? "No tile selected"
            : "Tile: " + tile.getType().getLabel();
        statusLabel.setText(
            armed + "  |  Layer: " + activeLayerType.getLabel()
                + "  |  " + dimensions.rows() + " rows × " + dimensions.columns() + " columns" + position
        );
    }

    @Override
    public String resolveTitle() {
        return mapTitle != null && !mapTitle.isBlank() ? mapTitle : "Untitled Map";
    }

    @Override
    public void onClose() {
        paletteSelectionService.removeSelectionListener(previewRefresher);
        getBean(WorldMapTabs.class).forget(this);
    }

    private Map<WorldMapLayerType, WorldMapLayer> emptyLayers() {
        final Map<WorldMapLayerType, WorldMapLayer> empty = new EnumMap<>(WorldMapLayerType.class);
        for (final WorldMapLayerType type : WorldMapLayerType.values()) {
            empty.put(type, WorldMapLayer.builder()
                .type(type)
                .visible(true)
                .tiles(emptyTiles(dimensions.rows(), dimensions.columns()))
                .enemyPlacements(new ArrayList<>())
                .build());
        }
        return empty;
    }

    private void refreshSize() {
        grid.setPreferredSize(new Dimension(dimensions.columns() * TILE_SIZE, dimensions.rows() * TILE_SIZE));
        grid.revalidate();
        grid.repaint();
        updateStatus(null);
    }
}
