<!-- Sprite Extraction — Knowledge Base -->
## 13. The Boomerang Brother and the boomerang (SMB3-113)

Both come from `chr078` (`PatTable_BankSel+4 = $4E`, the window for patterns `$80`-`$BF`), extracted with
`dev-toolbox/image/extract_chr_sprite.py` (Mesen colours, `kb/dev-toolbox.md`). An 8x16 sprite of pattern P is tile
`(P & $FE) - $80` over `(P | 1) - $80`.

| Output | Layout (`ObjP82`, prg004) | Colours (indices 1, 2, 3) |
|---|---|---|
| `sprites/enemy/brother/boomerang/green/boomerang_brother_walk_1.png` | `B1 B3 / B5 B7` | `$0F $30 $2A`: black, white (255, 255, 255, section 18), (92, 228, 48) |
| `.../walk_2.png` | `B1 B3 / A5 A7` | same |
| `.../throw_1.png` | `BD BF / B5 B7` | same |
| `.../throw_2.png` | `BD BF / A5 A7` | same |
| `sprites/enemy/brother/boomerang/blue/...` | the same four | `$0F $30 $21`: black, white, (100, 176, 255) |
| `sprites/projectile/boomerang/boomerang_1.png` | `89 8B` | `$0F $30 $16`: black, white, (181, 49, 32) |
| `sprites/projectile/boomerang/boomerang_2.png` | `8D 8F` | same |

- The brother: four 8x16 sprites per frame (upper left, upper right / lower left, lower right), 16 x 32 and facing
  left. The art fills only its top 24 rows; the game draws it 8 px below the object's Y, so the PNGs are 16 x 32 with
  the art pasted 8 rows down (`--canvas 16x32 --at 0,8`): the figure stands on the quad's bottom edge.
- The colours: sprite palette 2 of the levels' first object palette row (`PalSet_Plains` and the other land sets,
  prg027) for green; the airship set's palette 2 (`PalSet_Airship`) replaces the green with `$21` for blue. The
  boomerang uses sprite palette 1.
- The boomerang's two pictures are drawn by the code turned half round or mirrored (`kb/throwing-brothers.md`,
  "The boomerang"); the PNGs are stored as they are.
