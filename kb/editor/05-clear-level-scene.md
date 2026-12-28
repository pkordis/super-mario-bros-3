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
window), Copy (level scenes only, see Copy below) and Delete (after a confirmation). A double click on a title or description edits it and saves the entry.

- **`BrowseCatalog<T>`** says what is listed and what the buttons do: `getEntryName()` ("Scene", "Map", used in the
  titles), `findPage`, `open`, `delete`, `save`, `describeSize` and `createPreviewPanel()` (a new
  `BrowsePreviewPanel<T>` per window). `level.browse.LevelSceneCatalog` goes through `LevelSceneService` and
  `LevelSceneTabs` with `LevelScenePreviewPanel`; `map.browse.WorldMapCatalog` through `WorldMapService` and
  `WorldMapTabs` with `WorldMapPreviewPanel`.
- **Entries** are `model.game.TitledEntry` (id, title, description), which `LevelScene` and `WorldMap` implement
  through their Lombok accessors.
- The column indexes and labels of the editable fields are the game enum `component.browse.core.BrowseTableOwner.Field`
  (`LevelScenesTableOwner.Field` in `level.browse.core` until SMB3-100).

### Copy (SMB3-134)

Browse Scenes has a **Copy** button between Delete and Open; Browse Maps does not. ButtonsBar holds it hidden, and
BrowseWindow shows it only for a component.browse.CopyableCatalog (a BrowseCatalog with copy(entry)), which
LevelSceneCatalog is and WorldMapCatalog is not. Like Open and Delete it is enabled only while a row is selected.

- **Order:** the browse window closes first, then the catalog copies, so the modal Save Scene window does not open
  over the browser.
- **The copy** (LevelSceneCatalog.copy): a tab built from the stored scene by LevelSceneEditorTabFactory.fromScene,
  as Open builds one (its own tile arrays and placement lists), then changed: no scene id (the first save gives it a
  new one, as for an imported scene), the title <title> - Copy yyyy-MM-dd HH:mm:ss (local time; a blank title reads
  "Untitled Scene"), no portals at all (pipe, door and warp), and a Toad House becomes DEFAULT (there is one Toad
  House; a fortress stays a fortress). Everything else is kept.
- **Then:** LevelSceneTabs.openUnsaved(tab) (active, untracked), and SaveLevelSceneWindow.launch on it, owned by
  the editor window. The Save Scene window is unchanged: Save stores the copy and tracks the tab; Cancel or closing
  it leaves the unsaved tab open (save later with Ctrl+S; closing the tab loses it, as for an import).
- **Made from the stored scene**, so unsaved edits in an open tab of the original are not in the copy, and that tab is
  left alone.
- **Without portals:** pipes and doors are plain tiles until new portals are placed and linked. A warp note block
  keeps its tile but has no portal, so at runtime it restarts the level (kb/portals.md, "Runtime: warp trips"); painting
  the block again creates one. World map Levels keep pointing at the original.
- **Tests:** BrowseWindowTest (the button's presence, enabling, closing before the copy), LevelSceneCatalogCopyTest
  (no id, title suffix, no portals, Toad House to plain, fortress kept, original untouched, unsaved tab then Save
  window).