<!-- Game editor — Knowledge Base -->
## 9. Enemy placements (SMB3-84)

**Shared with the world map (SMB3-104):** placing, selecting, removing and nudging a placement, the overlap and
stamp rule refusals and the status notes live in `ui.editor.component.EnemyPlacementCapabilities`, which the level
scene's `EnemyStampCapabilities` and `WorldMapEditorTab` both implement. Each tab says where its placements are
(`findEnemyPlacements`), when its NPC layer is active, what is off its grid (`isOffTheGrid`) and which grid blinks;
the level scene adds the stamp rules against the static environment (`allowsApplication`, the Goomba pipe below) and
its layer-wide overlap rule (section 8). A map NPC is always placed on the cell and moves a cell at a time
(`kb/world-map-editor.md`, section 12). The Enemies palette and the map NPC palette share `EnemyStampPalettePanel`,
each listing the stamps of its context (`EnemyType.context`).

An enemy is stored as an `EnemyPlacement`: its stamp id and the level pixel where the top-left of its rendering
starter part is (`x`, `y`). Its cell is that pixel divided by 16 (`rendererCell`), and `offsetInCell` is how many
pixels into the cell it sits. There is no snapping and no landing: the author decides where an enemy starts, to the
pixel, and the game spawns it exactly there (`kb/dynamic-entities.md`, "Enemy placements in pixels").

- **Storage:** the NPC layer's `LevelSceneLayer.enemyPlacements`, saved as `LevelSceneLayerData.enemyPlacements`
  (`EnemyPlacementRecord`: `stampId`, `x`, `y`) next to the layer's `tileIds`, in Mongo and Nitrite alike. The
  normalizer keeps the list, an empty one for every layer without enemies. A placement whose stamp is gone or
  unusable is kept in the scene but not drawn, and the game skips it with a warning.
- **Placing:** with an enemy armed, the preview and a left click follow the pointer to the level pixel: the pointer
  sits in the middle of the rendering starter part, so its top-left is the pointer's level pixel minus 8 on each
  axis (`LevelSceneEditorGrid.enemyPixelUnder`, `LevelSceneEditorTab.paintTile(cell, enemyPixel)`). Holding Ctrl
  snaps it to the cell instead: rendering starter on the cell's top-left pixel (`EnemyCapabilities.placedAt`), which
  is where the original game's object data puts enemies. The status bar shows the pixel a click would use. The new
  enemy is selected. Refused over another enemy (section 8), or when its rendering starter would be off the scene.
- **Selecting:** a left press on the NPC layer selects the topmost enemy whose box holds the pressed pixel, or drops
  the selection on an empty pixel; on another layer nothing is selected. The selected enemy gets a cyan 4 px border
  (`LevelSceneEditorGrid.SELECTED_ENEMY`), and the status bar shows its pixel position. Escape drops the selection.
- **Nudging:** with an enemy selected and the grid focused (a press focuses it), the arrow keys move it 1 level pixel,
  4 with Shift (`LevelSceneEditorTab.nudgeSelectedEnemy`). It can cross cells. A nudge is refused when its rendering
  starter would leave the scene, or its rendering starter would overlap another enemy's (which blinks). With nothing selected the
  arrow keys are left to the scroll pane (the key actions are disabled).
- **Drawing:** the NPC layer's tiles are drawn as before, then each enemy as one assembled image at its pixel box
  times `TILE_SCALE` (`EnemyImages` keeps one image per stamp instance; a re-saved stamp is a new instance). Only the
  enemies whose box meets the repainted area are drawn. A Buzzy Beetle right under a solid tile is drawn, and
  previewed, upside down (`kb/dynamic-entities.md`, "Buzzy Beetle"). So is a Piranha Plant or Venus Fire Trap
  whose stamp's top row sits right under a `PIPE_TERMINATION_PART` tile of the static environment: the pixel one above
  the stamp's top, in the rendering starter's column (`CeilingPipeRules`, shared with the game; see
  `kb/dynamic-entities.md`, "Piranha Plant", "Hanging from a ceiling pipe").
- **Scene edits:** a resize moves the enemies down by the rows added at the top (up by the rows removed), like every
  other object, and drops those whose rendering starter falls outside. `findContentCutBy` reports an enemy by its
  rendering starter cell, in the NPC layer's group. Clear Level Scene removes them. Re-routing an imported scene keeps
  them.
- **Existing scenes:** scenes saved before SMB3-84 hold their enemies as `ENEMY_PART` tiles in the NPC layer, which
  no longer spawn anything. `dev-toolbox/db/clear_npc_enemy_tiles.py` backs the scenes up and clears those tiles; the
  enemies are then placed again (`kb/dev-toolbox.md`).
