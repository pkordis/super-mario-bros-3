package house.x1337.app.smb3.ui.editor.level.tab;

import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.enumeration.VirtualObjectType;
import house.x1337.app.smb3.game.level.scene.LevelScene.LevelSceneLayer;
import house.x1337.app.smb3.game.sprite.LevelObjectPictures;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.MovingArea;
import house.x1337.app.smb3.model.game.PixelArea;
import house.x1337.app.smb3.model.game.enemy.EnemyStamp;
import house.x1337.app.smb3.model.game.levelobject.ObjectPlacement;
import house.x1337.app.smb3.model.game.portal.Portal;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.ui.editor.component.EnemyPlacementGrid;
import house.x1337.app.smb3.ui.editor.component.FontCapabilities;
import house.x1337.app.smb3.ui.editor.level.enemy.palette.EnemyTilesAssembler;
import house.x1337.app.smb3.ui.editor.level.virtualobject.SpawnPointSprite;
import jakarta.annotation.PostConstruct;
import lombok.AccessLevel;
import lombok.Setter;

import javax.swing.AbstractAction;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

import static house.x1337.app.smb3.GameConstants.NULL_TILE;
import static house.x1337.app.smb3.GameConstants.TILE_SCALE;
import static house.x1337.app.smb3.GameConstants.TILE_SIZE;
import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static house.x1337.app.smb3.enumeration.LevelSceneType.FORTRESS;
import static house.x1337.app.smb3.enumeration.TileType.OBJECT_INTERACTIVE_SINGLE;
import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.NON_PLAYABLE_CHARACTERS;
import static house.x1337.app.smb3.enumeration.VirtualObjectType.LEVEL_COMPLETION_CARD;
import static house.x1337.app.smb3.enumeration.VirtualObjectType.MARIO_SPAWN_POINT;
import static house.x1337.app.smb3.enumeration.VirtualObjectType.RENDERING_STARTER;
import static house.x1337.app.smb3.enumeration.VirtualObjectType.TOAD_SPAWN_POINT;
import static house.x1337.app.smb3.enumeration.VirtualObjectType.VIEWPORT_TOP;
import static house.x1337.app.smb3.enumeration.VirtualObjectType.WOODEN_PLATFORM_BEHAVIOUR;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static java.awt.Color.BLACK;
import static java.awt.event.InputEvent.SHIFT_DOWN_MASK;
import static java.awt.image.BufferedImage.TYPE_INT_ARGB;
import static java.awt.event.KeyEvent.VK_DOWN;
import static java.awt.event.KeyEvent.VK_ESCAPE;
import static java.awt.event.KeyEvent.VK_LEFT;
import static java.awt.event.KeyEvent.VK_RIGHT;
import static java.awt.event.KeyEvent.VK_UP;
import static java.awt.RenderingHints.KEY_ANTIALIASING;
import static java.awt.RenderingHints.KEY_INTERPOLATION;
import static java.awt.RenderingHints.VALUE_ANTIALIAS_ON;
import static java.awt.RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR;
import static java.lang.Math.clamp;
import static javax.swing.KeyStroke.getKeyStroke;

