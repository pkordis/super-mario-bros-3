<!-- Sound -->
## Background music per scene

`LevelScene.backgroundMusic` / `LevelSceneRecord.backgroundMusic`, a nullable `MusicTrack`; null is no music, and
every scene saved before SMB3-68 loads as null. Both databases store the enum by name (Mongo's `PojoCodecProvider`,
Nitrite's Jackson mapper), so renaming or removing a `MusicTrack` constant breaks scenes that use it.

- Copied by `LevelSceneConverter` both ways and by `LevelSceneRecordNormalizer` (which rebuilds the record field by
  field on every save, so a field it misses is silently dropped).
- Editor: `LevelSceneEditorTab.backgroundMusic`, set by `LevelSceneEditorTabFactory.fromScene`, copied by
  `fromLevelSceneEditor` (so the tester plays an unsaved choice), cleared by `fromImport` and `resetData`.
- Save dialog: a "Background music:" row with a `BackgroundMusicComboBox` ("None", then the looping `LEVEL_SCENE`
  tracks in enum order: no jingles and no world map songs), labels from `MusicTrackCellRenderer`. A `JComboBox`
  cannot index a null item, so "None"
  shows as the selection but is not highlighted in the open list.
