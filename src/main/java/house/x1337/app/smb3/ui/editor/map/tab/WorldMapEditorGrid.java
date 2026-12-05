package house.x1337.app.smb3.ui.editor.map.tab;

import house.x1337.app.smb3.game.map.Level;
import house.x1337.app.smb3.game.map.LevelNumberOverlay;
import house.x1337.app.smb3.game.map.WorldMap.WorldMapLayer;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.PixelArea;
import house.x1337.app.smb3.model.game.enemy.EnemyStamp;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.ui.editor.component.EnemyPlacementGrid;
import house.x1337.app.smb3.ui.editor.level.enemy.palette.EnemyTilesAssembler;
import house.x1337.app.smb3.ui.editor.level.tab.BlockerFlash;
import house.x1337.app.smb3.ui.editor.level.tab.EnemyImages;
import house.x1337.app.smb3.ui.editor.level.tab.EnemyPlacementDrawing;

import javax.swing.AbstractAction;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import static house.x1337.app.smb3.GameConstants.NULL_TILE;
import static house.x1337.app.smb3.GameConstants.TILE_SCALE;
import static house.x1337.app.smb3.GameConstants.TILE_SIZE;
import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static house.x1337.app.smb3.enumeration.LevelAnchor.TILE;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.ACTIVE_MAP_OBJECTS;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.PATHS_AND_LEVELS;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static java.awt.Color.BLACK;
import static java.awt.RenderingHints.KEY_INTERPOLATION;
import static java.awt.RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR;
import static java.awt.event.KeyEvent.VK_DOWN;
import static java.awt.event.KeyEvent.VK_ESCAPE;
import static java.awt.event.KeyEvent.VK_LEFT;
import static java.awt.event.KeyEvent.VK_RIGHT;
import static java.awt.event.KeyEvent.VK_UP;
import static java.lang.Math.clamp;
import static javax.swing.KeyStroke.getKeyStroke;
import static javax.swing.SwingUtilities.isLeftMouseButton;
import static javax.swing.SwingUtilities.isRightMouseButton;

/**
 * Draws a world map tab's visible layers, bottom to top, the NPCs over Active Map Objects, grid lines, and the armed
 * tile or NPC at half opacity under the pointer. A left press or drag paints or places an NPC on the cell, a right one
 * removes the NPC there or else erases. A left press selects the NPC under it, which the arrow keys move a cell at a
 * time. A double click opens the Level window for a level tile or an NPC, and each numbered level tile with a Level
 * shows its number. Only the cells inside the clip are drawn.
 */
public class WorldMapEditorGrid extends JPanel implements EnemyPlacementDrawing, EnemyPlacementGrid {
    private static final Color GRID_LINES = new Color(0, 0, 0, 40);
    private static final float PREVIEW_ALPHA = 0.5f;

    private final WorldMapEditorTab tab;
    private final Map<Integer, BufferedImage> tileImageCache = new HashMap<>();
    private final BlockerFlash blockerFlash = new BlockerFlash(this::repaint, System::currentTimeMillis);
    private final LevelNumberOverlay levelNumberOverlay = new LevelNumberOverlay();
    private EnemyImages enemyImages;
    private Coordinates hoveredCell;

