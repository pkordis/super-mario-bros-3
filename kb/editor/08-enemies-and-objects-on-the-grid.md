<!-- Game editor — Knowledge Base -->
## 8. Enemies and objects on the grid (SMB3-83, SMB3-84)

Since SMB3-84 an enemy is not stamped into the NPC layer as part tiles. It is an **enemy placement** in the NPC
layer's own list (section 9). Interactive objects are still tiles of the Interactive Objects layer.

### Removing an enemy

- **A right click inside an enemy's box removes that enemy** (`LevelSceneEditorTab.eraseAt` -> `removeEnemyAt`, NPC
  layer only, after the virtual objects). The box is the stamp's whole grid, empty parts included, around the
  placement's pixel (`EnemyCapabilities.boundsOf`). Where boxes overlap, the topmost (last placed) goes first.
- A right click away from any enemy clears the NPC layer cell under it, as for any layer. Removing the selected enemy
  drops the selection.
- Before SMB3-84 the enemy was resolved back from its part tiles (`findPlacementHolding`, shared-part ties, orphan
  parts). All of that went with the part tiles.
### Hover preview

`PlacementPreview`, owned by `LevelSceneEditorGrid`. While a palette item is selected, the item is drawn at 50%
alpha (`AlphaComposite.SRC_OVER`) on the cell under the pointer, exactly where a left click would place it:

| Selected | Shown | Layer |
|---|---|---|
| Tile | the tile on the cell | only one it `isPaintableOn` |
| Enemy | the assembled stamp (`EnemyImages`, one image per stamp), on the pixel a click would place it (section 9) | NPC |
| Spawn point | the sprite and green border on the cell and the one above; nothing on the top row | NPC |
| Portal | the type's border (red for a pipe portal, magenta for a warp portal), the cell as its lower-left one (top row `y - rows + 1`) | NPC |
| Card, rendering starter | the yellow / blue border on the cell | NPC |

- Nothing shows outside the scene, while the active layer is hidden, or once the pointer has left the grid
  (`mouseExited`). It is painted after the virtual objects and clipped to the scene.
- **Repaints:** `refreshPreview()` repaints the union of the area last painted and the new one, only. It runs when
  the hovered cell changes, or with an enemy armed the pixel it would go on (`mouseMoved`, `mouseDragged`,
  `mousePressed`), when the selection changes
  (`PaletteSelectionService.addSelectionListener`, registered by the tab in `init` and removed in `onClose`), and when
  the active layer changes (`LevelSceneEditorTab.setActiveLayer`). Moving inside one cell repaints nothing.

### Overlapping objects are refused

- **Objects:** enemies, by their rendering starter part only (`EnemyCapabilities.renderingStarterBoundsOf`: the
  16 x 16 px box at the placement's pixel), on the NPC layer; and interactive objects
  (`TileType.isInteractiveObject`: `OBJECT_INTERACTIVE_SINGLE` / `_PART`), one cell each, on the Interactive Objects
  layer. A multi-tiled level object will block with its whole footprint once it can be placed. An enemy's other parts
  block nothing and may overlap other enemies and tiles; selecting, removing and the selection border still use the
  enemy's whole box (`boundsOf`).
- **The rule:** anything placed on one of those two layers is refused when its box overlaps an object of that layer
  by at least one level pixel (`PixelAreaCapabilities.refusesOverlap`, on `PixelArea`s). That covers an enemy
  placed on a cell or a pixel (its rendering starter), a tile painted on either layer (its cell), and a nudge of the
  selected enemy (section 9), which ignores the enemy being moved. Boxes that only touch do not overlap. To replace
  an object, remove it first with a right click.
- **Not objects:** Air, the decoration layers and Static Environment still overwrite. Virtual objects keep their own
  rules (one per scene, `PortalPlacementRules`).
- **Feedback** (`BlockerFlash`): a 4 px border of black and yellow diagonal stripes (a `TexturePaint`, 4 px stripes)
  just inside each blocker's box (an enemy's rendering starter, also when a stamp rule such as the Goomba pipe's
  refuses it), painted last. On for 250 ms, off for 250 ms, for 2 seconds, driven by a
  `javax.swing.Timer`; the blink state is read off the clock, so it stays exact whatever the timer's lag. A new
  refusal adds its blockers and restarts the 2 seconds.
- **Gestures:** `mousePressed` starts a gesture, and so does every nudge key. Within it, each blocker blinks at most
  once, and an object placed during the gesture (`LevelSceneEditorGrid.notePlacement`) never blinks: dragging an
  enemy across the grid is refused where it would overlap the copies just placed, without flashing them.
- **Shared with the world map (SMB3-104):** `BlockerFlash`, `EnemyImages` and the drawing of placed enemies and of
  the selected one's border (`EnemyPlacementDrawing`) are used by `WorldMapEditorGrid` too; both grids are an
  `EnemyPlacementGrid` (`refusePlacement`, `notePlacement`, `repaint`). On a map only NPCs block NPCs. The hover
  preview (`PlacementPreview`) stays level scene only; the map grid draws its armed NPC or tile itself
  (`kb/world-map-editor.md`, section 12).
