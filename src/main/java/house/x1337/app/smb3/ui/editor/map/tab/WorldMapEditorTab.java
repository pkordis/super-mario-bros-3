package house.x1337.app.smb3.ui.editor.map.tab;

import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.enumeration.MusicTrack;
import house.x1337.app.smb3.enumeration.WorldMapLayerType;
import house.x1337.app.smb3.game.map.Level;
import house.x1337.app.smb3.game.map.WorldMap;
import house.x1337.app.smb3.game.map.WorldMap.WorldMapLayer;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.WorldMapDimensions;
import house.x1337.app.smb3.model.game.enemy.EnemyPlacement;
import house.x1337.app.smb3.model.game.enemy.EnemyStamp;
import house.x1337.app.smb3.model.service.TileImportResult;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.ui.editor.level.service.PaletteSelectionService;
import house.x1337.app.smb3.ui.editor.tab.core.BaseEditorTab;
import house.x1337.app.smb3.util.factory.WorldMapImportRouter;
import jakarta.annotation.PostConstruct;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.RequiredArgsConstructor;

import javax.swing.JLabel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static house.x1337.app.smb3.GameConstants.NULL_TILE;
import static house.x1337.app.smb3.GameConstants.TILE_SIZE;
import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.BACKGROUND;
import static java.awt.BorderLayout.CENTER;
import static java.awt.BorderLayout.SOUTH;
import static java.awt.Font.MONOSPACED;
import static java.awt.Font.PLAIN;
import static javax.swing.BorderFactory.createEmptyBorder;

/**
 * A world map being edited: its four layers, the NPCs placed on Active Map Objects, its Levels, the active layer,
 * and what is known of the stored map. A blank map of {@value #DEFAULT_COLUMNS} by {@value #DEFAULT_ROWS} tiles until
 * {@link #newMap}, {@link #load} or {@link #loadImport} says otherwise. A map built from a PNG import keeps the
 * import's tile grid, so its layers can be routed again as its tiles get a type. Painting, NPCs, Levels and resizing
 * come from the {@code WorldMap*Capabilities} interfaces.
 */
