<!-- Sprite Extraction - Knowledge Base -->
## 16. Toad, the opened chest and the inventory panel (SMB3-121)

| Output | How | What it is |
|---|---|---|
| `sprites/npc/toad/standing.png` | `image/extract_chr_sprite.py --bank 5 --first-pattern 80 --layout "B9 BB / BD BF" --colours 0F 36 16` | Toad, 16 x 32, facing left |
| `sprites/object/chest/opened_top.png` | `level/export_toad_house_chest.py` | the opened chest's upper row, 32 x 16, opaque |
| `hud/inventory_base.png` | `image/compose_inventory_panel.py` | the open inventory panel, 240 x 48 |

- **Toad:** `ObjP34` (prg002) gives patterns `  /  `, in the ``-`` window that his object
  options set to bank 5 (`OPTS_SETPT5 | `). The colours are sprite palette 2 of `PalSet_Toad`'s first object row
  (prg027): `  `, black, salmon and red.
- **The chest:** the open tiles ``/`` of the Toad House tileset, drawn by the level exporter so they come with
  the scene's own banks and palette.
- **The panel:** status bar banks as in section 9, index 3 salmon `` as the open panel has it. See
  `kb/inventory.md`, section 4.