    public WorldMapEditorGrid(final WorldMapEditorTab tab) {
        this.tab = tab;
        setBackground(BLACK);
        setFocusable(true);
        bindNudgeKeys();
        final MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mousePressed(final MouseEvent event) {
                requestFocusInWindow();
                blockerFlash.beginGesture();
                tab.beginGesture();
                hover(cellUnder(event));
                if (isLeftMouseButton(event) && event.getClickCount() == 2) {
                    tab.openLevelAt(cellUnder(event), levelPixelUnder(event));
                    return;
                }
                if (isLeftMouseButton(event)) {
                    tab.selectEnemyAt(levelPixelUnder(event));
                }
                edit(event);
            }

            @Override
            public void mouseDragged(final MouseEvent event) {
                hover(cellUnder(event));
                edit(event);
            }

            @Override
            public void mouseMoved(final MouseEvent event) {
                hover(cellUnder(event));
            }

            @Override
            public void mouseExited(final MouseEvent event) {
                hover(null);
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
    }

    /** Drops the cached image of a tile whose pixels changed, so the next paint draws it again. */
    public void invalidateTile(final int tileId) {
        tileImageCache.remove(tileId);
        repaint();
    }

    public void repaintCell(final Coordinates cell) {
        repaint(cellBox(cell));
    }

    /** Repaints the cell under the pointer, after the armed tile or NPC or the active layer changed. */
    public void refreshPreview() {
        if (hoveredCell != null) {
            repaintCell(hoveredCell);
        }
    }

    @Override
    public void refusePlacement(final List<PixelArea> blockers) {
        blockerFlash.refuse(blockers);
    }

    @Override
    public void notePlacement(final PixelArea placed) {
        blockerFlash.notePlaced(placed);
    }

    public void dispose() {
        blockerFlash.stop();
    }

    private void edit(final MouseEvent event) {
        final Coordinates cell = cellUnder(event);
        if (isRightMouseButton(event)) {
            tab.eraseAt(cell, levelPixelUnder(event));
        } else if (isLeftMouseButton(event) && !tab.placeArmedEnemyAt(cell)) {
            tab.paintAt(cell);
        }
        tab.updateStatus(cell);
    }

    private void hover(final Coordinates cell) {
        tab.updateStatus(cell);
        if (Objects.equals(cell, hoveredCell)) {
            return;
        }
        final Coordinates previous = hoveredCell;
        hoveredCell = cell;
        if (previous != null) {
            repaintCell(previous);
        }
        refreshPreview();
    }

    /** Arrow keys move the selected NPC by a cell and Escape drops the selection; otherwise the keys scroll. */
    private void bindNudgeKeys() {
        bindKey(getKeyStroke(VK_LEFT, 0), "nudgeLeft", () -> nudgeSelectedEnemy(-1, 0));
        bindKey(getKeyStroke(VK_RIGHT, 0), "nudgeRight", () -> nudgeSelectedEnemy(1, 0));
        bindKey(getKeyStroke(VK_UP, 0), "nudgeUp", () -> nudgeSelectedEnemy(0, -1));
        bindKey(getKeyStroke(VK_DOWN, 0), "nudgeDown", () -> nudgeSelectedEnemy(0, 1));
        bindKey(getKeyStroke(VK_ESCAPE, 0), "dropEnemySelection", () -> {
            tab.setSelectedEnemyPlacement(null);
            tab.updateStatus(hoveredCell);
            repaint();
        });
    }

    private void bindKey(final KeyStroke keyStroke, final String name, final Runnable action) {
        getInputMap(WHEN_FOCUSED).put(keyStroke, name);
        getActionMap().put(name, new SelectedEnemyAction(action));
    }

    private void nudgeSelectedEnemy(final int columns, final int rows) {
        blockerFlash.beginGesture();
        tab.nudgeSelectedEnemy(columns * TILE_SPRITE_SIZE, rows * TILE_SPRITE_SIZE);
        tab.updateStatus(hoveredCell);
    }

    /** A key action that only takes the key while an NPC is selected. */
    private final class SelectedEnemyAction extends AbstractAction {
        private final transient Runnable action;

        private SelectedEnemyAction(final Runnable action) {
            this.action = action;
        }

        @Override
        public boolean isEnabled() {
            return tab.getSelectedEnemyPlacement() != null;
        }

        @Override
        public void actionPerformed(final ActionEvent event) {
            action.run();
        }
    }

    private Coordinates cellUnder(final MouseEvent event) {
        return of(event.getX() / TILE_SIZE, event.getY() / TILE_SIZE);
    }

    private Coordinates levelPixelUnder(final MouseEvent event) {
        return of(event.getX() / TILE_SCALE, event.getY() / TILE_SCALE);
    }

    private Rectangle cellBox(final Coordinates cell) {
        return new Rectangle(cell.x() * TILE_SIZE, cell.y() * TILE_SIZE, TILE_SIZE, TILE_SIZE);
    }

    private EnemyImages enemyImages() {
        if (enemyImages == null) {
            enemyImages = new EnemyImages(getBean(EnemyTilesAssembler.class));
        }
        return enemyImages;
    }

    @Override
    protected void paintComponent(final Graphics theseGraphics) {
        super.paintComponent(theseGraphics);
        final Graphics2D graphics = (Graphics2D) theseGraphics.create();
        graphics.setRenderingHint(KEY_INTERPOLATION, VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        final Rectangle clip = graphics.getClipBounds() != null
            ? graphics.getClipBounds()
            : new Rectangle(0, 0, getWidth(), getHeight());
        final int lastColumn = tab.getDimensions().columns() - 1;
        final int lastRow = tab.getDimensions().rows() - 1;
        final int firstVisibleColumn = clamp(clip.x / TILE_SIZE, 0, lastColumn);
        final int lastVisibleColumn = clamp((clip.x + clip.width - 1) / TILE_SIZE, 0, lastColumn);
        final int firstVisibleRow = clamp(clip.y / TILE_SIZE, 0, lastRow);
        final int lastVisibleRow = clamp((clip.y + clip.height - 1) / TILE_SIZE, 0, lastRow);

        for (final WorldMapLayer layer : tab.getLayersBottomToTop()) {
            if (!layer.isVisible()) {
                continue;
            }
            for (int row = firstVisibleRow; row <= lastVisibleRow; row++) {
                for (int column = firstVisibleColumn; column <= lastVisibleColumn; column++) {
                    drawTile(graphics, layer.getTiles()[row][column], column, row);
                }
            }
            if (layer.getType() == PATHS_AND_LEVELS) {
                drawLevelNumbers(graphics, layer, clip);
            }
            if (layer.getType() == ACTIVE_MAP_OBJECTS && !layer.getEnemyPlacements().isEmpty()) {
                drawEnemies(graphics, layer.getEnemyPlacements(), tab, enemyImages());
            }
        }

        graphics.setColor(GRID_LINES);
        graphics.setStroke(new BasicStroke(1f));
        for (int column = firstVisibleColumn; column <= lastVisibleColumn + 1; column++) {
            graphics.drawLine(
                column * TILE_SIZE,
                firstVisibleRow * TILE_SIZE,
                column * TILE_SIZE,
                (lastVisibleRow + 1) * TILE_SIZE
            );
        }
        for (int row = firstVisibleRow; row <= lastVisibleRow + 1; row++) {
            graphics.drawLine(
                firstVisibleColumn * TILE_SIZE,
                row * TILE_SIZE,
                (lastVisibleColumn + 1) * TILE_SIZE,
                row * TILE_SIZE
            );
        }

        if (tab.getLayer(ACTIVE_MAP_OBJECTS).isVisible()) {
            drawSelectedEnemy(graphics, tab);
        }
        drawPreview(graphics);
        blockerFlash.paint(graphics);
        graphics.dispose();
    }

    private void drawPreview(final Graphics2D graphics) {
        if (hoveredCell == null || tab.isOutsideTheMap(hoveredCell)) {
            return;
        }
        final Composite opaque = graphics.getComposite();
        graphics.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, PREVIEW_ALPHA));
        if (tab.canPlaceSelectedEnemy()) {
            final EnemyStamp enemy = tab.getPaletteSelectionService().getSelectedEnemy();
            final Rectangle box = pixelBox(enemy.boundsOf(enemy.placedAt(hoveredCell)));
            graphics.drawImage(enemyImages().of(enemy), box.x, box.y, box.width, box.height, null);
        } else if (tab.canPaintSelectedTile()) {
            drawTile(graphics, tab.getPaletteSelectionService().getSelectedTile(), hoveredCell.x(), hoveredCell.y());
        }
        graphics.setComposite(opaque);
    }

