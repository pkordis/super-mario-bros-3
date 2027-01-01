<!-- Sprite Extraction - Knowledge Base -->
## 24. The Hammer Brother, the hammer and the treasure box (SMB3-142)

All three extracted with `dev-toolbox/image/extract_chr_sprite.py` (Mesen colors, section 18).

| Output | Bank, first pattern | Layout | Colors (indices 1, 2, 3) |
|---|---|---|---|
| `sprites/enemy/brother/hammer/normal/0/hammer_brother_walk_1.png` | 78, `80` | `B1 B3 / B5 B7` | `$0F $36 $27` |
| `.../hammer_brother_walk_2.png` | 78, `80` | `B1 B3 / A5 A7` | same |
| `.../hammer_brother_throw_1.png` | 78, `80` | `BD BF / B5 B7` | same |
| `.../hammer_brother_throw_2.png` | 78, `80` | `BD BF / A5 A7` | same |
| `sprites/projectile/hammer/0/hammer_1..8.png` | 78, `80` | see below | `$0F $30 $16` |
| `sprites/object/treasure_box/0/treasure_box.png` | 5, `80` | `AB AD` | `$0F $36 $27` |

- **The brother** shares the Boomerang Brother's patterns (`ObjP81` = `ObjP82`, prg004) and his canvas (`--canvas 16x32
  --at 0,8`, section 13); only the palette differs: `OA1_PAL3`, sprite palette 3 of the levels' first object row
  (`PalSet_Plains` and the other land sets, prg027), `$0F $36 $27`. Not yet checked against a capture of the game.
- **The hammer** is two 8x16 sprites side by side (`SObj_Draw16x16`, prg007). Frame f (0 to 7) is `Hammer_Patterns[f]`
  on the left and `Hammer_Patterns[f + 4]` on the right, both with `Hammer_Attributes[f]` (prg007:4846). Moving left,
  the game flips the attributes and shifts the frame by 4, which is the same picture mirrored as a whole, so only the
  eight pictures for the right are stored: `A1 A3`, `A3h A1h`, `B9h AFh`, `B9hv AFhv`, `A3hv A1hv`, `A1v A3v`,
  `AFv B9v`, `AF B9`. Sprite palette 1.
- **The treasure box** is `ObjP52` frame 0 (prg003), pattern bank 5 (`OPTS_SETPT5 | $05`), `OA1_PAL3`.
