<!-- Game editor — Knowledge Base -->
## 3. Menus

```
File                                 rebuilt on every active-tab change
  Save Level Scene      Ctrl+S       only while a level scene tab is active
  Save Map              Ctrl+S       only while a world map tab is active
  ---
  Settings...
  ---
  Exit
Tiles
  Handle Unresolved...                every stored tile without a type, in the review window (SMB3-79)
Level
  Scene >
    New Level Scene...  Ctrl+N
    Browse Scenes...
    Import from PNG...  Ctrl+I
    ---
    Clear Level Scene   Ctrl+Shift+C   disabled without an active level scene tab
    Set Size...                        disabled without an active level scene tab
    ---
    Active Layer >                     disabled without an active level scene tab
    Layer Visibility >                 disabled without an active level scene tab
    ---
    Test Level Scene    F9             disabled without an active level scene tab; also the toolbar's Run Level
  Objects >
    Edit Interactive > Single Tiled...
    ---
    Enemies > Create from Image...
    ---
    Create Custom...
    ---
    Pipe Portal Linkage
Map
  New Map...            Ctrl+Alt+N
  Browse Maps...
  Import from PNG...    Ctrl+Alt+I
  ---
  Clear Map             Ctrl+Alt+Shift+C   disabled without an active world map tab
  Set Size...                              disabled without an active world map tab
  ---
  Active Layer >                     disabled without an active world map tab
  Layer Visibility >                 disabled without an active world map tab
  ---
  NPCs > Create from Image...
  Levels...                          disabled without an active world map tab
  ---
  Test World Map        Ctrl+Alt+F9  disabled without an active world map tab; also the toolbar's Run Map (F9)
```

- **Rule:** only what the active tab can use is available. File *hides* items that do not apply; Level > Scene
  *disables* them. That is why their click handlers no longer check for a missing tab.
- **File contributions:** an editor adds File items with a `FileMenuContribution` bean (`appliesTo(activeTab)`,
  `getItems()`); `FileMenu` gets them all injected. The level scene one is `LevelSceneFileMenuContribution`
  (Save Level Scene), the world map one `WorldMapFileMenuContribution` (Save Map). The menu is rebuilt on each active-tab change rather than when it opens, so `Ctrl+S` is only
  bound while Save is in the menu.
- **Plugging in another editor** (e.g. world maps): a `BaseEditorTab` subclass, a `FileMenuContribution` for its
  File items, its own root menu in `EditorMenuBar`, a `TestRunTarget` if its tabs can be run (see the toolbar
  below), and an `EditorStartup` if it reopens anything at start.

### Save Scene window (SMB3-116)

File > Save Level Scene opens `level.menu.file.SaveLevelSceneWindow` (modal, "Save Scene"): ID (read-only), Title
(required), Description, Background music, Scroll mode (required), Camera timeline, Vertical scroll and Scene type.

- **Vertical scroll:** a combo of every `VerticalScrollMode`, in `inEditorOrder()` (Free first), shown by `label`,
  stored as `LevelScene.verticalScrollMode` (the record, the converter, the normalizer, the tab and
  `LevelSceneEditorTabFactory` carry it; a record without it, a new scene and an import are `FREE`). See
  `kb/camera.md`, "Vertical scroll modes". Tested in `ScrollModeStorageTest`.

- **Scroll mode:** a combo of every `ScrollMode`, in `inEditorOrder()` (Player driven first), shown by `label`. It opens
  on the tab's mode, which is `PLAYER_DRIVEN` for a new or imported scene.
