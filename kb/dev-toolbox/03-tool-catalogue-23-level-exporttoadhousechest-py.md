<!-- Dev-Toolbox / Tool catalogue -->
### level/export_toad_house_chest.py

Exports the opened top of a Toad House chest (32 x 16) by running the game's own loader on the standard Toad House
layout (`TOADL`, tileset 7), setting the first chest's upper tiles to the opened ones and cropping them. Palette index 0 is written transparent. Assembles the
ROM as `level/export_level.py` does.

```
python level/export_toad_house_chest.py --output ../src/main/resources/sprites/object/chest/opened_top.png
python level/export_toad_house_chest.py --output top.png --closed-output closed.png   # also the closed chest
```

See `kb/toad-house.md`, section 2.
