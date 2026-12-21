package house.x1337.app.smb3.ui.editor.level.tab;

import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.enumeration.LevelSceneLayerType;
import house.x1337.app.smb3.enumeration.LevelSceneType;
import house.x1337.app.smb3.enumeration.MusicTrack;
import house.x1337.app.smb3.enumeration.ScrollMode;
import house.x1337.app.smb3.enumeration.TileType;
import house.x1337.app.smb3.enumeration.VirtualObjectType;
import house.x1337.app.smb3.enumeration.WoodenPlatformBehaviour;
import house.x1337.app.smb3.game.level.scene.LevelScene.LevelSceneLayer;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.LevelSceneDimensions;
import house.x1337.app.smb3.model.game.MovingArea;
import house.x1337.app.smb3.model.game.MultiTileArea;
import house.x1337.app.smb3.model.game.PixelArea;
import house.x1337.app.smb3.model.game.camera.CameraTimeline;
import house.x1337.app.smb3.model.game.enemy.EnemyPlacement;
import house.x1337.app.smb3.model.game.enemy.EnemyStamp;
import house.x1337.app.smb3.model.game.levelobject.ObjectPlacement;
import house.x1337.app.smb3.model.game.levelobject.ObjectStamp;
import house.x1337.app.smb3.model.game.portal.Portal;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.service.EnemyStampService;
import house.x1337.app.smb3.service.ObjectStampService;
import house.x1337.app.smb3.ui.editor.level.service.PaletteSelectionService;
import house.x1337.app.smb3.ui.editor.level.tile.palette.TilePalettePanel;
import house.x1337.app.smb3.ui.editor.level.virtualobject.PlatformBehaviourPrompt;
import house.x1337.app.smb3.ui.editor.level.virtualobject.PortalDetails;
import house.x1337.app.smb3.ui.editor.level.virtualobject.PortalPrompt;
import house.x1337.app.smb3.ui.editor.tab.core.BaseEditorTab;
import house.x1337.app.smb3.util.factory.LevelSceneImportRouter;
import jakarta.annotation.PostConstruct;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.RequiredArgsConstructor;

import javax.swing.JLabel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.awt.Font;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;

import static house.x1337.app.smb3.GameConstants.NULL_TILE;
import static house.x1337.app.smb3.GameConstants.TILE_SIZE;
import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.GameConstants.VIEWPORT_TILES_X;
import static house.x1337.app.smb3.GameConstants.VIEWPORT_TILES_Y;
import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.AIR;
import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.INTERACTIVE_OBJECTS;
import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.NON_PLAYABLE_CHARACTERS;
import static house.x1337.app.smb3.enumeration.LevelSceneType.DEFAULT;
import static house.x1337.app.smb3.enumeration.PortalType.IN;
import static house.x1337.app.smb3.enumeration.ScrollMode.PLAYER_DRIVEN;
import static house.x1337.app.smb3.enumeration.VirtualObjectType.MARIO_SPAWN_POINT;
import static house.x1337.app.smb3.enumeration.VirtualObjectType.PORTAL_WARP;
import static house.x1337.app.smb3.enumeration.VirtualObjectType.RENDERING_STARTER;
import static house.x1337.app.smb3.enumeration.VirtualObjectType.TOAD_SPAWN_POINT;
import static house.x1337.app.smb3.enumeration.VirtualObjectType.VIEWPORT_TOP;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static house.x1337.app.smb3.util.factory.LevelSceneEditorTabFactory.forTab;
import static java.awt.BorderLayout.CENTER;
import static java.awt.BorderLayout.SOUTH;
import static java.awt.Font.MONOSPACED;
import static java.awt.Font.PLAIN;
import static java.util.Comparator.comparingInt;
import static javax.swing.BorderFactory.createEmptyBorder;

