<!-- World map editor -->
## 1. Layers

`enumeration.WorldMapLayerType`, a game enum (`kb/game-enums.md`) whose order and label live in
`game-enums/house.x1337.app.smb3.enumeration.WorldMapLayerType.json`:

| Constant | Order | Label |
|---|---|---|
| `BACKGROUND` | 0 | Background |
| `DECORATIONS` | 1 | Decorations |
| `PATHS_AND_LEVELS` | 2 | Paths and Levels |
| `ACTIVE_MAP_OBJECTS` | 3 | Active Map Objects |

The constants are declared alphabetically; code that needs the layers bottom to top sorts them by `getOrder()`.
`getZ()` is the order times `Z_STEP_BETWEEN_LAYERS`, as for `LevelSceneLayerType`.
