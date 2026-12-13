<!-- Game editor — Knowledge Base -->
## 10. Known gaps

- An enemy part shown in the Tiles palette (parts are added there when an enemy is created in the session) keeps
  its old thumbnail after its pixels are cleared, until the editor restarts.
- Test Level Scene can start a second tester session while one runs, by switching back to a level scene tab; the
  editor then holds two tester tabs' worth of state (`LevelSceneTabs` keeps only the last tester tab).
- Growing a scene leaves the new Air cells empty; it does not extend an imported scene's sky.
- A right-button drag probably paints instead of erasing: `MouseEvent.getButton()` is normally `NOBUTTON` during a
  drag (`SwingUtilities.isRightMouseButton(e)` would fix it). A right click only erases while a palette item is
  selected (`handle` returns early). Both noted on SMB3-83, not verified at runtime.
