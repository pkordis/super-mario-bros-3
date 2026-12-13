<!-- World map runtime -->
## 5. Sounds and music

| Sound | When |
|---|---|
| `MOVE_CURSOR` | A step starts. |
| `BLOCK` | A direction is pressed where no step can be taken. |
| `LEVEL_START` | A Level is entered, with the map music stopped. |
| `HAMMER_BRO_MOVEMENT` | Every 16 ticks while the brothers march (section 9). |
| `WORLD_START` | The intro's stars come out (`SND_MAPENTERWORLD`, section 11). |
| `INVENTORY_FLIP` | A cleared panel starts flipping over (section 12). Since SMB3-111; `LEVEL_CLEAR` stood in before. |
| `TANOOKI` | A cleared Toad House or spade panel starts its poof (section 15): the original's poof sound, the one a leaf or a Tanooki suit makes. |
| `BREAKING_BLOCK` | A cleared fortress turns to rubble (section 15): the original's crumble. |
| The map's music | `buildWorldMap`, each time the map is shown; a map without music is silent. After a clear it is stopped on the build and starts on the first tick after the sequence after the level (section 14). |