@Data
@Prototype
@RequiredArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class WorldMapEditorTab extends BaseEditorTab
    implements
        WorldMapPaintingCapabilities,
        WorldMapResizeCapabilities {
    static final int DEFAULT_COLUMNS = 64;
    static final int DEFAULT_ROWS = 9;

    private final JLabel statusLabel = new JLabel(" ");
    private final PaletteSelectionService paletteSelectionService;
    private final Set<Coordinates> cellsKeptThisGesture = new HashSet<>();
    private final WorldMapEditorGrid grid = new WorldMapEditorGrid(this);
    private final Runnable previewRefresher = grid::refreshPreview;
    private final WorldMapImportRouter importRouter;

    private WorldMapDimensions dimensions = new WorldMapDimensions(DEFAULT_COLUMNS, DEFAULT_ROWS);
    private Map<WorldMapLayerType, WorldMapLayer> layers = emptyLayers();
    private WorldMapLayerType activeLayerType = BACKGROUND;
    private String mapId;
    private int mapNumber;
    private String mapTitle;
    private String mapDescription;
    private MusicTrack backgroundMusic;
    private Tile[][] importGrid;
    private EnemyPlacement selectedEnemyPlacement;
    private List<Level> levels = new ArrayList<>();
    private Map<String, String> levelSceneTitles = Map.of();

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

    public void newMap(final int columns, final int rows) {
        dimensions = new WorldMapDimensions(columns, rows);
        layers = emptyLayers();
        mapId = null;
        mapNumber = 0;
        mapTitle = null;
        mapDescription = null;
        backgroundMusic = null;
        startOver();
    }

    public void loadImport(final TileImportResult result) {
        newMap(result.columns(), result.rows());
        importGrid = result.grid();
        reRouteImportedLayers();
    }

    /** Shows {@code worldMap}, which holds a full grid for every layer, as a stored map. */
    public void load(final WorldMap worldMap) {
        dimensions = worldMap.getDimensions();
        layers = new EnumMap<>(worldMap.getLayers());
        mapId = worldMap.getId();
        mapNumber = worldMap.getNumber();
        mapTitle = worldMap.getTitle();
        mapDescription = worldMap.getDescription();
        backgroundMusic = worldMap.getBackgroundMusic();
        startOver();
    }

    public void setLevels(final List<Level> levels) {
        this.levels = new ArrayList<>(levels);
        grid.repaint();
    }

    /** The map as it stands, to be stored. Its id is the tab's, or a new one when the map is not stored yet. */
    public WorldMap toWorldMap() {
        final WorldMap.WorldMapBuilder builder = WorldMap.builder()
            .number(mapNumber)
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

    public void setActiveLayerType(final WorldMapLayerType type) {
        activeLayerType = type;
        grid.refreshPreview();
        updateStatus(null);
    }

    public void setLayerVisible(final WorldMapLayerType type, final boolean visible) {
        layers.get(type).setVisible(visible);
        grid.repaint();
    }

    /**
     * Opens the lock window for a lock NPC under the pointer, the variant window for a Hammer Bro variant, or else the
     * Level window if the place can hold one.
     */
    public void openLevelAt(final Coordinates cell, final Coordinates levelPixel) {
        final Optional<Coordinates> variant = findBrotherVariantAt(levelPixel);
        if (variant.isPresent()) {
            levelEditing().openVariantWindow(this, variant.get(), false);
            return;
        }
        final Optional<Coordinates> lock = findLockAt(levelPixel);
        if (lock.isPresent()) {
            levelEditing().openLockWindow(this, lock.get());
            return;
        }
        findLevelSpotAt(cell, levelPixel).ifPresent(spot -> levelEditing().openWindow(this, spot));
    }

    /**
     * Empties every layer, placements and Levels included, and forgets the import the map came from. The map keeps
     * its id, title, description, music and size.
     */
    public void clearMap() {
        for (final WorldMapLayer layer : layers.values()) {
            for (final Tile[] row : layer.getTiles()) {
                Arrays.fill(row, NULL_TILE);
            }
            layer.getEnemyPlacements().clear();
        }
        levels = new ArrayList<>();
        importGrid = null;
        selectedEnemyPlacement = null;
        grid.repaint();
        updateStatus(null);
    }

    /**
     * Rebuilds the layers from the import grid, so each tile typed since sits on the layer its type owns. The layers
     * keep their visibility and placements. Does nothing for a map that does not come from an import.
     */
    public void reRouteImportedLayers() {
        if (importGrid == null) {
            return;
        }
        final Map<WorldMapLayerType, WorldMapLayer> routed = importRouter.route(importGrid, dimensions);
        for (final WorldMapLayer layer : routed.values()) {
            final WorldMapLayer current = layers.get(layer.getType());
            layer.setVisible(current.isVisible());
            // The tab's own NPCs stay; the NPCs the import stands for join them where they are not yet
            final List<EnemyPlacement> enemies = current.getEnemyPlacements();
            layer.getEnemyPlacements().stream().filter(npc -> !enemies.contains(npc)).forEach(enemies::add);
            layer.setEnemyPlacements(enemies);
        }
        layers = routed;
        grid.repaint();
    }

    public void refreshTile(final Tile tile) {
        grid.invalidateTile(tile.getId());
    }

    /**
     * @param cell the cell under the pointer, or {@code null} when there is none to report
     */
    public void updateStatus(final Coordinates cell) {
        final String position = isOutsideTheMap(cell)
            ? ""
            : "  |  col=" + cell.x() + "  row=" + cell.y() + levelNote(cell);
        final EnemyStamp enemy = paletteSelectionService.getSelectedEnemy();
        if (enemy != null) {
            statusLabel.setText("NPC: " + enemy.getEnemyType().getLabel() + "  |  Layer: "
                + activeLayerType.getLabel() + enemyPlacementNote() + position + selectedEnemyNote());
            return;
        }
        final Tile tile = paletteSelectionService.getSelectedTile();
        final String armed = tile == null || tile.getType() == null
            ? "No tile selected"
            : "Tile: " + tile.getType().getLabel();
        statusLabel.setText(
            armed + "  |  Layer: " + activeLayerType.getLabel()
                + "  |  " + dimensions.rows() + " rows × " + dimensions.columns() + " columns" + position
                + selectedEnemyNote()
        );
    }

    @Override
    public String resolveTitle() {
        return mapTitle != null && !mapTitle.isBlank() ? mapTitle : "Untitled Map";
    }

    @Override
    public void onClose() {
        paletteSelectionService.removeSelectionListener(previewRefresher);
        grid.dispose();
        getBean(WorldMapTabs.class).forget(this);
    }

    @Override
    public void refreshSize() {
        grid.setPreferredSize(new Dimension(dimensions.columns() * TILE_SIZE, dimensions.rows() * TILE_SIZE));
        grid.revalidate();
        grid.repaint();
        updateStatus(null);
    }

    /** What a new or loaded map starts from: Background active, no import, no selection, no Levels. */
    private void startOver() {
        activeLayerType = BACKGROUND;
        importGrid = null;
        selectedEnemyPlacement = null;
        levels = new ArrayList<>();
        refreshSize();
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
}