@Setter
@Prototype
public class LevelSceneEditorGrid extends JPanel
    implements
        EnemyPlacementDrawing,
        EnemyPlacementGrid,
        FontCapabilities {
    static final Font PORTAL_LABEL_FONT = new Font(Font.MONOSPACED, Font.BOLD, 16);
    static final int COARSE_NUDGE_PIXELS = 4;
    static final Color MOVING_AREA_COLOUR = new Color(255, 140, 0);
    static final Color MOVING_AREA_CORNER_COLOUR = new Color(255, 140, 0, 120);

    private final Map<TileImageKey, BufferedImage> tileImageCache = new HashMap<>();
    private final LevelSceneEditorTab tab;
    private final SpawnPointSprite spawnPointSprite;
    private final EnemyImages enemyImages;
    private final ObjectImages objectImages;
    private final PlacementPreview placementPreview;
    private final BlockerFlash blockerFlash;
    @Setter(AccessLevel.NONE)
    private Coordinates hoveredCell;
    @Setter(AccessLevel.NONE)
    private Coordinates hoveredEnemyPixel;
    @Setter(AccessLevel.NONE)
    private Rectangle paintedPreviewBox;

    public LevelSceneEditorGrid(
        final LevelSceneEditorTab tab,
        final SpawnPointSprite spawnPointSprite,
        final EnemyTilesAssembler enemyTilesAssembler
    ) {
        this.tab = tab;
        this.spawnPointSprite = spawnPointSprite;
        enemyImages = new EnemyImages(enemyTilesAssembler);
        objectImages = new ObjectImages(enemyTilesAssembler);
        placementPreview = new PlacementPreview(tab, spawnPointSprite, enemyImages, objectImages, this::imageOf);
        blockerFlash = new BlockerFlash(this::repaint, System::currentTimeMillis);
    }

    @PostConstruct
    void init() {
        setBackground(BLACK);
        setFocusable(true);
        bindNudgeKeys();

        final MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mousePressed(final MouseEvent e) {
                requestFocusInWindow();
                // The moving area window is picking a corner: the click only names a cell
                if (tab.getCellPicker() != null) {
                    if (e.getButton() == MouseEvent.BUTTON1) {
                        tab.getCellPicker().accept(cellUnder(e));
                    }
                    return;
                }
                blockerFlash.beginGesture();
                hover(e);
                if (e.getButton() != MouseEvent.BUTTON3) {
                    tab.selectPlacementAt(levelPixelUnder(e));
                }
                handle(e);
            }

            @Override
            public void mouseDragged(final MouseEvent e) {
                hover(e);
                // A portal opens a dialog per placement, so every virtual object, and a warp note block, is placed on
                // a press only.
                if (tab.placesOnPressOnly() || tab.getCellPicker() != null) {
                    return;
                }
                handle(e);
            }

            @Override
            public void mouseMoved(final MouseEvent e) {
                hover(e);
                tab.updateStatus(hoveredCell, hoveredEnemyPixel);
            }

            @Override
            public void mouseExited(final MouseEvent e) {
                hover(null, null);
            }

            private void handle(final MouseEvent e) {
                // Editing is blocked while nothing is armed — no tile and no enemy selected.
                if (!tab.hasPlaceableSelection()) {
                    return;
                }
                final Coordinates cell = cellUnder(e);
                tab.updateStatus(cell, enemyPixelUnder(e));
                if (e.getButton() == MouseEvent.BUTTON3) {
                    tab.eraseAt(cell, levelPixelUnder(e));
                } else {
                    tab.paintTile(cell, enemyPixelUnder(e));
                }
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
    }

    private static Coordinates cellUnder(final MouseEvent e) {
        return of(e.getX() / TILE_SIZE, e.getY() / TILE_SIZE);
    }

    private Coordinates levelPixelUnder(final MouseEvent e) {
        return of(e.getX() / TILE_SCALE, e.getY() / TILE_SCALE);
    }

    /**
     * Where an armed enemy goes for the pointer of {@code e}: the pointer in the middle of its rendering starter part,
     * to the level pixel, or exactly on the cell with Ctrl held or for a stamp placed on the grid. {@code null} while
     * no enemy is armed.
     */
    private Coordinates enemyPixelUnder(final MouseEvent e) {
        final EnemyStamp armed = tab.getPaletteSelectionService().getSelectedEnemy();
        if (armed == null) {
            return null;
        }
        if (e.isControlDown() || (armed.getEnemyType() != null && armed.getEnemyType().isPlacedOnTheGrid())) {
            final Coordinates cell = cellUnder(e);
            return of(cell.x() * TILE_SPRITE_SIZE, cell.y() * TILE_SPRITE_SIZE);
        }
        final Coordinates pointer = levelPixelUnder(e);
        return of(pointer.x() - TILE_SPRITE_SIZE / 2, pointer.y() - TILE_SPRITE_SIZE / 2);
    }

    /**
     * Arrow keys nudge the selected enemy by a pixel, by {@value #COARSE_NUDGE_PIXELS} with Shift, or the selected
     * object by a cell, and Escape drops the selection. While nothing is selected the keys are left to the scroll pane.
     */
    private void bindNudgeKeys() {
        bindNudgeKey(VK_LEFT, -1, 0);
        bindNudgeKey(VK_RIGHT, 1, 0);
        bindNudgeKey(VK_UP, 0, -1);
        bindNudgeKey(VK_DOWN, 0, 1);
        bindKey(getKeyStroke(VK_ESCAPE, 0), "dropEnemySelection", () -> {
            tab.setSelectedEnemyPlacement(null);
            tab.setSelectedObjectPlacement(null);
            tab.updateStatus(hoveredCell);
            repaint();
        });
    }

    private void bindNudgeKey(final int key, final int dx, final int dy) {
        bindKey(getKeyStroke(key, 0), "nudge" + key, () -> nudgeSelectedEnemy(dx, dy));
        bindKey(
            getKeyStroke(key, SHIFT_DOWN_MASK),
            "nudgeCoarse" + key,
            () -> nudgeSelectedEnemy(dx * COARSE_NUDGE_PIXELS, dy * COARSE_NUDGE_PIXELS)
        );
    }

    private void bindKey(final KeyStroke keyStroke, final String name, final Runnable action) {
        getInputMap(WHEN_FOCUSED).put(keyStroke, name);
        getActionMap().put(name, new SelectedEnemyAction(action));
    }

    private void nudgeSelectedEnemy(final int dx, final int dy) {
        blockerFlash.beginGesture();
        if (tab.getSelectedObjectPlacement() != null) {
            tab.nudgeSelectedObject(Integer.signum(dx), Integer.signum(dy));
        } else {
            tab.nudgeSelectedEnemy(dx, dy);
        }
        tab.updateStatus(hoveredCell);
    }

    /** A key action that only takes the key while an enemy or an object is selected. */
    private final class SelectedEnemyAction extends AbstractAction {
        private final transient Runnable action;

        private SelectedEnemyAction(final Runnable action) {
            this.action = action;
        }

        @Override
        public boolean isEnabled() {
            return tab.getSelectedEnemyPlacement() != null || tab.getSelectedObjectPlacement() != null;
        }

        @Override
        public void actionPerformed(final ActionEvent event) {
            action.run();
        }
    }

    private void hover(final MouseEvent e) {
        hover(cellUnder(e), enemyPixelUnder(e));
    }

    private void hover(final Coordinates cell, final Coordinates enemyPixel) {
        if (Objects.equals(cell, hoveredCell) && Objects.equals(enemyPixel, hoveredEnemyPixel)) {
            return;
        }
        hoveredCell = cell;
        hoveredEnemyPixel = enemyPixel;
        refreshPreview();
    }

    /**
     * Repaints the preview's old and new area, after the hovered cell or enemy pixel, the selection or the active layer
     * changed.
     */
    public void refreshPreview() {
        final Rectangle box = hoveredCell == null
            ? null
            : placementPreview.boxAt(hoveredCell, hoveredEnemyPixel).orElse(null);
        Stream.of(paintedPreviewBox, box)
            .filter(Objects::nonNull)
            .reduce(Rectangle::union)
            .ifPresent(this::repaint);
        paintedPreviewBox = box;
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

    /**
     * A tile shows its own stamp. In a fortress scene a level object's stamp is shown in its picture's fortress colours.
     */
    private BufferedImage imageOf(final Tile tile) {
        final boolean fortress = tab.getSceneType() == FORTRESS;
        return tileImageCache.computeIfAbsent(new TileImageKey(tile.getId(), fortress), key -> {
            if (!fortress || tile.getType() != OBJECT_INTERACTIVE_SINGLE) {
                return tile.toImage();
            }
            final LevelObjectPictures pictures = getBean(LevelObjectPictures.class);
            return Optional.ofNullable(pictures)
                .flatMap(found -> found.inFortressColours(tile))
                .map(this::toImage)
                .orElseGet(tile::toImage);
        });
    }

    private BufferedImage toImage(final int[] pixels) {
        final BufferedImage image = new BufferedImage(TILE_SPRITE_SIZE, TILE_SPRITE_SIZE, TYPE_INT_ARGB);
        image.setRGB(0, 0, TILE_SPRITE_SIZE, TILE_SPRITE_SIZE, pixels, 0, TILE_SPRITE_SIZE);
        return image;
    }

    private void drawTile(
        final Graphics2D graphics,
        final Tile tile,
        final int x,
        final int y
    ) {
        if (tile == null || tile == NULL_TILE) {
            return;
        }
        graphics.drawImage(imageOf(tile), x, y, TILE_SIZE, TILE_SIZE, null);
    }

    /**
     * Drops the cached image for the given tile id so the next paint re-renders it from the
     * tile's current pixel data (used after a tile is classified and its {@code argbData} changes).
     */
    public void invalidateTile(final int tileId) {
        tileImageCache.remove(new TileImageKey(tileId, false));
        tileImageCache.remove(new TileImageKey(tileId, true));
    }

    private record TileImageKey(int tileId, boolean fortress) {
    }

    /**
     * The scene cells a paint must cover to fill {@code clip}, the whole scene when there is no clip. The range never
     * leaves the scene, even where the panel is stretched past it.
     */
    CellRange visibleCells(final Rectangle clip) {
        final int lastColumn = tab.getLevelSceneDimensions().columns() - 1;
        final int lastRow = tab.getLevelSceneDimensions().rows() - 1;
        if (clip == null) {
            return new CellRange(0, lastColumn, 0, lastRow);
        }
        return new CellRange(
            clamp(clip.x / TILE_SIZE, 0, lastColumn),
            clamp((clip.x + clip.width - 1) / TILE_SIZE, 0, lastColumn),
            clamp(clip.y / TILE_SIZE, 0, lastRow),
            clamp((clip.y + clip.height - 1) / TILE_SIZE, 0, lastRow)
        );
    }

    record CellRange(int firstColumn, int lastColumn, int firstRow, int lastRow) {
    }

    @Override
    protected void paintComponent(final Graphics g) {
        super.paintComponent(g);
        final Graphics2D graphics = (Graphics2D) g.create();
        graphics.setRenderingHint(KEY_ANTIALIASING, VALUE_ANTIALIAS_ON);
        graphics.setRenderingHint(KEY_INTERPOLATION, VALUE_INTERPOLATION_NEAREST_NEIGHBOR);

        // Paint the environment layers bottom-to-top, skipping any that are hidden. Only the cells in the clip are
        // drawn, so a large scene costs no more to repaint than the part on screen.
        final CellRange visible = visibleCells(graphics.getClipBounds());
        for (final LevelSceneLayer layer : tab.getLayers()) {
            if (!layer.isVisible()) {
                continue;
            }
            final Tile[][] tiles = layer.getTiles();
            for (int row = visible.firstRow(); row <= visible.lastRow(); row++) {
                for (int col = visible.firstColumn(); col <= visible.lastColumn(); col++) {
                    drawTile(graphics, tiles[row][col], col * TILE_SIZE, row * TILE_SIZE);
                }
            }
            if (layer.getType() == NON_PLAYABLE_CHARACTERS) {
                drawObjects(graphics, layer.getObjectPlacements());
                drawEnemies(graphics, layer.getEnemyPlacements(), tab, enemyImages);
            }
        }

        // Grid lines
        graphics.setColor(new Color(0, 0, 0, 40));
        graphics.setStroke(new BasicStroke(1f));
        final int top = visible.firstRow() * TILE_SIZE;
        final int bottom = (visible.lastRow() + 1) * TILE_SIZE;
        final int left = visible.firstColumn() * TILE_SIZE;
        final int right = (visible.lastColumn() + 1) * TILE_SIZE;
        for (int col = visible.firstColumn(); col <= visible.lastColumn() + 1; col++) {
            graphics.drawLine(col * TILE_SIZE, top, col * TILE_SIZE, bottom);
        }
        for (int row = visible.firstRow(); row <= visible.lastRow() + 1; row++) {
            graphics.drawLine(left, row * TILE_SIZE, right, row * TILE_SIZE);
        }

        drawPortals(graphics);
        drawPlatformBehaviours(graphics);
        drawSpawnPoint(graphics);
        drawRenderingStarter(graphics);
        drawViewportTop(graphics);
        drawMovingArea(graphics);
        drawLevelCompletionCard(graphics);
        if (isNpcLayerVisible()) {
            drawSelectedEnemy(graphics, tab);
            drawSelectedObject(graphics);
        }
        if (hoveredCell != null) {
            placementPreview.paint(graphics, hoveredCell, hoveredEnemyPixel);
        }
        blockerFlash.paint(graphics);

        graphics.dispose();
    }

    /** Draws each placed object, as one image, over the cells it covers. */
    private void drawObjects(final Graphics2D graphics, final List<ObjectPlacement> placements) {
        final Rectangle clip = graphics.getClipBounds();
        for (final ObjectPlacement placement : placements) {
            tab.findObjectStampOf(placement).ifPresent(stamp -> {
                final Rectangle box = pixelBox(stamp.cellsOf(placement).toPixelArea());
                if (clip == null || clip.intersects(box)) {
                    graphics.drawImage(objectImages.of(stamp), box.x, box.y, box.width, box.height, null);
                }
            });
        }
    }

    /** Outlines each wooden platform that has a behavior, in the behavior's color. Hidden with the NPC layer. */
    private void drawPlatformBehaviours(final Graphics2D graphics) {
        if (!isNpcLayerVisible()) {
            return;
        }
        for (final ObjectPlacement placement : tab.findObjectPlacements()) {
            if (placement.behaviour() != null) {
                tab.objectBoundsOf(placement).ifPresent(bounds -> drawBorder(
                    graphics,
                    WOODEN_PLATFORM_BEHAVIOUR.getColour(),
                    pixelBox(bounds)
                ));
            }
        }
    }

    private void drawSelectedObject(final Graphics2D graphics) {
        final ObjectPlacement selected = tab.getSelectedObjectPlacement();
        if (selected != null) {
            tab.objectBoundsOf(selected).ifPresent(bounds -> drawBorder(graphics, SELECTED_ENEMY, pixelBox(bounds)));
        }
    }

    private void drawSpawnPoint(final Graphics2D graphics) {
        drawSpawnPoint(graphics, MARIO_SPAWN_POINT, tab.getSpawnPoint());
        drawSpawnPoint(graphics, TOAD_SPAWN_POINT, tab.getToadSpawnPoint());
    }

    private void drawSpawnPoint(
        final Graphics2D graphics,
        final VirtualObjectType type,
        final Coordinates upperCell
    ) {
        if (!isNpcLayerVisible() || upperCell == null) {
            return;
        }
        final Rectangle box = cellBox(upperCell, type);
        spawnPointSprite.draw(type, graphics, box);
        drawBorder(graphics, type.getColour(), box);
    }

    private void drawRenderingStarter(final Graphics2D graphics) {
        final Coordinates cell = tab.getRenderingStarter();
        if (isNpcLayerVisible() && cell != null) {
            drawBorder(graphics, RENDERING_STARTER.getColour(), cellBox(cell, RENDERING_STARTER));
        }
    }

    /** Outlines the viewport top's cell and marks the view's top edge across the whole scene. */
    private void drawViewportTop(final Graphics2D graphics) {
        final Coordinates cell = tab.getViewportTop();
        if (!isNpcLayerVisible() || cell == null) {
            return;
        }
        final int topEdge = cell.y() * TILE_SIZE;
        graphics.setColor(VIEWPORT_TOP.getColour());
        graphics.setStroke(new BasicStroke(2f));
        graphics.drawLine(0, topEdge, tab.getLevelSceneDimensions().columns() * TILE_SIZE, topEdge);
        drawBorder(graphics, VIEWPORT_TOP.getColour(), cellBox(cell, VIEWPORT_TOP));
    }

    /**
     * Outlines the moving area, dashed, and marks the corners picked in the moving area window while it is open, each
     * as a filled cell.
     */
    private void drawMovingArea(final Graphics2D graphics) {
        final MovingArea area = tab.getMovingArea();
        if (area != null && tab.getCellPicker() == null) {
            graphics.setColor(MOVING_AREA_COLOUR);
            graphics.setStroke(new BasicStroke(
                4f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[] {12f, 8f}, 0f
            ));
            graphics.drawRect(
                area.getUpperLeft().x() * TILE_SIZE + 2,
                area.getUpperLeft().y() * TILE_SIZE + 2,
                area.columns() * TILE_SIZE - 4,
                area.rows() * TILE_SIZE - 4
            );
        }
        graphics.setColor(MOVING_AREA_CORNER_COLOUR);
        for (final Coordinates corner : tab.getPickedCorners()) {
            graphics.fillRect(corner.x() * TILE_SIZE, corner.y() * TILE_SIZE, TILE_SIZE, TILE_SIZE);
        }
    }

    private void drawLevelCompletionCard(final Graphics2D graphics) {
        if (isNpcLayerVisible() && tab.hasLevelCompletionCard()) {
            drawBorder(
                graphics,
                LEVEL_COMPLETION_CARD.getColour(),
                cellBox(tab.getLevelCompletionCard(), LEVEL_COMPLETION_CARD)
            );
        }
    }

    private Rectangle cellBox(final Coordinates topLeft, final VirtualObjectType type) {
        return new Rectangle(
            topLeft.x() * TILE_SIZE,
            topLeft.y() * TILE_SIZE,
            type.getColumns() * TILE_SIZE,
            type.getRows() * TILE_SIZE
        );
    }

    /**
     * Outlines every portal over all of its cells, above every layer's tiles. Portals belong to the NPC layer,
     * so they are hidden along with it.
     */
    private void drawPortals(final Graphics2D graphics) {
        if (!isNpcLayerVisible() || tab.getPortals() == null) {
            return;
        }
        graphics.setStroke(new BasicStroke(4f));
        graphics.setFont(PORTAL_LABEL_FONT);
        for (final Portal portal : tab.getPortals()) {
            if (portal.getVirtualObjectType() == null) {
                continue;
            }
            final Color colour = portal.getVirtualObjectType().getColour();
            graphics.setColor(colour);
            graphics.drawRect(
                portal.getCoordinates().x() * TILE_SIZE + 2,
                portal.getTopRow() * TILE_SIZE + 2,
                portal.getColumns() * TILE_SIZE - 4,
                portal.getRows() * TILE_SIZE - 4
            );
            if (portal.getType() != null) {
                drawPortalLabel(graphics, portal, colour);
            }
        }
    }

    private void drawPortalLabel(
        final Graphics2D graphics,
        final Portal portal,
        final Color colour
    ) {
        final String text = portal.getType().getShortLabel();
        final Rectangle area = new Rectangle(
            portal.getCoordinates().x() * TILE_SIZE,
            portal.getTopRow() * TILE_SIZE,
            portal.getColumns() * TILE_SIZE,
            portal.getRows() * TILE_SIZE
        );
        final Point baseline = centredBaseline(graphics.getFontMetrics(), text, area);
        graphics.setColor(BLACK);
        graphics.drawString(text, baseline.x + 1, baseline.y + 1);
        graphics.setColor(colour);
        graphics.drawString(text, baseline.x, baseline.y);
    }

    private boolean isNpcLayerVisible() {
        return tab.getLayers().stream()
            .anyMatch(layer -> layer.getType() == NON_PLAYABLE_CHARACTERS && layer.isVisible());
    }
}