@Data
@Prototype
@RequiredArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class LevelSceneEditorTab extends BaseEditorTab
    implements LevelSceneEditorCapabilities, WarpNoteBlockCapabilities {
    private static final Comparator<Coordinates> TOP_TO_BOTTOM_LEFT_TO_RIGHT =
        comparingInt(Coordinates::y).thenComparingInt(Coordinates::x);

    private final JLabel statusLabel = new JLabel(" ");
    private final LevelSceneEditorGrid levelSceneEditorGrid = forTab(this);
    private final LevelSceneImportRouter levelSceneImportRouter;
    private final TilePalettePanel tilePalettePanel;
    private final PaletteSelectionService paletteSelectionService;
    private final EnemyStampService enemyStampService;
    private final ObjectStampService objectStampService;
    private final Runnable previewRefresher = levelSceneEditorGrid::refreshPreview;

    private Coordinates levelCompletionCard = null;
    private Coordinates renderingStarter = null;
    private Coordinates spawnPoint = null;
    private Coordinates toadSpawnPoint = null;
    private Coordinates viewportTop = null;
    private MovingArea movingArea = null;
    /** While set, a left click on the grid hands its cell here instead of editing; see MovingAreaWindow. */
    private Consumer<Coordinates> cellPicker = null;
    /** The corners picked so far in the moving area window, drawn on the grid while it is open. */
    private List<Coordinates> pickedCorners = List.of();
    private EnemyPlacement selectedEnemyPlacement = null;
    private ObjectPlacement selectedObjectPlacement = null;
    private LevelSceneDimensions levelSceneDimensions;
    private LevelSceneLayer activeLayer;
    private List<LevelSceneLayer> layers;
    private List<Portal> portals = new ArrayList<>();
    private CameraTimeline cameraTimeline = null;
    private MusicTrack backgroundMusic = null;
    private ScrollMode scrollMode = PLAYER_DRIVEN;
    private String sceneDescription = null;
    private String sceneId = null;
    private String sceneTitle = null;
    private LevelSceneType sceneType = DEFAULT;
    private Tile[][] importGrid;

    @PostConstruct
    void init() {
        setLayout(new BorderLayout());

        levelSceneDimensions = new LevelSceneDimensions(VIEWPORT_TILES_X, VIEWPORT_TILES_Y);
        initLayers();

        final JScrollPane scrollPane = new JScrollPane(levelSceneEditorGrid);
        scrollPane.getHorizontalScrollBar().setUnitIncrement(TILE_SIZE);
        scrollPane.getVerticalScrollBar().setUnitIncrement(TILE_SIZE);

        statusLabel.setBorder(createEmptyBorder(4, 8, 4, 8));
        statusLabel.setFont(new Font(MONOSPACED, PLAIN, 12));

        add(scrollPane, CENTER);
        add(statusLabel, SOUTH);

        paletteSelectionService.addSelectionListener(previewRefresher);
        updateStatus(null);
    }

    public void setActiveLayer(final LevelSceneLayer activeLayer) {
        this.activeLayer = activeLayer;
        levelSceneEditorGrid.refreshPreview();
    }

    public void newScene(final int newRows, final int newCols) {
        levelSceneDimensions = new LevelSceneDimensions(newCols, newRows);
        initLayers();
        resetContent();
        resetIdentity();
        refreshSize();
    }

    /**
     * Empties every layer and removes the markers, the card and the portals. The scene keeps its id, title,
     * description, music, scroll mode and size, so saving it afterwards overwrites the stored scene.
     */
    public void clearScene() {
        for (final LevelSceneLayer layer : layers) {
            for (final Tile[] row : layer.getTiles()) {
                Arrays.fill(row, NULL_TILE);
            }
            layer.getEnemyPlacements().clear();
            layer.getObjectPlacements().clear();
        }
        resetContent();
        levelSceneEditorGrid.repaint();
        updateStatus(null);
    }

    private void resetContent() {
        selectedEnemyPlacement = null;
        selectedObjectPlacement = null;
        renderingStarter = null;
        spawnPoint = null;
        toadSpawnPoint = null;
        viewportTop = null;
        movingArea = null;
        levelCompletionCard = null;
        portals = new ArrayList<>();
    }

    private void resetIdentity() {
        sceneTitle = null;
        sceneDescription = null;
        backgroundMusic = null;
        scrollMode = PLAYER_DRIVEN;
        cameraTimeline = null;
        sceneId = null;
        sceneType = DEFAULT;
    }

    /**
     * Lists the content a resize to {@code newColumns} by {@code newRows} would cut. The bottom-left corner stays
     * where it is, so shrinking cuts rows at the top and columns at the right.
     *
     * @return the cut cells, in the current coordinates, top to bottom and left to right, grouped by layer label
     *     (the card, the portals and the enemies, by their rendering starter, count as the NPC layer's), then one
     *     group each for the spawn point, the rendering starter and the viewport top; empty when nothing would be lost
     */
    @Override
    public Map<String, List<Coordinates>> findContentCutBy(final int newColumns, final int newRows) {
        final int cutTopRows = levelSceneDimensions.rows() - newRows;
        final Map<String, List<Coordinates>> cut = new LinkedHashMap<>();
        for (final LevelSceneLayer layer : layers) {
            final Set<Coordinates> cells = new LinkedHashSet<>();
            final Tile[][] tiles = layer.getTiles();
            for (int row = 0; row < levelSceneDimensions.rows(); row++) {
                for (int column = 0; column < levelSceneDimensions.columns(); column++) {
                    final Tile tile = tiles[row][column];
                    if (tile != null && tile != NULL_TILE && isCut(of(column, row), newColumns, cutTopRows)) {
                        cells.add(of(column, row));
                    }
                }
            }
            if (layer.getType() == NON_PLAYABLE_CHARACTERS) {
                for (final EnemyPlacement enemy : layer.getEnemyPlacements()) {
                    if (isCut(enemy.rendererCell(), newColumns, cutTopRows)) {
                        cells.add(enemy.rendererCell());
                    }
                }
                for (final ObjectPlacement object : layer.getObjectPlacements()) {
                    cellsOf(object).ifPresent(area -> addCutCells(cells, area, newColumns, cutTopRows));
                }
                if (levelCompletionCard != null && isCut(levelCompletionCard, newColumns, cutTopRows)) {
                    cells.add(levelCompletionCard);
                }
                for (final Portal portal : portals) {
                    for (final Coordinates cell : portal.cells()) {
                        if (isCut(cell, newColumns, cutTopRows)) {
                            cells.add(cell);
                        }
                    }
                }
            }
            if (!cells.isEmpty()) {
                cut.put(layer.getType().getLabel(), cells.stream().sorted(TOP_TO_BOTTOM_LEFT_TO_RIGHT).toList());
            }
        }
        final List<Coordinates> cutSpawnPointCells = spawnPointCells().stream()
            .filter(cell -> isCut(cell, newColumns, cutTopRows))
            .toList();
        if (!cutSpawnPointCells.isEmpty()) {
            cut.put(MARIO_SPAWN_POINT.getLabel(), cutSpawnPointCells);
        }
        final List<Coordinates> cutToadSpawnPointCells = toadSpawnPointCells().stream()
            .filter(cell -> isCut(cell, newColumns, cutTopRows))
            .toList();
        if (!cutToadSpawnPointCells.isEmpty()) {
            cut.put(TOAD_SPAWN_POINT.getLabel(), cutToadSpawnPointCells);
        }
        if (renderingStarter != null && isCut(renderingStarter, newColumns, cutTopRows)) {
            cut.put(RENDERING_STARTER.getLabel(), List.of(renderingStarter));
        }
        if (viewportTop != null && isCut(viewportTop, newColumns, cutTopRows)) {
            cut.put(VIEWPORT_TOP.getLabel(), List.of(viewportTop));
        }
        return cut;
    }

    private boolean isCut(final Coordinates cell, final int newColumns, final int cutTopRows) {
        return cell.y() < cutTopRows || cell.x() >= newColumns;
    }

    private void addCutCells(
        final Set<Coordinates> cut,
        final MultiTileArea area,
        final int newColumns,
        final int cutTopRows
    ) {
        for (int row = area.row(); row <= area.lastRow(); row++) {
            for (int column = area.column(); column <= area.lastColumn(); column++) {
                if (isCut(of(column, row), newColumns, cutTopRows)) {
                    cut.add(of(column, row));
                }
            }
        }
    }

    /**
     * Resizes the scene keeping its bottom-left corner where it is: rows are added or removed at the top and
     * columns at the right. Everything placed moves down by the rows added (up by the rows removed), so it keeps
     * its place relative to the ground. Whatever ends up outside the scene is dropped, which is why the size dialog
     * first checks {@link #findContentCutBy(int, int)}.
     */
    @Override
    public void resizeGrid(final int newColumns, final int newRows) {
        final int rowShift = newRows - levelSceneDimensions.rows();
        for (final LevelSceneLayer layer : layers) {
            layer.setTiles(shiftedTiles(layer.getTiles(), newColumns, newRows, rowShift));
        }
        final LevelSceneDimensions resized = new LevelSceneDimensions(newColumns, newRows);
        for (final LevelSceneLayer layer : layers) {
            layer.setEnemyPlacements(new ArrayList<>(layer.getEnemyPlacements()
                .stream()
                .map(enemy -> enemy.movedBy(0, rowShift * TILE_SPRITE_SIZE))
                .filter(enemy -> !isOutside(enemy.rendererCell(), resized))
                .toList()));
        }
        selectedEnemyPlacement = null;
        levelSceneDimensions = resized;
        for (final LevelSceneLayer layer : layers) {
            layer.setObjectPlacements(new ArrayList<>(layer.getObjectPlacements()
                .stream()
                .map(object -> object.movedBy(0, rowShift))
                .filter(object -> cellsOf(object).filter(this::isOutsideTheScene).isEmpty())
                .toList()));
        }
        selectedObjectPlacement = null;
        if (importGrid != null) {
            importGrid = shiftedTiles(importGrid, newColumns, newRows, rowShift);
        }
        renderingStarter = shiftedCell(renderingStarter, rowShift);
        spawnPoint = shiftedCell(spawnPoint, rowShift);
        toadSpawnPoint = shiftedCell(toadSpawnPoint, rowShift);
        viewportTop = shiftedCell(viewportTop, rowShift);
        movingArea = shiftedMovingArea(rowShift, resized);
        levelCompletionCard = shiftedCell(levelCompletionCard, rowShift);
        for (final Portal portal : portals) {
            portal.setCoordinates(of(portal.getCoordinates().x(), portal.getCoordinates().y() + rowShift));
        }
        portals.removeIf(portal -> portal.cells().stream().anyMatch(this::isOutsideTheScene));
        dropDetachedWarpPortals();
        refreshSize();
    }

    /** The moving area moved with the rows, dropped when the resize leaves any of it outside the scene. */
    private MovingArea shiftedMovingArea(final int rowShift, final LevelSceneDimensions resized) {
        if (movingArea == null) {
            return null;
        }
        final MovingArea shifted = movingArea.toBuilder()
            .upperLeft(of(movingArea.getUpperLeft().x(), movingArea.getUpperLeft().y() + rowShift))
            .lowerRight(of(movingArea.getLowerRight().x(), movingArea.getLowerRight().y() + rowShift))
            .build();
        return shifted.fitsIn(resized) ? shifted : null;
    }

    private Coordinates shiftedCell(
        final Coordinates cell,
        final int rowShift
    ) {
        if (cell == null) {
            return null;
        }
        final Coordinates shifted = of(cell.x(), cell.y() + rowShift);
        return isOutsideTheScene(shifted) ? null : shifted;
    }

    private void refreshSize() {
        levelSceneEditorGrid.setPreferredSize(levelSceneDimensions.toPixels());
        levelSceneEditorGrid.revalidate();
        levelSceneEditorGrid.repaint();
        updateStatus(null);
    }

    /** Whether a spawn point stored at {@code upperCell} has both of its cells inside the scene. */
    public boolean spawnPointFits(final Coordinates upperCell) {
        return !isOutsideTheScene(upperCell) && !isOutsideTheScene(upperCell.getOneBelow());
    }

    public boolean hasLevelCompletionCard() {
        return levelCompletionCard != null;
    }

    /**
     * Gives a blank scene one empty, visible layer per {@link LevelSceneLayerType}, bottom to top, so every
     * layer is editable from the start, as it is for loaded and imported scenes. Air is the active one.
     */
    private void initLayers() {
        layers = new ArrayList<>(Arrays.stream(LevelSceneLayerType.values())
            .sorted(comparingInt(LevelSceneLayerType::getOrder))
            .map(type -> LevelSceneLayer.builder()
                .type(type)
                .visible(true)
                .tiles(emptyTiles(levelSceneDimensions.rows(), levelSceneDimensions.columns()))
                .build())
            .toList());
        activeLayer = layers.stream()
            .filter(layer -> layer.getType() == AIR)
            .findFirst()
            .orElseThrow();
    }

    /**
     * Places the armed palette item on {@code cell}. An armed enemy goes on {@code enemyPixel}, the level pixel for
     * the top-left of its rendering starter part, or exactly on the cell when that is {@code null}.
     */
    public void paintTile(
        final Coordinates cell,
        final Coordinates enemyPixel
    ) {
        if (isOutsideTheScene(cell)) {
            return;
        }
        final VirtualObjectType selectedVirtualObject = paletteSelectionService.getSelectedVirtualObject();
        if (selectedVirtualObject != null) {
            switch (selectedVirtualObject.getCategory()) {
                case PORTAL -> placePortal(selectedVirtualObject, cell);
                case CARD -> placeLevelCompletionCard(cell);
                case PLATFORM_BEHAVIOUR -> placePlatformBehaviour(cell);
                case RENDERING_STARTER -> placeRenderingStarter(cell);
                case SPAWN_POINT -> placeSpawnPoint(selectedVirtualObject, cell);
                case VIEWPORT_TOP -> placeViewportTop(cell);
            }
            return;
        }
        final ObjectStamp selectedObject = paletteSelectionService.getSelectedObject();
        if (selectedObject != null) {
            placeObject(selectedObject, cell);
            return;
        }
        final EnemyStamp selectedEnemy = paletteSelectionService.getSelectedEnemy();
        if (selectedEnemy != null) {
            placeEnemy(selectedEnemy, enemyPixel == null
                ? selectedEnemy.placedAt(cell)
                : selectedEnemy.placedAtPixel(enemyPixel));
            return;
        }
        final Tile selectedTile = paletteSelectionService.getSelectedTile();
        if (selectedTile == null) {
            return;
        }
        final PixelArea placed = new MultiTileArea(cell).toPixelArea();
        if (refusesOverlap(placed)) {
            return;
        }
        if (activeLayer.getType() == INTERACTIVE_OBJECTS && isWarpNoteBlock(selectedTile)) {
            placeWarpNoteBlock(selectedTile, cell, placed);
            return;
        }
        activeLayer.getTiles()[cell.y()][cell.x()] = selectedTile;
        dropDetachedWarpPortals();
        levelSceneEditorGrid.notePlacement(placed);
        levelSceneEditorGrid.repaint();
    }

    /**
     * Clears a cell of the active layer, the click falling on {@code levelPixel} inside it. On the NPC layer, a
     * virtual object, an enemy or an object there is removed instead and the layer's tiles are left alone. Objects
     * drawn on top go first: the card, then the rendering starter, then the spawn points, then the viewport top, then
     * the portals, then a platform's behaviour, then the topmost enemy whose box holds the pixel, then the topmost
     * object. A warp note block's own portal stays: it goes with its block only.
     */
    public void eraseAt(final Coordinates cell, final Coordinates levelPixel) {
        if (!isOutsideTheScene(cell)) {
            if (removeLevelCompletionCardAt(cell)
                || removeRenderingStarterAt(cell)
                || removeSpawnPointAt(cell)
                || removeToadSpawnPointAt(cell)
                || removeViewportTopAt(cell)
                || removePortalAt(cell)
                || removePlatformBehaviourAt(cell)
                || removeEnemyAt(levelPixel)
                || removeObjectAt(levelPixel)) {
                levelSceneEditorGrid.repaint();
                return;
            }
            activeLayer.getTiles()[cell.y()][cell.x()] = NULL_TILE;
            dropDetachedWarpPortals();
            levelSceneEditorGrid.repaint();
        }
    }

    /** Whether a virtual object is armed, which places on a click only, never on a drag. */
    public boolean isPlacingVirtualObject() {
        return paletteSelectionService.getSelectedVirtualObject() != null;
    }

    /**
     * Whether the armed item places on a press only, never on a drag: a virtual object, or a warp note block bound
     * for the Interactive Objects layer, as both open a window per placement.
     */
    public boolean placesOnPressOnly() {
        if (isPlacingVirtualObject()) {
            return true;
        }
        return activeLayer != null
            && activeLayer.getType() == INTERACTIVE_OBJECTS
            && paletteSelectionService.getSelectedEnemy() == null
            && isWarpNoteBlock(paletteSelectionService.getSelectedTile());
    }

    /**
     * Places a warp note block together with its own way in, an In warp portal on the same cell, once the author has
     * described the portal. Cancelling places neither.
     */
    private void placeWarpNoteBlock(final Tile tile, final Coordinates cell, final PixelArea placed) {
        final Portal portal = Portal.builder()
            .type(IN)
            .virtualObjectType(PORTAL_WARP)
            .levelSceneId(sceneId)
            .coordinates(cell)
            .build();
        final PortalPrompt prompt = getBean(PortalPrompt.class);
        final Optional<String> broken = validate(levelSceneDimensions, staticEnvironmentTiles(), portals, portal);
        if (broken.isPresent()) {
            prompt.warn(this, PORTAL_WARP, broken.get());
            return;
        }
        final Optional<PortalDetails> details = prompt.ask(this, PORTAL_WARP, cell, List.of(IN));
        if (details.isEmpty()) {
            return;
        }
        portal.setDescription(details.get().description());
        activeLayer.getTiles()[cell.y()][cell.x()] = tile;
        portals.add(portal);
        levelSceneEditorGrid.notePlacement(placed);
        levelSceneEditorGrid.repaint();
    }

    @Override
    public void moveTile(final Tile tile, final LevelSceneLayerType target) {
        LevelSceneEditorCapabilities.super.moveTile(tile, target);
        dropDetachedWarpPortals();
    }

    @Override
    public void replaceTile(final Tile from, final Tile to) {
        LevelSceneEditorCapabilities.super.replaceTile(from, to);
        dropDetachedWarpPortals();
    }

    @Override
    public void reRouteImportedLayers() {
        LevelSceneEditorCapabilities.super.reRouteImportedLayers();
        dropDetachedWarpPortals();
    }

    /**
     * Places a portal anchored on the clicked cell, which becomes its lowest leftmost cell. The placement must
     * pass {@code PortalPlacementRules}; otherwise the author is told why and nothing is placed. The author then
     * picks the portal's type and description, and cancelling places nothing.
     */
    private void placePortal(final VirtualObjectType type, final Coordinates cell) {
        if (activeLayer == null || activeLayer.getType() != NON_PLAYABLE_CHARACTERS) {
            return;
        }
        final Portal candidate = Portal.builder()
            .virtualObjectType(type)
            .levelSceneId(sceneId)
            .coordinates(cell)
            .build();
        final PortalPrompt prompt = getBean(PortalPrompt.class);
        final Optional<String> broken = validate(levelSceneDimensions, staticEnvironmentTiles(), portals, candidate);
        if (broken.isPresent()) {
            prompt.warn(this, type, broken.get());
            return;
        }
        final Optional<PortalDetails> details = prompt.ask(this, type, cell, offeredTypes(type));
        if (details.isEmpty()) {
            return;
        }
        candidate.setType(details.get().type());
        candidate.setDescription(details.get().description());
        portals.add(candidate);
        levelSceneEditorGrid.repaint();
    }

    private boolean removePortalAt(final Coordinates cell) {
        if (activeLayer == null || activeLayer.getType() != NON_PLAYABLE_CHARACTERS) {
            return false;
        }
        return portals.removeIf(portal -> !isBlockBound(portal) && portal.occupies(cell));
    }

    /**
     * Puts the scene's level completion card on the clicked cell, on the NPC layer only. Any cell inside the scene
     * will do: there is no prompt and no placement rule. A scene has at most one card, so placing it again moves it.
     */
    private void placeLevelCompletionCard(final Coordinates cell) {
        if (activeLayer == null || activeLayer.getType() != NON_PLAYABLE_CHARACTERS) {
            return;
        }
        levelCompletionCard = cell;
        levelSceneEditorGrid.repaint();
    }

    private boolean removeLevelCompletionCardAt(final Coordinates cell) {
        if (activeLayer == null || activeLayer.getType() != NON_PLAYABLE_CHARACTERS) {
            return false;
        }
        if (!cell.equals(levelCompletionCard)) {
            return false;
        }
        levelCompletionCard = null;
        return true;
    }

    private void placeRenderingStarter(final Coordinates cell) {
        if (isNpcLayerActive()) {
            renderingStarter = cell;
            levelSceneEditorGrid.repaint();
        }
    }

    private boolean removeRenderingStarterAt(final Coordinates cell) {
        if (!isNpcLayerActive() || !cell.equals(renderingStarter)) {
            return false;
        }
        renderingStarter = null;
        return true;
    }

    private void placeViewportTop(final Coordinates cell) {
        if (isNpcLayerActive()) {
            viewportTop = cell;
            levelSceneEditorGrid.repaint();
        }
    }

    private boolean removeViewportTopAt(final Coordinates cell) {
        if (!isNpcLayerActive() || !cell.equals(viewportTop)) {
            return false;
        }
        viewportTop = null;
        return true;
    }

    /**
     * Puts the scene's one spawn point of {@code type}, Mario's or Toad's, with its lower cell on the clicked one, on
     * the NPC layer only, moving it if already placed. A click on the top row places nothing, as the upper cell would
     * fall outside the scene.
     */
    private void placeSpawnPoint(
        final VirtualObjectType type,
        final Coordinates cell
    ) {
        final Coordinates upperCell = of(cell.x(), cell.y() - 1);
        if (isNpcLayerActive() && spawnPointFits(upperCell)) {
            if (type == TOAD_SPAWN_POINT) {
                toadSpawnPoint = upperCell;
            } else {
                spawnPoint = upperCell;
            }
            levelSceneEditorGrid.repaint();
        }
    }

    private boolean removeToadSpawnPointAt(final Coordinates cell) {
        if (!isNpcLayerActive() || !toadSpawnPointCells().contains(cell)) {
            return false;
        }
        toadSpawnPoint = null;
        return true;
    }

    private boolean removeSpawnPointAt(final Coordinates cell) {
        if (!isNpcLayerActive() || !spawnPointCells().contains(cell)) {
            return false;
        }
        spawnPoint = null;
        return true;
    }

    /**
     * @param cell the cell under the mouse, or {@code null} when there is none to report
     */
    public void updateStatus(final Coordinates cell) {
        updateStatus(cell, null);
    }

    /**
     * @param cell       the cell under the mouse, or {@code null} when there is none to report
     * @param enemyPixel where a click would place the armed enemy, or {@code null} when there is none
     */
    public void updateStatus(final Coordinates cell, final Coordinates enemyPixel) {
        final String pos = (cell != null && cell.x() >= 0 && cell.y() >= 0)
            ? "  |  col=" + cell.x() + "  row=" + cell.y()
            : "";
        final VirtualObjectType selectedVirtualObject = paletteSelectionService.getSelectedVirtualObject();
        if (selectedVirtualObject != null) {
            statusLabel.setText(
                selectedVirtualObject.getLabel()
                    + "  |  " + selectedVirtualObject.getColumns() + " × " + selectedVirtualObject.getRows() + " tiles"
                    + "  |  click places its lower-left tile"
                    + placementNote(selectedVirtualObject)
                    + pos
            );
            return;
        }
        final EnemyStamp selectedEnemy = paletteSelectionService.getSelectedEnemy();
        if (selectedEnemy != null) {
            statusLabel.setText(
                "Enemy: " + selectedEnemy.getEnemyType().getLabel()
                    + "  |  " + selectedEnemy.getColumns() + " × " + selectedEnemy.getRows() + " tiles"
                    + enemyPlacementNote(enemyPixel) + pos + selectedEnemyNote()
            );
            return;
        }
        final ObjectStamp selectedObject = paletteSelectionService.getSelectedObject();
        if (selectedObject != null) {
            statusLabel.setText(
                "Object: " + selectedObject.getObjectType().getLabel()
                    + "  |  " + selectedObject.getColumns() + " × " + selectedObject.getRows() + " tiles"
                    + "  |  click places its rendering starter on the cell" + pos + selectedObjectNote()
            );
            return;
        }
        final Tile selectedTile = paletteSelectionService.getSelectedTile();
        if (selectedTile == null) {
            statusLabel.setText("No tile selected — pick one from the Tiles palette" + selectedEnemyNote()
                + selectedObjectNote());
            return;
        }
        final TileType type = selectedTile.getType();
        final String tileName = type != null ? type.getLabel() : "(none)";
        final int rows = levelSceneDimensions.rows();
        final int columns = levelSceneDimensions.columns();
        statusLabel.setText(
            "Tile: " + tileName + "  |  " + rows + " rows × " + columns + " columns" + pos + selectedEnemyNote()
                + selectedObjectNote()
        );
    }

    /** Whether a grid click has anything to place — a tile, a whole enemy, or a virtual object. */
    public boolean hasPlaceableSelection() {
        return paletteSelectionService.hasSelection();
    }

    /** Selects the enemy under {@code levelPixel}, or failing one the object there, dropping the other selection. */
    public void selectPlacementAt(final Coordinates levelPixel) {
        selectEnemyAt(levelPixel);
        selectObjectAt(selectedEnemyPlacement == null ? levelPixel : null);
    }

    @Override
    public Optional<WoodenPlatformBehaviour> askPlatformBehaviour(final WoodenPlatformBehaviour current) {
        return getBean(PlatformBehaviourPrompt.class).ask(this, current);
    }

    @Override
    public String resolveTitle() {
        final String title = getSceneTitle();
        return (title != null && !title.isBlank()) ? title : "Untitled Scene";
    }

    @Override
    public void onClose() {
        paletteSelectionService.removeSelectionListener(previewRefresher);
        levelSceneEditorGrid.dispose();
        getBean(LevelSceneTabs.class).forget(this);
    }
}
