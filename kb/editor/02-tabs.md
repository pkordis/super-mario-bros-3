<!-- Game editor — Knowledge Base -->
## 2. Tabs

- `EditorTabSystem` holds any `BaseEditorTab`. A tab gives its `resolveTitle()` and may override `onClose()`.
  - `addTab` installs the close button and selects the tab; `updateTitle(tab)` (via `tab.updateTabTitle()`) rewrites
    both the tab title and the label beside the close button.
  - `getActiveTab()` / `getActiveTab(Class)` return `Optional`; `getTabs(Class)` lists the tabs of one kind.
  - Closing (`closeTabAt`, also the close button) removes the tab first, then calls `onClose()`.
  - Removing the active tab always fires the change listeners (`removeTabAt` override). Plain `JTabbedPane` does not
    when the next tab slides into the same index, which would leave menus showing the closed tab's state.
- `level.tab.LevelSceneTabs` is the level scene view of the tabs:
  - `getActiveTab()` is the active `LevelSceneEditorTab` or `null` (tester tab, no tab); `hasActiveTab()`.
  - Tracking: a tab holding a stored scene is tracked by scene id, so `open(LevelScene)` focuses it instead of opening
    a second one. `SaveLevelSceneWindow` tracks a tab once its scene is saved. New and imported scenes
    (`openNew`, `openUnsaved`) stay untracked until then. `LevelSceneEditorTab.onClose()` calls `forget`.
  - The tester tab: `GameEngineTesterTab` (title "Level Scene Tester") stops its `TesterSession` in
    `onClose()`; `addTesterTab` / `removeTesterTab`.
  - `addActiveTabListener` and `enableOnlyWhileActive(component)` are how level scene menus and palettes follow the
    active tab.
- `map.tab.WorldMapTabs` is the same for world map tabs (`WorldMapEditorTab`, `kb/world-map-editor.md`).

### Startup (SMB3-99)

Each editor that reopens something is an `EditorStartup` bean: `findLastEdited()` gives an optional `LastEdited`:
when the item was last saved (`updatedAt`) and a way to open it in a tab. `LastEditedReopener.reopen()` opens
every one, in bean order, then selects the tab of the one saved last; on a tie the first wins. The order is
`@Order(1)` `LevelSceneTabs` (the last edited scene), `@Order(2)` `WorldMapTabs` (the last edited map). With only one
stored, that one opens and is selected; with none, nothing opens. `LevelSceneTabs.open` and `WorldMapTabs.open`
return the tab they focused or opened for this.