### Editing an enemy

Right click an entry of the Enemies palette for its menu (`EnemyContextMenu`, Edit only, as the Tiles palette has).
Edit opens `EditEnemyWindow`, a modal window showing the enemy's parts magnified 8 times (`EnemyTilesGridPanel`, the
grid the PNG import uses), with two tools picked by radio button:

- **Rendering starter:** a click on a part makes it the one the enemy is anchored by, as in the import.
- **Pixel remover:** works like the tile form's pixel editor (`TileProcessingPanel`): a click makes the sprite pixel
  under the pointer fully transparent (ARGB 0), and with it every pixel of the same colour joined to it up, down,
  left or right (`EnemyTilesGridPanel.removePixelAt`, a flood fill). The area runs on across the part edges, as the
  enemy is one picture. A click on a transparent pixel (alpha 0) does nothing, and a drag no longer clears. The
  window edits copies, one per tile (`EnemyStampEditing.editablePixelsOf`): cells holding the same tile share one, so
  a pixel cleared in one shows in all. Empty parts have nothing to clear.

Cancel discards everything. Save (`EnemyStampEditing.save`):

- Each part whose pixels changed gets them as its tile's `argbData` (`TileService.updateTile`); the imported
  `originalArgbData`, and with it the sha256 the import de-duplicates on, are kept.
- Parts are shared tiles: when another enemy uses a changed part, the author is warned with that enemy's name and
  must confirm (`EnemyWindows.confirmSharedParts`); declined, nothing is saved and the window stays open.
- The stamp is stored again as a new `EnemyStamp` instance with the new rendering starter
  (`EnemyStampService.upsert`), and its palette entry shows and arms the new copy (`EnemyButton.show`). Enemies sharing
  a changed part get their entry redrawn. Every open tab redraws the changed tiles and all enemy images
  (`LevelSceneEditorGrid.invalidateTile`).
- A new rendering starter does not move placed enemies: a placement is the pixel of the rendering starter, so the
  enemy's picture is drawn around the new part from then on. In game the enemy's sprite still starts on that pixel.

### Goomba pipe placement (SMB3-87)

`EnemyType.GOOMBA_PIPE_RIGHT` ("Goomba dispensed by pipe (from left to right)") is the stamp for the invisible Goomba
dispenser (`kb/dynamic-entities.md`, "Goomba pipe"). Its stamp is 2 rows high; the author picks its parts from an
image like any enemy, and in game they are a marker only. It sends its Goombas to the right, whatever the terrain.

- **On the grid, not on a pixel:** `EnemyType.isPlacedOnTheGrid()`. With a Goomba pipe armed, the preview and a click
  snap to the cell under the pointer, as with Ctrl held for other enemies. The dispenser works on its cell, and the
  rules below are about cells, so a pixel offset would mean nothing.
- **Rules** (`EnemyApplicationRules.validateApplication`, implemented by `EnemyStamp`, against the static environment
  tiles). Every other type passes. For a Goomba pipe, with its rendering starter on cell (x, y):
  1. the placement is exactly on the cell (offset 0, 0);
  2. (x - 1, y) or (x + 1, y) is a `PIPE_TERMINATION_PART` tile: the stamp sits beside a pipe's lip, either cell of
     it, on either side;
  3. (x, y) is not a `PIPE_BODY_PART` tile.
  No portal is needed: the pipes Goombas come out of are usually not enterable.
- **Where the Goombas come out:** from the cell left of the rendering starter, which for a pipe opening to the right is
  its lip, as in the original game (the original stores the dispenser on the lip cell itself). The rules also accept
  a stamp left of a lip; there the Goombas come out of the cell further left and walk towards the pipe. A
  left-dispensing type would be needed for pipes opening to the left.
- **Refusal:** nothing is written and the stamp's would-be rendering starter blinks, through the same `BlockerFlash`
  as overlap refusals (section 8), checked before the overlap rule. In one press and drag a box blinks once, so
  dragging over the same refused cell blinks it once. Nudging a placed Goomba pipe is always refused (rule 1), with its
  would-be rendering starter blinking. The blink does not say which rule failed.
- `BlockerFlash` takes pixel boxes and knows nothing of the reason. Since SMB3-83 came first, it was built there and is
  reused here, reached through `LevelSceneEditorGrid.refusePlacement`. Portals keep their modal warning.
- **Renamed during SMB3-87:** the type was first called `GOOMBA_PIPE`, with a rule requiring a vertical portal on
  the lip and a direction read from the pipe body. A stamp saved under the old name needs its `enemyType` updated.