- **Camera timeline:** a **Load...** button and a status label ("1469 entries, ticks 0 to 1468", or "None"), enabled
  only while `XY_TO_TIME_FUNCTION` is chosen. Load opens a `JFileChooser` limited to `.json` files (no accept-all
  filter). `CameraTimelineReader` reads the file strictly as `{"entries": [{"tick": 0, "x": 0, "y": 239}, ...]}`, the
  format `dev-toolbox/level/export_scroll_mode.py` writes: valid JSON with no duplicate key and nothing after it, no
  other property, every property present, no `null`, whole numbers in `int` range only; then at least one entry, the
  first at tick 0, ticks strictly rising, `x` and `y` not negative. A rejected file
  (`CameraTimelineRejectedException`, whose message names the entry and the rule) is shown in a warning ("Cannot Load
  Camera Timeline") and the current timeline stays. The reader works on a JSON tree rather than binding to
  `CameraTimeline`, so each refusal can say exactly what is wrong.
- **Save:** `XY_TO_TIME_FUNCTION` without a timeline is refused with a warning ("Camera Timeline Required"); any other
  mode saves no timeline, even one loaded earlier. The window's state and rules live in `ScrollModeSelection`, which
  has no Swing and is tested on its own (`ScrollModeSelectionTest`); `SaveLevelSceneWindowTest` checks the widgets
  where there is a display.
- **Storage:** the tab's `scrollMode` and `cameraTimeline` travel like `backgroundMusic`: `LevelSceneEditorTabFactory`
  both ways, `LevelSceneConverter`, `LevelSceneRecordNormalizer`, and `LevelSceneRecord.scrollMode` (default
  `PLAYER_DRIVEN`) / `cameraTimeline` (a list of `CameraTimelineEntryRecord`: `tick`, `x`, `y`, registered in the Mongo
  `PojoCodecProvider`), on the scene document in Mongo and Nitrite. A document without a scroll mode reads
  `PLAYER_DRIVEN`; the timeline is kept only for `XY_TO_TIME_FUNCTION` and is `null` otherwise. `newScene` resets
  both with the music; Clear Level Scene keeps them.

### Toolbar (SMB3-76)

A bar under the menu bar for the items used most, split into sections by intention. `GameEditorWindow` puts
`toolbar.EditorToolBar` (a `JToolBar`, not floatable) at the top of its content panel, `EditorContentPane` below it.

- **Sections:** each is an `EditorToolBarSection` bean (`getOrder()`, `getTools()`). The bar sorts them by order,
  lowest first, and puts a separator between each; there are no captions. Adding a section means adding one bean.
- **Test Run** (`TestRunSection`, order 0) holds `RunButton`, the only section so far. Planned follow-ups: File
  (Save), Scene (New, Browse, Set Size), Layers (an active-layer selector).
- **Run button:** runs the active tab through the first `TestRunTarget` bean that `handles` it, and takes that
  target's label ("Run Level", "Run Map") and a tooltip with the shortcut ("Run Level (F9)"). With no target for the
  active tab (no tab, a tester tab, any other kind) it reads "Run" and is disabled. It follows every
  active-tab change through `EditorTabSystem.addChangeListener`.
- **Run targets:** `TestRunTarget` (`handles(activeTab)`, `getLabel()`, `run(activeTab)`). The level scene one is
  `level.toolbar.LevelSceneTestRunTarget`, which holds what used to be in `TestLevelSceneMenuItem`: it refuses a
  scene without a rendering starter or a spawn point with a warning, otherwise starts a `LevelSceneTesterSession`.
  Level > Scene > Test Level Scene calls the same target. The world map one is map.toolbar.WorldMapTestRunTarget,
  labelled "Run Map" (SMB3-107): it runs the Start tile check (kb/world-map-editor.md, section 13), then starts a
  WorldMapTesterSession on the map as the tab holds it, saved or not. Map > Test World Map (Ctrl+Alt+F9) calls
  the same target. The run itself is in kb/world-map-runtime.md.
- **F9** (`RunButton.SHORTCUT`) is bound on the Run button with `WHEN_IN_FOCUSED_WINDOW`, so it works anywhere in
  the window. Test Level Scene has it as its accelerator too, which shows it in the menu. Swing hands a window-wide
  key to component bindings before menu bar accelerators, so the button takes F9 and the menu item never runs a
  second time; a disabled button does not take it, and the menu item is disabled then as well.
- **Icon:** `src/main/resources/ui/toolbar/run.png`, a 24 x 24 green play triangle on a transparent background,
  read once when the button is built. Edit the PNG to restyle it; Swing greys it out itself while disabled.
