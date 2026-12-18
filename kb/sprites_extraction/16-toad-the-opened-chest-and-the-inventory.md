<!-- Sprite Extraction - Knowledge Base -->
## 16. Toad, the opened chest and the inventory panel (SMB3-121)

| Output | How | What it is |
|---|---|---|
| `sprites/npc/toad/standing.png` | `image/extract_chr_sprite.py --bank 5 --first-pattern 80 --layout "B9 BB / BD BF" --colours 0F 36 16` | Toad, 16 x 32, facing left |
| `sprites/object/chest/opened_top.png` | `level/export_toad_house_chest.py` | the opened chest's upper row, 32 x 16, opaque |
| `hud/inventory_base.png` | `image/compose_inventory_panel.py` | the open inventory panel, 240 x 48 |
| Super Mushroom picture (imported) | `image/extract_chr_sprite.py --bank 5 --first-pattern 80 --layout "85 85h" --colours 30 16 0F` | the inventory item, 16 x 16 |
| Fire Flower picture (imported, SMB3-123) | `image/extract_chr_sprite.py --bank 5 --first-pattern 80 --layout "87 87h" --colours 30 2A 0F` | the inventory item, 16 x 16 |
| Super Leaf picture (imported, SMB3-123) | `image/extract_chr_sprite.py --bank 5 --first-pattern 80 --layout "9D 9F" --colours 30 2A 0F` | the inventory item, 16 x 16 |

- **Toad:** `ObjP34` (prg002) gives patterns `  /  `, in the ``-`` window that his object
  options set to bank 5 (`OPTS_SETPT5 | `). The colours are sprite palette 2 of `PalSet_Toad`'s first object row
  (prg027): `  `, black, salmon and red.
- **The chest:** the open tiles ``/`` of the Toad House tileset, drawn by the level exporter so they come with
  the scene's own banks and palette.
- **The panel:** status bar banks as in section 9, index 3 salmon `` as the open panel has it. See
  `kb/inventory.md`, section 4.
- **The item pictures:** the highlight sprites `InvItem_Hilite_Layout` (prg026), bank 5 (`SpriteMTCHR_1800`),
  sprite palette 3 of the map: index 1 white ``, index 2 the item's `InvItem_Pal` colour, index 3 black ``. They
  are not resources: import each with Map > Import Item from PNG... (`kb/inventory.md`, section 5), which stores it in
  the database and onboards the item.
