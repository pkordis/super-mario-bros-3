<!-- Dev-Toolbox / Tool catalogue -->
### level/export_toad_house_message.py

Exports Toad's message board (136 x 64) and one 8 x 8 PNG per letter of his standard message, from the game's own
data. It loads the standard Toad House layout (`TOADL`, tileset 7) with the game's loader to learn the palette of the
tiles the box covers, then draws the box's patterns (`TDiagBox_R1`-`R3`) and the message's characters
(`ToadMsg_Standard`) with the BG pages `export_level.py` uses. It checks that the English annotation's spaces match the
blank pattern, and that the box's inside has one palette. Assembles the ROM as `level/export_level.py` does.

```
python level/export_toad_house_message.py --resources ../src/main/resources
python level/export_toad_house_message.py --resources ../captures/output/toad --preview preview.png   # also the board with the whole message, x4
```

Writes `<resources>/sprites/npc/toad/message_board.png` and `<resources>/font/dialog/<name>.png` (`lower_a`,
`upper_p`, `period`, `space`, ...). The board has palette index 0 transparent; the letters are opaque black ink on
transparent paper, a font for use anywhere. See `kb/toad-house.md`, "Toad's message".
