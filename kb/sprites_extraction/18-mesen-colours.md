<!-- Sprite Extraction - Knowledge Base -->
## 18. Mesen colours (SMB3-125)

Every PNG under `src/main/resources` is drawn in Mesen's default NES palette (`NES_PALETTE` in
`dev-toolbox/level/export_level.py`, the same as the level exports), **except white**: Mesen's `$20` / `$30` is
`FFFEFF`, and the project keeps its white as `FFFFFF`. `dev-toolbox/image/nes_colours.py` holds that rule
(`project_rgb`, `rgba`); every image script colours through it.

- **Before SMB3-125** the older PNGs were in FCEUX's default palette (`FCFCFC` white, `D82800` red, `FC9838` orange,
  `FCBCB0` and `FFCCC5` skin, `4CDC48` green, `00E8D8` cyan) or in colours taken from captures, a few units off
  (`FFDCD3`, `F7A414`, `B72913`, near-blacks such as `010000`). 327 of the 394 PNGs held a colour off Mesen's palette.
- **The recolour** (`dev-toolbox/image/mesen_recolour.py --apply`, once): 210 files changed. Each colour was matched
  to the nearest NES colour across both Mesen's and FCEUX's palette and given that colour's Mesen value, so an FCEUX
  colour kept its NES colour (`FCE4A0`, FCEUX `$38`, became `E4E594`, not the closer `$37`). Near-identical colours
  became one. The map Hammer Bro's `E75F13` and `FFA347` became `$17` and `$27` (`994E00`, `EA9E22`), its palette in
  `PalSet_Maps` (prg027, map object palette 2).
- **Left alone:** `ui/` (editor icons) and two contact sheets with a guide background that is no NES colour,
  `sprites/effect/poof/all_poofs.png` and `sprites/player/mario/level/normal/all_marios_normal.png`.
- **Code that compares colours** moved with the files: `StarSpritePalette` (skin `FECCC5`, white `FFFFFF`, green
  `5CE430`, amber `EA9E22`), `KoopaTroopaAnimatorAssetsTest`, `LevelCompletionCardSpinAwayPicturesTest`.
  `ClearedPanelColour` was already in Mesen colours. The tests that hold captured colours of database tiles
  (`ClearedPanelColourTest`, `WorldMapRunTest`) keep them on purpose.
- **Not covered:** the tiles in the database (level scene and world map tiles imported from PNG). Old tiles with other
  colours are put in place of their Mesen twins with Replace With... (`kb/editor.md`, "Replace With").
- `python image/mesen_recolour.py --check` lists any file still off the palette; run it after adding art by hand.
