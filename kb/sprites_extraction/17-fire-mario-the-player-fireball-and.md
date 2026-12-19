<!-- Sprite Extraction - Knowledge Base -->
## 17. Fire Mario, the player fireball and the Fire Flower (SMB3-124)

All written by `dev-toolbox/image/generate_fire_suit_sprites.py` (run from `dev-toolbox`, no arguments).

| Files | Source |
|---|---|
| `sprites/player/mario/level/fire/*.png` (every frame `normal` has, but `growing.png` and the sheet) | Super Mario's frames recoloured: the fire palette is `$27 $36 $16` instead of `$16 $36 $0F` (`PowerUp_Palettes`, prg008), so red (181, 49, 32) becomes orange (234, 158, 34) and black becomes red; the peach stays. |
| `level/fire/throw_ground_1..3.png` | Player frames `$10`, `$11`, `$0E` (`Player_FireOnGround`, prg008), CHR bank 84 (root page `$54` + page 0), patterns `09 2F - 1D 1F -`, `2D 2F - 39 3B -`, `2D 2F - 19 1B -`, rendered like `extract_player_frame.py` (24 x 32, facing left), then recoloured. `$0E` is not the project's `still.png`: its top-left sprite is `$2D`, the raised arm. |
| `level/fire/throw_air_1..3.png` | Player frames `$36`, `$35`, `$34` (`Player_FireInAir`), bank 87 (page 3), patterns `29 2B - 01 03 3F`, `29 2B - 09 0B 25`, `29 2B - 0D 0F 27`. Numbered in the order they are shown. |
| `sprites/player/mario/map/fire/frame_0..1.png`, `map/icon/fire.png` | The map's Super frames and intro icon recoloured the same way (`InitPals_Per_MapPUp` entry 2 is the same `$27 $36 $16`). |
| `sprites/projectile/player_fireball/fireball_1..2.png` | Copies of the piranha fireball's `$65` / `$67`: the player fireball uses the same patterns, flips and sprite palette 1 (`PlayerFireball_Pats`, `PlayerFireball_FlipBits`, prg007). |
| `sprites/projectile/player_fireball/poof/poof_1..4.png` | `Fireball_PoofPattern` `$45 $41 $43 $47` (bank 4): the pattern on the left and the same pattern flipped both ways on the right, 16 x 16, in sprite palette 1 (`$0F $30 $16`) with the fireball's white (255, 255, 255). |
| `sprites/reward/flower/fire_flower.png` | `ObjP19` `$53 $53`, drawn mirrored (`Object_ShakeAndDrawMirrored`), sprite palette 2 (`OA1_PAL2`; Plains' first sprite row gives `$0F $30 $2A`: black, white, green). |

The Fire Flower's colours come from the palette table alone; they were not checked against a capture.
