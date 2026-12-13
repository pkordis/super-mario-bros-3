<!-- Game editor — Knowledge Base -->
## 5. Clear Level Scene

Empties every layer and removes the spawn point, the rendering starter, the card and the portals
(`LevelSceneEditorTab.clearScene`). The scene keeps its id, title, description, music, scroll mode and camera
timeline, size and tracking, so saving
afterwards overwrites the stored scene. `newScene` still resets both content and identity. Before SMB3-72 Clear also
dropped the id, so saving created a second scene.

### Browse window

Level > Scene > Browse Scenes... and Map > Browse Maps... open the same `component.browse.BrowseWindow<T>` (modal,
"Browse Scenes" / "Browse Maps"): a table of ID, Title, Description and Dimensions, pages of 25 newest first with Load
More while the last page was full, a preview of the selected entry, Open (opens or focuses its tab and closes the
window) and Delete (after a confirmation). A double click on a title or description edits it and saves the entry.

- **`BrowseCatalog<T>`** says what is listed and what the buttons do: `getEntryName()` ("Scene", "Map", used in the
  titles), `findPage`, `open`, `delete`, `save`, `describeSize` and `createPreviewPanel()` (a new
  `BrowsePreviewPanel<T>` per window). `level.browse.LevelSceneCatalog` goes through `LevelSceneService` and
  `LevelSceneTabs` with `LevelScenePreviewPanel`; `map.browse.WorldMapCatalog` through `WorldMapService` and
  `WorldMapTabs` with `WorldMapPreviewPanel`.
- **Entries** are `model.game.TitledEntry` (id, title, description), which `LevelScene` and `WorldMap` implement
  through their Lombok accessors.
- The column indexes and labels of the editable fields are the game enum `component.browse.core.BrowseTableOwner.Field`
  (`LevelScenesTableOwner.Field` in `level.browse.core` until SMB3-100).