    private void drawLevelNumbers(
        final Graphics2D graphics,
        final WorldMapLayer layer,
        final Rectangle clip
    ) {
        for (final Level level : tab.getLevels()) {
            final Coordinates cell = level.getCell();
            if (level.getAnchor() != TILE || !levelNumberOverlay.isDrawable(level.getNumber())
                || tab.isOutsideTheMap(cell) || !clip.intersects(cellBox(cell))) {
                continue;
            }
            final Tile tile = layer.getTiles()[cell.y()][cell.x()];
            if (tile != null && tile.getType() != null && tile.getType().isNumberedLevelTile()) {
                graphics.drawImage(
                    levelNumberOverlay.imageOf(level.getNumber()),
                    cell.x() * TILE_SIZE,
                    cell.y() * TILE_SIZE,
                    TILE_SIZE,
                    TILE_SIZE,
                    null
                );
            }
        }
    }

    private void drawTile(
        final Graphics2D graphics,
        final Tile tile,
        final int column,
        final int row
    ) {
        if (tile == null || tile == NULL_TILE || tile.getDisplayArgbData() == null) {
            return;
        }
        final BufferedImage image = tileImageCache.computeIfAbsent(tile.getId(), id -> tile.toImage());
        graphics.drawImage(image, column * TILE_SIZE, row * TILE_SIZE, TILE_SIZE, TILE_SIZE, null);
    }
}
