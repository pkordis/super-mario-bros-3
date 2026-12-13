<!-- Level Completion -->
## Assets

`src/main/resources/sprites/object/card/level_completion/{mushroom,flower,star}.png`, one 16 × 16 PNG per face. They
are the in-level card, used by the runtime card (SMB3-44). The editor does not draw them.

`src/main/resources/sprites/object/card/spin_away/{mushroom,flower,star}/frame_{0,1,2}.png` are the white pictures of
the collected card spinning away (SMB3-64): face-on, narrow and edge-on for each face.

`src/main/resources/hud/card/{mushroom,flower,star}.png` are the status-bar cards (SMB3-43), different art: see
`kb/sprites_extraction.md` §9 for how they were extracted. `LevelCompletionCardType` carries both paths per card.
