<!-- World map editor -->
## 19. Hammer Bro variants (SMB3-142)

A Hammer Bro variant changes the battle scene a brother runs when he is met on one cell. It is a world map NPC of
type `HAMMER_BRO_VARIANT` ("Hammer Bro Variant", `EnemyType.isMapBrotherVariant`), made with Map > NPCs > Create
from Image... like any NPC and placed on Active Map Objects. The editor draws it; the running map never does
(`kb/world-map-runtime.md`, section 9, "Variants").

- **Many to many.** A variant is for 1..N brothers, and a brother may have 0..N variants, one per cell. "Brothers"
  are the Levels anchored on map brother NPCs (`EnemyType.isMapBrother`: Hammer, Boomerang, Fire and Sledge Bro;
  `WorldMapLevelCapabilities.findBrotherLevels`, top to bottom then left to right).
- **Storage.** The variant is a `Level` anchored on its NPC (`LevelAnchor.NPC`), with a scene, a time, a description
  and the type of its scene, plus `Level.brotherLevelIds` / `LevelRecord.brotherLevelIds`: the ids of its brothers'
  Levels (a record without them reads as none, `LevelConverter`). Every rule of Levels on NPCs applies as it is
  (section 14): written at once on Save, deleted with a confirmation when the NPC is removed, moved with the NPC and by
  Set Size, listed in Map > Levels. Level ids are kept by Save Map (`LevelService.replaceAll` upserts by id).
- **Placing** (`WorldMapLevelCapabilities.placeArmedEnemyAt`): a variant just placed opens its window at once
  (`WorldMapLevelEditing.openVariantWindow(tab, cell, true)`). Cancel, or closing the window, removes the placement
  (`removeNpcAt`); on a map never saved "Map Not Saved" shows and the placement goes too.
- **Editing:** a double click on a variant with Active Map Objects active (`WorldMapEditorTab.openLevelAt`,
  `findBrotherVariantAt`) opens the same window on its Level; Cancel there changes nothing.
- **The window** (`ui.editor.map.level.HammerBroVariantWindow`): the level scene (all stored scenes by title,
  required), the time (0 to 999, 300 for a new one), the description, and two lists. **Brothers on this map** holds
  the brothers not associated, **Associated** the others; each entry reads "Hammer Bro (5, 3): description - scene
  title" (`describeBrotherLevel`). Add (or a double click) moves the selected entries across, Remove moves them back,
  several at a time. Save needs a scene and at least one brother. The lists' logic is
  `HammerBroVariantAssociations`, which keeps both lists in the brothers' order and drops an id that names no brother
  of the map any more.
- **Problems** (Map > Levels): a variant none of whose brothers is left shows "No brother".
- **Tests:** `HammerBroVariantEditingTest` (placing opens the window, the brothers and their text, the lists, the
  problem), `LevelConverterTest` (the round trip).

### The original

The original picks the battle scene by the cell where the fight happens, for any brother: `Map_PrepareLevel`
(prg012) finds the cell's entry in the world's `Map_ByRowType` / `Map_ByScrCol` tables and reads its level layout and
object set (`PRG/maps/World*S.asm`). World 1 starts `W1HBA` on most cells and `W1HBB` on two; World 3 has land and
water battles (`W3HBA`..`W3HBD`), World 5 ground and sky ones (`W5HBA`..`W5HBD`), World 6 `W6HBA` / `W6HBB`. Every
battle scene places `OBJ_HAMMERBRO`, which `ObjInit_HammerBro` (prg004) turns into the brother of the map object
entered (`BattleEnemy_ByEnterID` by `Map_EnterViaID`). Here a variant is for the brothers chosen, by request, and each
scene places its own brothers.
